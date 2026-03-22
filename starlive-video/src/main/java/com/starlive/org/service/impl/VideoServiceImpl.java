package com.starlive.org.service.impl;

import com.starlive.org.config.MinioConfigInfo;
import com.starlive.org.dto.VideoPublishDTO;
import com.starlive.org.enity.*;
import com.starlive.org.mapper.IFileUploadMapper;
import com.starlive.org.mapper.VideoMapper;
import com.starlive.org.mapper.CommentsMapper;
import com.starlive.org.mapper.LikesMapper;
import com.starlive.org.mapper.CollectionMapper;
import com.starlive.org.result.WebResult;
import com.starlive.org.result.WebResultUtil;
import com.starlive.org.service.IVideoService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class VideoServiceImpl implements IVideoService {

    @Resource
    private IFileUploadMapper fileUploadMapper;

    @Resource
    private VideoMapper videoMapper;

    @Resource
    private CommentsMapper commentsMapper;

    @Resource
    private LikesMapper likesMapper;

    @Resource
    private CollectionMapper collectionMapper;

    @Resource
    private MinioConfigInfo minioConfigInfo;

    @Resource
    private ElasticsearchOperations elasticsearchOperations;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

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

    // 可选：使用封装的服务
    // @Resource
    // private ElasticSearchService<VideoTemplateDoc> videoElasticSearchService;
    @Override
    public WebResult<?> publishVideo(VideoPublishDTO dto) {
        try {
            Files file = fileUploadMapper.selectByMd5(dto.getMd5());
            if (file == null) {
                return WebResultUtil.failure("400", "文件不存在，请先上传视频");
            }

            // 如果用户没上传封面，使用自动生成的封面
            String thumbnailPath = dto.getThumbnailPath();
            if (thumbnailPath == null || thumbnailPath.isEmpty()) {
                String coverObject = "cover_" + dto.getMd5() + ".jpg";
                thumbnailPath = String.format("%s/%s/%s",
                    minioConfigInfo.getEndpoint(),
                    minioConfigInfo.getCoverBucket(),
                    coverObject);
            }

            log.info("接收到的标签: {}", dto.getTags());

            Video video = new Video();
            video.setUploaderId(dto.getUserId().intValue());
            video.setTitle(dto.getTitle());
            video.setDescription(dto.getDescription());
            video.setFilePath(file.getUrl());
            video.setThumbnailPath(thumbnailPath);
            video.setTags(dto.getTags());
            video.setCategory(dto.getCategory());
            video.setPrivacy(dto.getPrivacy() != null ? dto.getPrivacy() : "public");
            video.setStatus("approved");
            video.setCreateTime(new Date());
            video.setUploadTime(new Date());
            video.setViews(0);
            video.setLikes(0);
            video.setTotalCollections(0);
            video.setComments(0);
            video.setPv(0);

            videoMapper.insertVideo(video);

            // 同步到 Elasticsearch
            try {
                saveVideoToElasticsearch(video);
                log.info("ES保存成功，视频ID: {}", video.getId());
            } catch (Exception e) {
                log.error("同步视频到ES失败，视频ID: {}, 错误: {}", video.getId(), e.getMessage(), e);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("videoId", video.getId());
            return WebResultUtil.success(result);

        } catch (Exception e) {
            log.error("发布视频失败", e);
            return WebResultUtil.failure("500", "发布视频失败: " + e.getMessage());
        }
    }

    @Override
    public WebResult<?> getUserWorks(Integer userId, Integer pageNum, Integer pageSize) {
        if (userId == null) {
            return WebResultUtil.failure("400", "userId is required");
        }
        int safePageNum = (pageNum == null || pageNum < 1) ? 1 : pageNum;
        int safePageSize = (pageSize == null || pageSize < 1) ? 12 : pageSize;
        int offset = (safePageNum - 1) * safePageSize;

        try {
            Integer total = videoMapper.countByUploaderId(userId);
            List<Video> list = videoMapper.listByUploaderIdPage(userId, offset, safePageSize);

            if (list != null) {
                for (Video v : list) {
                    v.setThumbnailPath(normalizeMinioUrl(v.getThumbnailPath()));
                    v.setFilePath(normalizeMinioUrl(v.getFilePath()));
                }
            }

            Map<String, Object> result = new HashMap<>();
            result.put("list", list == null ? new ArrayList<>() : list);
            result.put("total", total == null ? 0 : total);
            result.put("pageNum", safePageNum);
            result.put("pageSize", safePageSize);
            return WebResultUtil.success(result);
        } catch (Exception e) {
            log.error("获取用户作品失败", e);
            return WebResultUtil.failure("500", "获取用户作品失败: " + e.getMessage());
        }
    }

    @Override
    public WebResult<?> getVideoDetail(Integer videoId) {
        try {
            Video video = videoMapper.getVideoById(videoId);
            if (video == null) {
                return WebResultUtil.failure("404", "视频不存在");
            }
            video.setThumbnailPath(normalizeMinioUrl(video.getThumbnailPath()));
            video.setFilePath(normalizeMinioUrl(video.getFilePath()));
            return WebResultUtil.success(video);
        } catch (Exception e) {
            log.error("获取视频详情失败", e);
            e.printStackTrace();
            return WebResultUtil.failure("500", "获取视频详情失败: " + e.getMessage());
        }
    }

    @Override
    public WebResult<?> deleteVideo(Integer videoId, Integer userId) {
        try {
            // 1. 查询视频是否存在
            Video video = videoMapper.getVideoById(videoId);
            if (video == null) {
                return WebResultUtil.failure("404", "视频不存在");
            }

            // 2. 校验权限：只有视频上传者可以删除
            if (!video.getUploaderId().equals(userId)) {
                return WebResultUtil.failure("403", "无权限删除");
            }

            // 3. 删除相关数据
            // 删除 comments（评论）
            deleteVideoComments(videoId);

            // 删除 likes（点赞）
            deleteVideoLikes(videoId);

            // 删除 collection（收藏）
            deleteVideoCollections(videoId);

            // 删除 video（视频）
            videoMapper.deleteVideo(videoId);

            // 4. 从 Elasticsearch 删除
            try {
                elasticsearchOperations.delete(String.valueOf(videoId), VideoTemplateDoc.class);
                log.info("ES删除成功，视频ID: {}", videoId);
            } catch (Exception e) {
                log.warn("ES删除失败，视频ID: {}, 错误: {}", videoId, e.getMessage());
            }

            // 5. 清理缓存（评论/点赞等）
            try {
                if (stringRedisTemplate != null) {
                    stringRedisTemplate.delete("firstComments:" + videoId);
                    java.util.Set<String> replyKeys = stringRedisTemplate.keys("reply:" + videoId + ":*");
                    if (replyKeys != null && !replyKeys.isEmpty()) {
                        stringRedisTemplate.delete(replyKeys);
                    }
                    stringRedisTemplate.delete("video:" + videoId + ":likes");
                }
            } catch (Exception e) {
                log.warn("删除视频后清理缓存失败，videoId: {}, err: {}", videoId, e.getMessage());
            }

            return WebResultUtil.success();

        } catch (Exception e) {
            log.error("删除视频失败", e);
            return WebResultUtil.failure("500", "删除视频失败: " + e.getMessage());
        }
    }

    /**
     * 删除视频的所有评论
     */
    private void deleteVideoComments(Integer videoId) {
        try {
            commentsMapper.deleteCommentsByVideoId(videoId);
            log.info("删除视频{}的所有评论成功", videoId);
        } catch (Exception e) {
            log.error("删除评论失败", e);
        }
    }

    /**
     * 删除视频的所有点赞
     */
    private void deleteVideoLikes(Integer videoId) {
        try {
            likesMapper.deleteByVideoId(videoId);
            log.info("删除视频{}的所有点赞成功", videoId);
        } catch (Exception e) {
            log.error("删除点赞失败", e);
        }
    }

    /**
     * 删除视频的所有收藏
     */
    private void deleteVideoCollections(Integer videoId) {
        try {
            collectionMapper.deleteByVideoId(videoId);
            log.info("删除视频{}的所有收藏成功", videoId);
        } catch (Exception e) {
            log.error("删除收藏失败", e);
        }
    }

    /**
     * 保存视频到 Elasticsearch
     */
    private void saveVideoToElasticsearch(Video video) {
        if (elasticsearchOperations == null) {
            log.error("ElasticsearchOperations 未注入！");
            return;
        }

        Set<TagTemplate> tags = parseTags(video.getTags());

        VideoTemplateDoc doc = VideoTemplateDoc.builder()
                .id(video.getId().longValue())
                .uploaderId(video.getUploaderId().longValue())
                .title(video.getTitle())
                .description(video.getDescription())
                .url(video.getFilePath())
                .thumbnailPath(video.getThumbnailPath())
                .createTime(video.getCreateTime())
                .uploadTime(video.getUploadTime())
                .duration(video.getDuration())
                .views(video.getViews())
                .likes(video.getLikes())
                .totalCollections(video.getTotalCollections())
                .tags(tags)
                .category(video.getCategory())
                .build();

        log.info("准备保存到ES: {}", doc);
        elasticsearchOperations.save(doc);
        log.info("视频已同步到ES: {}, 标签: {}", video.getId(), tags);
    }

    /**
     * 解析标签字符串为 TagTemplate 集合
     */
    private Set<TagTemplate> parseTags(String tagsStr) {
        if (!StringUtils.hasText(tagsStr)) {
            return new HashSet<>();
        }

        // 兼容中文逗号和英文逗号
        String normalizedTags = tagsStr.replace("，", ",");

        return Arrays.stream(normalizedTags.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .map(tagName -> TagTemplate.builder()
                        .tagName(tagName)
                        .build())
                .collect(Collectors.toSet());
    }

}
