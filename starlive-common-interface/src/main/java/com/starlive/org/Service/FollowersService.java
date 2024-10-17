package com.starlive.org.Service;

import com.github.jeffreyning.mybatisplus.service.IMppService;
import com.starlive.org.Dto.LikeAndFollowResult;
import com.starlive.org.Dto.Result;
import com.starlive.org.Pojo.Followers;

public interface FollowersService extends IMppService<Followers> {
    public Result<LikeAndFollowResult> follow(String userId,String authorId);
}
