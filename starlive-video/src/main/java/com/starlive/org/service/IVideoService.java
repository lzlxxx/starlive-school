package com.starlive.org.service;

import com.starlive.org.dto.VideoPublishDTO;
import com.starlive.org.dto.VideoReviewActionDTO;
import com.starlive.org.result.WebResult;

public interface IVideoService {
    WebResult<?> publishVideo(VideoPublishDTO dto);
    WebResult<?> getVideoDetail(Integer videoId);
    WebResult<?> deleteVideo(Integer videoId, Integer userId);
    WebResult<?> getUserWorks(Integer userId, Integer pageNum, Integer pageSize);
    WebResult<?> listReviewVideos(Long reviewerId, String status, Integer pageNum, Integer pageSize);
    WebResult<?> getReviewVideoDetail(Integer videoId, Long reviewerId);
    WebResult<?> approveVideo(Integer videoId, VideoReviewActionDTO actionDTO);
    WebResult<?> rejectVideo(Integer videoId, VideoReviewActionDTO actionDTO);
}
