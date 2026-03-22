package com.starlive.org.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.starlive.org.dto.CommentsRequest;
import com.starlive.org.enity.Video;
import com.starlive.org.exception.ServiceException;
import com.starlive.org.config.MinioConfigInfo;
import com.starlive.org.mapper.CommentsMapper;
import com.starlive.org.mapper.VideoMapper;
import com.starlive.org.pojo.Comments;
import com.starlive.org.service.CommentsService;
import com.starlive.org.util.RedisUtil;
import com.starlive.org.vo.CommentsResult;
import com.starlive.org.vo.ReplyResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
* @author nan
* @description 针对表【comments】的数据库操作Service实现
* @createDate 2024-10-29 17:14:28
*/
@Service
public class CommentsServiceImpl extends ServiceImpl<CommentsMapper, Comments>
    implements CommentsService{
    @Autowired
    private CommentsMapper commentsMapper;
    @Autowired
    private RedisUtil redisUtil;
    @Autowired
    private VideoMapper videoMapper;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private MinioConfigInfo minioConfigInfo;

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

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public List<CommentsResult> getComments(String videoId, int limit, int offset) {
        try {
            String key = "firstComments:" + videoId;

            // 从 Redis 获取 JSON 字符串
            String jsonData = stringRedisTemplate.opsForValue().get(key);

            if (jsonData != null && !jsonData.isEmpty()) {
                // 反序列化 JSON 为列表
                List<CommentsResult> allComments = objectMapper.readValue(
                    jsonData,
                    new TypeReference<List<CommentsResult>>() {}
                );

                if (allComments != null) {
                    for (CommentsResult c : allComments) {
                        if (c == null) {
                            continue;
                        }
                        c.setAvatarUrl(normalizeMinioUrl(c.getAvatarUrl()));
                    }
                }

                // 分页返回
                int start = offset;
                int end = Math.min(offset + limit, allComments.size());
                if (start < allComments.size()) {
                    return allComments.subList(start, end);
                }
                return List.of();
            }

            // 缓存未命中，从数据库查询所有评论
            List<CommentsResult> allComments = commentsMapper.getAllTopComments(videoId, 1000, 0);

            if (allComments != null && !allComments.isEmpty()) {
                for (CommentsResult c : allComments) {
                    if (c == null) {
                        continue;
                    }
                    c.setAvatarUrl(normalizeMinioUrl(c.getAvatarUrl()));
                }
                // 序列化为 JSON 并存入 Redis
                String json = objectMapper.writeValueAsString(allComments);
                stringRedisTemplate.opsForValue().set(key, json, 10, TimeUnit.MINUTES);

                // 分页返回
                int start = offset;
                int end = Math.min(offset + limit, allComments.size());
                if (start < allComments.size()) {
                    return allComments.subList(start, end);
                }
            }

            return allComments != null ? allComments : List.of();

        } catch (Exception e) {
            e.printStackTrace();
            throw new ServiceException("获取评论失败");
        }
    }
    @Override
    public List<ReplyResult> getReplies(String videoId, String commentId, int limit, int offset) {
        try {
            String key = "reply:" + videoId + ":" + commentId;

            // 从 Redis 获取 JSON 字符串
            String jsonData = stringRedisTemplate.opsForValue().get(key);

            if (jsonData != null && !jsonData.isEmpty()) {
                List<ReplyResult> allReplies = objectMapper.readValue(
                    jsonData,
                    new TypeReference<List<ReplyResult>>() {}
                );

                if (allReplies != null) {
                    for (ReplyResult r : allReplies) {
                        if (r == null) {
                            continue;
                        }
                        r.setAvatarUrl(normalizeMinioUrl(r.getAvatarUrl()));
                    }
                }

                int start = offset;
                int end = Math.min(offset + limit, allReplies.size());
                if (start < allReplies.size()) {
                    return allReplies.subList(start, end);
                }
                return List.of();
            }

            // 从数据库查询所有回复
            List<ReplyResult> allReplies = commentsMapper.getReplies(videoId, commentId, 1000, 0);

            if (allReplies != null && !allReplies.isEmpty()) {
                for (ReplyResult r : allReplies) {
                    if (r == null) {
                        continue;
                    }
                    r.setAvatarUrl(normalizeMinioUrl(r.getAvatarUrl()));
                }
                String json = objectMapper.writeValueAsString(allReplies);
                stringRedisTemplate.opsForValue().set(key, json, 10, TimeUnit.MINUTES);

                int start = offset;
                int end = Math.min(offset + limit, allReplies.size());
                if (start < allReplies.size()) {
                    return allReplies.subList(start, end);
                }
            }

            return allReplies != null ? allReplies : List.of();

        } catch (Exception e) {
            e.printStackTrace();
            throw new ServiceException("获取回复失败");
        }
    }


    @Override
    public void insertComment(CommentsRequest commentsRequest){
        String fatherCommentId = commentsRequest.getFatherCommentId();
        String videoId = commentsRequest.getVideoId();
        try {
            Comments comments = getComments(commentsRequest);
            commentsMapper.insertComment(comments);

            if (fatherCommentId != null) {
                // 是回复，更新父评论回复数
                commentsMapper.addRepliesCount(fatherCommentId);
                // 清除回复缓存
                stringRedisTemplate.delete("reply:" + videoId + ":" + fatherCommentId);
            }

            // 清除评论列表缓存（因为回复数变了）
            stringRedisTemplate.delete("firstComments:" + videoId);

        } catch(Exception e) {
            e.printStackTrace();
            throw new ServiceException("操作失败");
        }
    }
    @Override
    public void removeComment(String commentId, String userId) {
        Comments commentById = commentsMapper.getCommentById(commentId);
        if (commentById == null) {
            throw new ServiceException("评论不存在");
        }
        if (!commentById.getFromUserId().equals(userId)) {
            throw new ServiceException("无权限删除");
        }

        String videoId = commentById.getVideoId();
        String fatherCommentId = commentById.getFatherCommentId();

        commentsMapper.deleteComment(commentId);

        if (fatherCommentId != null) {
            commentsMapper.reduceRepliesCount(fatherCommentId);
            // 清除回复缓存
            stringRedisTemplate.delete("reply:" + videoId + ":" + fatherCommentId);
        }

        // 清除评论列表缓存
        stringRedisTemplate.delete("firstComments:" + videoId);
    }

    @Override
    public Integer getCommentsCount(String videoId) {
        return commentsMapper.getCommentsCount(videoId);
    }

    @Override
    public void pinComment(String commentId, String videoId, String userId) {
        // 1. 查询视频的上传者
        Video video = videoMapper.selectById(Integer.parseInt(videoId));
        if (video == null) {
            throw new ServiceException("视频不存在");
        }

        // 2. 校验权限：只有视频发布者可以置顶
        if (!video.getUploaderId().equals(Integer.parseInt(userId))) {
            throw new ServiceException("无权限置顶");
        }

        // 3. 查询评论是否存在
        Comments comment = commentsMapper.getCommentById(commentId);
        if (comment == null) {
            throw new ServiceException("评论不存在");
        }

        // 4. 只能置顶父评论
        if (comment.getFatherCommentId() != null) {
            throw new ServiceException("只能置顶顶级评论");
        }

        // 5. 切换置顶状态
        comment.setIsPinned(comment.getIsPinned() == 1 ? 0 : 1);
        commentsMapper.updateById(comment);

        // 6. 清除评论列表缓存
        stringRedisTemplate.delete("firstComments:" + videoId);
    }

    private static Comments getComments(CommentsRequest commentsRequest) {
        //将请求参数转换为实体类
        Comments comments = new Comments();
        comments.setId(commentsRequest.getId());
        comments.setFatherCommentId(commentsRequest.getFatherCommentId());
        comments.setToUserId(commentsRequest.getToUserId());
        comments.setVideoId(commentsRequest.getVideoId());
        comments.setFromUserId(commentsRequest.getFromUserId());
        comments.setComment(commentsRequest.getComment());
        comments.setCreateTime(new Date());
        comments.setUpdateTime(new Date());
        return comments;
    }
}




