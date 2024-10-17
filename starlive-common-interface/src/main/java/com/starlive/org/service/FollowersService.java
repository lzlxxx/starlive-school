package com.starlive.org.service;

import com.github.jeffreyning.mybatisplus.service.IMppService;
import com.starlive.org.dto.FollowRequest;
import com.starlive.org.vo.LikeAndFollowResult;

import com.starlive.org.pojo.Followers;

public interface FollowersService extends IMppService<Followers> {
    public LikeAndFollowResult follow(FollowRequest followRequest);
}
