package com.starlive.org.Service;

import com.starlive.org.Dto.LikeAndFollowResult;
import com.starlive.org.Dto.Result;

public interface FollowService {
    public Result<LikeAndFollowResult> follow(String userId,String authorId,int isCancel);
}
