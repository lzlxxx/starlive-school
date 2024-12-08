package com.starlive.org.service;

import com.starlive.org.dto.resp.VideoTemplateRespDTO;
import com.starlive.org.result.WebResult;
import org.springframework.stereotype.Service;

/**
 * 视频推荐业务接口
 */
@Service
public interface VideoRecommendService {
   WebResult<VideoTemplateRespDTO> getVideoFromRecommend();
}
