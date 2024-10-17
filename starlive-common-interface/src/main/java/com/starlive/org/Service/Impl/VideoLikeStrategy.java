package com.starlive.org.Service.Impl;

import com.starlive.org.Dto.LikeAndFollowResult;
import com.starlive.org.Dto.Result;
import com.starlive.org.Pojo.Video;
import com.starlive.org.Service.LikeService;
import com.starlive.org.Service.LikesService;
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
    public Result<LikeAndFollowResult> Likes(Long userId, String contentId, int num, int isCancel) {
        Video video = videoMapper.selectById(Integer.parseInt(contentId));
        if (video == null) {
            return new Result<>(null, "视频不存在", "404");
        }
        if (isCancel == 1) {
            video.setLikes(video.getLikes() + num);
            videoMapper.updateById(video);
            likesService.addLikes(userId, Long.parseLong(contentId));
            return new Result<>(new LikeAndFollowResult(video.getLikes(), true), "点赞成功", "200");
        } else {
            int likes = Math.max(0, video.getLikes() - num);
            video.setLikes(likes);
            videoMapper.updateById(video);
            likesService.deleteLikes(userId,Long.parseLong(contentId)); //删除点赞表中的点赞记录
            return new Result<>(new LikeAndFollowResult(likes, false), "取消点赞成功", "200");
        }
    }


}
