package com.starlive.org.Service;

import com.starlive.org.Dto.LikeAndFollowResult;
import com.starlive.org.Dto.Result;

public interface LikeService {
    public Result<LikeAndFollowResult> Likes(Long userId,String contentId, int num, int isCancel);
}
