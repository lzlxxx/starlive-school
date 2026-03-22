package com.starlive.org.service.impl;

import co.elastic.clients.elasticsearch._types.SortOrder;
import com.starlive.org.dto.req.VideoTemplateReqDTO;
import com.starlive.org.enity.TagTemplate;
import com.starlive.org.enity.Video;
import com.starlive.org.enity.VideoTemplateDoc;
import com.starlive.org.dto.resp.VideoTemplateRespDTO;
import com.starlive.org.config.MinioConfigInfo;
import com.starlive.org.mapper.VideoMapper;
import com.starlive.org.service.VideoRecommendService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.var;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchTemplate;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;



import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class VideoRecommendServiceImpl implements VideoRecommendService {
    private final ElasticsearchTemplate elasticsearchTemplate;
    private final VideoMapper videoMapper;
    private final MinioConfigInfo minioConfigInfo;

    private String normalizeMinioUrl(String url) {
        if (!StringUtils.hasText(url)) {
            return url;
        }
        String endpoint = minioConfigInfo == null ? null : minioConfigInfo.getEndpoint();
        if (!StringUtils.hasText(endpoint)) {
            return url;
        }

        String trimmedEndpoint = endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            if (url.startsWith("/")) {
                return trimmedEndpoint + url;
            }
            return trimmedEndpoint + "/" + url;
        }

        int schemeIdx = url.indexOf("://");
        int firstSlash = schemeIdx >= 0 ? url.indexOf('/', schemeIdx + 3) : -1;
        if (firstSlash < 0) {
            return url;
        }
        String pathAndQuery = url.substring(firstSlash);
        return trimmedEndpoint + pathAndQuery;
    }
    /**
     * 线程池，并行对对应标签进行查询，最大程度的利用cpu的性能
     */
    private final ExecutorService executorService = new ThreadPoolExecutor(
            Runtime.getRuntime().availableProcessors(),
            Runtime.getRuntime().availableProcessors(),
            9999,
            TimeUnit.SECONDS,
            new SynchronousQueue<>(),
            new ThreadPoolExecutor.CallerRunsPolicy()
    );
    @Override
    public List<VideoTemplateRespDTO> getVideoFromRecommend(VideoTemplateReqDTO requestParam) {
        Set<TagTemplate> tags = requestParam.getTags();
        if (tags == null || tags.isEmpty()) {
            return mapToResponseDTO(getRandomVideo());
        }

        // 查询所有视频
        List<VideoTemplateDoc> allVideos = getRandomVideo();

        // 根据标签匹配度排序
        List<VideoTemplateDoc> matchedVideos = allVideos.stream()
                .filter(video -> video.getTags() != null && !video.getTags().isEmpty())
                .filter(video -> hasCommonTag(video.getTags(), tags))
                .collect(Collectors.toList());

        Collections.shuffle(matchedVideos);
        return mapToResponseDTO(matchedVideos);
    }

    private boolean hasCommonTag(Set<TagTemplate> videoTags, Set<TagTemplate> searchTags) {
        return videoTags.stream()
                .anyMatch(vTag -> searchTags.stream()
                        .anyMatch(sTag -> vTag.getTagName().equals(sTag.getTagName())));
    }

    /**
     * 获取随机视频
     */
    private List<VideoTemplateDoc> getRandomVideo(){
        Query query = Query.findAll();
        query.setPageable(PageRequest.of(0, 1000));
        SearchHits<VideoTemplateDoc> searchHits = elasticsearchTemplate.search(query, VideoTemplateDoc.class);
        List<VideoTemplateDoc> videos = searchHits.stream()
                .map(SearchHit::getContent)
                .collect(Collectors.toList());
        Collections.shuffle(videos);
        return videos;
    }
    /**
     * 将查询到的VideoDoc映射为VideoResp
     */
    private List<VideoTemplateRespDTO> mapToResponseDTO(List<VideoTemplateDoc> videos) {
        return videos.stream()
                .map(videoDoc -> new VideoTemplateRespDTO(
                        videoDoc.getId(),
                        videoDoc.getTitle(),
                        videoDoc.getDescription(),
                        videoDoc.getAuthor(),
                        normalizeMinioUrl(videoDoc.getUrl()),
                        normalizeMinioUrl(videoDoc.getThumbnailPath()),
                        videoDoc.getTags(),
                        videoDoc.getStatus() != null ? videoDoc.getStatus().getCode() : null,
                        videoDoc.getUploadTime() != null ? videoDoc.getUploadTime().getTime() : null
                ))
                .collect(Collectors.toList());
    }

    @Override
    public List<VideoTemplateRespDTO> getRecommendByVideoId(Integer videoId) {
        Video video = videoMapper.getVideoById(videoId);
        if (video == null) return new ArrayList<>();

        Set<TagTemplate> tags = parseTags(video.getTags());

        // 构建标签匹配查询（ES 自动评分）
        var queryBuilder = NativeQuery.builder()
                .withQuery(q -> q.bool(b -> {
                    b.mustNot(mn -> mn.term(t -> t.field("id").value(videoId.longValue())));
                    if (!tags.isEmpty()) {
                        tags.forEach(tag -> b.should(s -> s.match(m -> m.field("tags.tagName").query(tag.getTagName()))));
                    }
                    return b;
                }))
                .withPageable(PageRequest.of(0, 10));

        SearchHits<VideoTemplateDoc> hits = elasticsearchTemplate.search(queryBuilder.build(), VideoTemplateDoc.class);
        List<VideoTemplateDoc> result = hits.stream().map(SearchHit::getContent).collect(Collectors.toList());

        // 兜底：不足10个，补充最新视频
        if (result.size() < 10) {
            Set<Long> existingIds = result.stream().map(VideoTemplateDoc::getId).collect(Collectors.toSet());
            existingIds.add(videoId.longValue());

            var fallbackQuery = NativeQuery.builder()
                    .withQuery(q -> q.matchAll(m -> m))
                    .withSort(s -> s.field(f -> f.field("uploadTime").order(SortOrder.Desc)))
                    .withPageable(PageRequest.of(0, 20))
                    .build();

            List<VideoTemplateDoc> fallback = elasticsearchTemplate.search(fallbackQuery, VideoTemplateDoc.class)
                    .stream()
                    .map(SearchHit::getContent)
                    .filter(v -> !existingIds.contains(v.getId()))
                    .limit(10 - result.size())
                    .collect(Collectors.toList());
            result.addAll(fallback);
        }

        return mapToResponseDTO(result);
    }

    @Override
    public List<VideoTemplateRespDTO> getVideoList(Long lastId, Long lastTime) {
        var queryBuilder = NativeQuery.builder()
                .withQuery(q -> q.matchAll(m -> m))
                .withSort(s -> s.field(f -> f.field("uploadTime").order(SortOrder.Desc)))
                .withSort(s -> s.field(f -> f.field("id").order(SortOrder.Desc)))
                .withPageable(PageRequest.of(0, 9));

        if (lastId != null && lastTime != null) {
            queryBuilder.withSearchAfter(List.of(lastTime, lastId));
        }

        SearchHits<VideoTemplateDoc> searchHits = elasticsearchTemplate.search(queryBuilder.build(), VideoTemplateDoc.class);
        return mapToResponseDTO(searchHits.stream().map(SearchHit::getContent).collect(Collectors.toList()));
    }

    /**
     * 解析标签字符串
     */
    private Set<TagTemplate> parseTags(String tagsStr) {
        if (tagsStr == null || tagsStr.isEmpty()) {
            return new HashSet<>();
        }
        // 兼容中文逗号和英文逗号
        String normalizedTags = tagsStr.replace("，", ",");

        return Arrays.stream(normalizedTags.split(","))
                .map(String::trim)
                .filter(tag -> !tag.isEmpty())
                .map(tagName -> TagTemplate.builder()
                        .tagName(tagName)
                        .build())
                .collect(Collectors.toSet());
    }
}
