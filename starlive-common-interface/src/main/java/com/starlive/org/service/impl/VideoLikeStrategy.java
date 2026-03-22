package com.starlive.org.service.impl;

import cn.hutool.bloomfilter.BloomFilterUtil;
import com.starlive.org.util.RedisUtil;
import com.starlive.org.vo.LikeAndFollowResult;
import com.starlive.org.dto.LikeRequest;
import com.starlive.org.errcode.BaseErrorCode;
import com.starlive.org.exception.ServiceException;
import com.starlive.org.pojo.Video;
import com.starlive.org.service.LikeService;
import com.starlive.org.service.LikesService;
import com.starlive.org.mapper.VideoMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class VideoLikeStrategy implements LikeService {
    @Autowired
    private VideoMapper videoMapper;
    @Autowired
    private LikesService likesService;
    @Autowired
    private RedisUtil redisUtil;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(10);
    @Override
    public void Likes(LikeRequest likeRequest) {
        long userId = Long.parseLong(likeRequest.getUserId());
        String contentId = likeRequest.getContentId();
        int num = likeRequest.getNum();
        int isCancel = likeRequest.getIsCancel();

        Video video = videoMapper.selectById(Integer.parseInt(contentId));
        if (video == null) {
            throw new ServiceException("视频不存在", BaseErrorCode.CLIENT_ERROR);
        }

        String userLikeKey = "user:like:video:" + userId;
        String videoLikesKey = "video:" + contentId + ":likes";

        if (isCancel == 1) {
            // 点赞
            if (redisUtil.sIsMember(userLikeKey, contentId)) {
                throw new ServiceException("已点赞", BaseErrorCode.CLIENT_ERROR);
            }

            redisUtil.sAdd(userLikeKey, contentId);
            redisUtil.increment(videoLikesKey, num);
            videoMapper.incrementLikes(Integer.parseInt(contentId), num);
            likesService.addLikes(userId, Long.parseLong(contentId));

        } else {
            // 取消点赞
            if (!redisUtil.sIsMember(userLikeKey, contentId)) {
                throw new ServiceException("未点赞", BaseErrorCode.CLIENT_ERROR);
            }

            redisUtil.sRemove(userLikeKey, contentId);
            redisUtil.decrement(videoLikesKey, num);
            videoMapper.incrementLikes(Integer.parseInt(contentId), -num);
            likesService.deleteLikes(userId, Long.parseLong(contentId));
        }
    }


}
