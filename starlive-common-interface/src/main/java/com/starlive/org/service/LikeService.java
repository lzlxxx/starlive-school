package com.starlive.org.service;

import com.starlive.org.vo.LikeAndFollowResult;
import com.starlive.org.dto.LikeRequest;


public interface LikeService {
    public LikeAndFollowResult Likes(LikeRequest likeRequest);
}
