package com.starlive.org.service.impl;

import com.starlive.org.config.MinioConfigInfo;
import com.starlive.org.dto.VideoPublishDTO;
import com.starlive.org.dto.VideoReviewActionDTO;
import com.starlive.org.enity.Files;
import com.starlive.org.enity.TagTemplate;
import com.starlive.org.enity.Video;
import com.starlive.org.enity.VideoTemplateDoc;
import com.starlive.org.mapper.CollectionMapper;
import com.starlive.org.mapper.CommentsMapper;
import com.starlive.org.mapper.IFileUploadMapper;
import com.starlive.org.mapper.LikesMapper;
import com.starlive.org.mapper.VideoMapper;
import com.starlive.org.mapper.VideoReviewLogMapper;
import com.starlive.org.result.WebResult;
import com.starlive.org.result.WebResultUtil;
import com.starlive.org.service.IVideoService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Slf4j
public class VideoServiceImpl implements IVideoService {

    private static final String STATUS_PENDING = "pending";
    private static final String STATUS_APPROVED = "approved";
    private static final String STATUS_REJECTED = "rejected";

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

    @Resource
    private VideoReviewLogMapper videoReviewLogMapper;

    @Value("${video.review.admin-user-ids:1}")
    private String reviewAdminUserIds;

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

    @Override
    public WebResult<?> publishVideo(VideoPublishDTO dto) {
        try {
            if (dto == null || dto.getUserId() == null || !StringUtils.hasText(dto.getMd5())) {
                return WebResultUtil.failure("400", "userId 和 md5 不能为空");
            }

            Files file = fileUploadMapper.selectByMd5(dto.getMd5());
            if (file == null) {
                return WebResultUtil.failure("400", "文件不存在，请先上传视频");
            }

            String thumbnailPath = dto.getThumbnailPath();
            if (!StringUtils.hasText(thumbnailPath)) {
                String coverObject = "cover_" + dto.getMd5() + ".jpg";
                thumbnailPath = String.format("%s/%s/%s",
                        minioConfigInfo.getEndpoint(),
                        minioConfigInfo.getCoverBucket(),
                        coverObject);
            }

            Date now = new Date();
            Video video = new Video();
            video.setUploaderId(dto.getUserId().intValue());
            video.setTitle(dto.getTitle());
            video.setDescription(dto.getDescription());
            video.setFilePath(file.getUrl());
            video.setThumbnailPath(thumbnailPath);
            video.setTags(dto.getTags());
            video.setCategory(dto.getCategory());
            video.setPrivacy(StringUtils.hasText(dto.getPrivacy()) ? dto.getPrivacy() : "public");
            video.setStatus(STATUS_PENDING);
            video.setCreateTime(now);
            video.setUploadTime(now);
            video.setSubmitTime(now);
            video.setViews(0);
            video.setLikes(0);
            video.setTotalCollections(0);
            video.setComments(0);
            video.setPv(0);

            videoMapper.insertVideo(video);
            videoReviewLogMapper.insertLog(video.getId(), "SUBMIT", dto.getUserId(), "用户提交审核", now);

            Map<String, Object> result = new HashMap<>();
            result.put("videoId", video.getId());
            result.put("status", video.getStatus());
            result.put("reviewMessage", "视频已提交审核");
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
            normalizeVideos(list);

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
            if (video == null || !STATUS_APPROVED.equalsIgnoreCase(video.getStatus())) {
                return WebResultUtil.failure("404", "视频不存在");
            }
            normalizeVideo(video);
            return WebResultUtil.success(video);
        } catch (Exception e) {
            log.error("获取视频详情失败", e);
            return WebResultUtil.failure("500", "获取视频详情失败: " + e.getMessage());
        }
    }

    @Override
    public WebResult<?> deleteVideo(Integer videoId, Integer userId) {
        try {
            Video video = videoMapper.getVideoById(videoId);
            if (video == null) {
                return WebResultUtil.failure("404", "视频不存在");
            }
            if (!video.getUploaderId().equals(userId)) {
                return WebResultUtil.failure("403", "无权限删除");
            }

            deleteVideoComments(videoId);
            deleteVideoLikes(videoId);
            deleteVideoCollections(videoId);
            videoMapper.deleteVideo(videoId);

            try {
                elasticsearchOperations.delete(String.valueOf(videoId), VideoTemplateDoc.class);
                log.info("ES删除成功，视频ID: {}", videoId);
            } catch (Exception e) {
                log.warn("ES删除失败，视频ID: {}, 错误: {}", videoId, e.getMessage());
            }

            try {
                if (stringRedisTemplate != null) {
                    stringRedisTemplate.delete("firstComments:" + videoId);
                    Set<String> replyKeys = stringRedisTemplate.keys("reply:" + videoId + ":*");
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

    @Override
    public WebResult<?> listReviewVideos(Long reviewerId, String status, Integer pageNum, Integer pageSize) {
        try {
            assertReviewer(reviewerId);
            String normalizedStatus = normalizeReviewStatus(status);
            int safePageNum = (pageNum == null || pageNum < 1) ? 1 : pageNum;
            int safePageSize = (pageSize == null || pageSize < 1) ? 10 : pageSize;
            int offset = (safePageNum - 1) * safePageSize;

            Integer total = videoMapper.countByStatus(normalizedStatus);
            List<Video> list = videoMapper.listByStatusPage(normalizedStatus, offset, safePageSize);
            normalizeVideos(list);

            Map<String, Object> result = new HashMap<>();
            result.put("list", list == null ? new ArrayList<>() : list);
            result.put("total", total == null ? 0 : total);
            result.put("pageNum", safePageNum);
            result.put("pageSize", safePageSize);
            result.put("status", normalizedStatus);
            return WebResultUtil.success(result);
        } catch (IllegalArgumentException e) {
            return WebResultUtil.failure("403", e.getMessage());
        } catch (Exception e) {
            log.error("获取审核列表失败", e);
            return WebResultUtil.failure("500", "获取审核列表失败: " + e.getMessage());
        }
    }

    @Override
    public WebResult<?> getReviewVideoDetail(Integer videoId, Long reviewerId) {
        try {
            assertReviewer(reviewerId);
            Video video = videoMapper.getVideoById(videoId);
            if (video == null) {
                return WebResultUtil.failure("404", "视频不存在");
            }
            normalizeVideo(video);

            Map<String, Object> result = new HashMap<>();
            result.put("video", video);
            result.put("logs", videoReviewLogMapper.selectByVideoId(videoId));
            return WebResultUtil.success(result);
        } catch (IllegalArgumentException e) {
            return WebResultUtil.failure("403", e.getMessage());
        } catch (Exception e) {
            log.error("获取审核详情失败", e);
            return WebResultUtil.failure("500", "获取审核详情失败: " + e.getMessage());
        }
    }

    @Override
    public WebResult<?> approveVideo(Integer videoId, VideoReviewActionDTO actionDTO) {
        try {
            if (actionDTO == null || actionDTO.getReviewerId() == null) {
                return WebResultUtil.failure("400", "reviewerId 不能为空");
            }
            assertReviewer(actionDTO.getReviewerId());

            Video video = videoMapper.getVideoById(videoId);
            if (video == null) {
                return WebResultUtil.failure("404", "视频不存在");
            }
            if (!STATUS_PENDING.equalsIgnoreCase(video.getStatus())) {
                return WebResultUtil.failure("400", "当前视频不是待审核状态");
            }

            Date now = new Date();
            String reason = StringUtils.hasText(actionDTO.getReason()) ? actionDTO.getReason().trim() : "审核通过";
            videoMapper.updateReviewStatus(videoId, STATUS_APPROVED, now, actionDTO.getReviewerId(), reason);
            videoReviewLogMapper.insertLog(videoId, "APPROVE", actionDTO.getReviewerId(), reason, now);

            video.setStatus(STATUS_APPROVED);
            video.setReviewTime(now);
            video.setReviewerId(actionDTO.getReviewerId());
            video.setReviewReason(reason);
            try {
                saveVideoToElasticsearch(video);
            } catch (Exception e) {
                log.warn("审核通过后同步ES失败，videoId: {}, err: {}", videoId, e.getMessage());
            }

            Map<String, Object> result = new HashMap<>();
            result.put("videoId", videoId);
            result.put("status", STATUS_APPROVED);
            return WebResultUtil.success(result);
        } catch (IllegalArgumentException e) {
            return WebResultUtil.failure("403", e.getMessage());
        } catch (Exception e) {
            log.error("审核通过失败", e);
            return WebResultUtil.failure("500", "审核通过失败: " + e.getMessage());
        }
    }

    @Override
    public WebResult<?> rejectVideo(Integer videoId, VideoReviewActionDTO actionDTO) {
        try {
            if (actionDTO == null || actionDTO.getReviewerId() == null) {
                return WebResultUtil.failure("400", "reviewerId 不能为空");
            }
            if (!StringUtils.hasText(actionDTO.getReason())) {
                return WebResultUtil.failure("400", "驳回原因不能为空");
            }
            assertReviewer(actionDTO.getReviewerId());

            Video video = videoMapper.getVideoById(videoId);
            if (video == null) {
                return WebResultUtil.failure("404", "视频不存在");
            }
            if (!STATUS_PENDING.equalsIgnoreCase(video.getStatus())) {
                return WebResultUtil.failure("400", "当前视频不是待审核状态");
            }

            Date now = new Date();
            String reason = actionDTO.getReason().trim();
            videoMapper.updateReviewStatus(videoId, STATUS_REJECTED, now, actionDTO.getReviewerId(), reason);
            videoReviewLogMapper.insertLog(videoId, "REJECT", actionDTO.getReviewerId(), reason, now);

            try {
                elasticsearchOperations.delete(String.valueOf(videoId), VideoTemplateDoc.class);
            } catch (Exception e) {
                log.warn("驳回视频时删除ES文档失败，videoId: {}, err: {}", videoId, e.getMessage());
            }

            Map<String, Object> result = new HashMap<>();
            result.put("videoId", videoId);
            result.put("status", STATUS_REJECTED);
            result.put("reviewReason", reason);
            return WebResultUtil.success(result);
        } catch (IllegalArgumentException e) {
            return WebResultUtil.failure("403", e.getMessage());
        } catch (Exception e) {
            log.error("审核驳回失败", e);
            return WebResultUtil.failure("500", "审核驳回失败: " + e.getMessage());
        }
    }

    private void deleteVideoComments(Integer videoId) {
        try {
            commentsMapper.deleteCommentsByVideoId(videoId);
            log.info("删除视频{}的所有评论成功", videoId);
        } catch (Exception e) {
            log.error("删除评论失败", e);
        }
    }

    private void deleteVideoLikes(Integer videoId) {
        try {
            likesMapper.deleteByVideoId(videoId);
            log.info("删除视频{}的所有点赞成功", videoId);
        } catch (Exception e) {
            log.error("删除点赞失败", e);
        }
    }

    private void deleteVideoCollections(Integer videoId) {
        try {
            collectionMapper.deleteByVideoId(videoId);
            log.info("删除视频{}的所有收藏成功", videoId);
        } catch (Exception e) {
            log.error("删除收藏失败", e);
        }
    }

    private void saveVideoToElasticsearch(Video video) {
        if (elasticsearchOperations == null) {
            log.error("ElasticsearchOperations 未注入");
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

        elasticsearchOperations.save(doc);
        log.info("视频已同步到ES: {}, 标签: {}", video.getId(), tags);
    }

    private Set<TagTemplate> parseTags(String tagsStr) {
        if (!StringUtils.hasText(tagsStr)) {
            return new LinkedHashSet<>();
        }
        return Arrays.stream(tagsStr.replace("，", ",").split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .distinct()
                .map(tag -> TagTemplate.builder().tagName(tag).build())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private void normalizeVideo(Video video) {
        if (video == null) {
            return;
        }
        video.setThumbnailPath(normalizeMinioUrl(video.getThumbnailPath()));
        video.setFilePath(normalizeMinioUrl(video.getFilePath()));
    }

    private void normalizeVideos(List<Video> videos) {
        if (videos == null) {
            return;
        }
        for (Video video : videos) {
            normalizeVideo(video);
        }
    }

    private String normalizeReviewStatus(String status) {
        if (!StringUtils.hasText(status)) {
            return STATUS_PENDING;
        }
        String normalized = status.trim().toLowerCase();
        if (STATUS_PENDING.equals(normalized) || STATUS_APPROVED.equals(normalized) || STATUS_REJECTED.equals(normalized)) {
            return normalized;
        }
        throw new IllegalArgumentException("不支持的审核状态");
    }

    private void assertReviewer(Long reviewerId) {
        if (reviewerId == null) {
            throw new IllegalArgumentException("reviewerId 不能为空");
        }
        Set<Long> adminIds = Arrays.stream(reviewAdminUserIds.split(","))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .map(Long::valueOf)
                .collect(Collectors.toSet());
        if (!adminIds.contains(reviewerId)) {
            throw new IllegalArgumentException("当前用户没有审核权限");
        }
    }
}
