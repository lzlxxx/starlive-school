package com.starlive.org.service.Impl;

import com.starlive.org.vo.LikeAndFollowResult;
import com.starlive.org.dto.LikeRequest;
import com.starlive.org.errcode.BaseErrorCode;
import com.starlive.org.exception.ServiceException;
import com.starlive.org.pojo.Video;
import com.starlive.org.service.LikeService;
import com.starlive.org.service.LikesService;
import com.starlive.org.mapper.VideoMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class VideoLikeStrategy implements LikeService {
    @Autowired
    private VideoMapper videoMapper;
    @Autowired
    private LikesService likesService;

    @Override
    public LikeAndFollowResult Likes( LikeRequest likeRequest) {
        long userId = Long.parseLong(likeRequest.getUserId());
        String contentId = likeRequest.getContentId();
        int num = likeRequest.getNum();
        int isCancel = likeRequest.getIsCancel();
        Video video = videoMapper.selectById(Integer.parseInt(contentId));
        if (video == null) {
       throw new ServiceException("没找到这个视频", BaseErrorCode.CLIENT_ERROR);
        }
        if (isCancel == 1) {
            video.setLikes(video.getLikes() + num);
            videoMapper.updateById(video);
            likesService.addLikes(userId, Long.parseLong(contentId));
            return new LikeAndFollowResult(video.getLikes(), true);
        } else {
            int likes = Math.max(0, video.getLikes() - num);
            video.setLikes(likes);
            videoMapper.updateById(video);
            likesService.deleteLikes(userId,Long.parseLong(contentId)); //删除点赞表中的点赞记录
            return new LikeAndFollowResult(likes, false);
        }
    }


}
