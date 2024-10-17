package com.starlive.org.Service.Impl;

import com.starlive.org.Dto.LikeAndFollowResult;
import com.starlive.org.Dto.Result;
import com.starlive.org.Service.LikeService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class LikeServiceImpl implements LikeService {
    private Map<String, LikeService> serviceMap;

    @Autowired
    public LikeServiceImpl(List<LikeService> strategies) {
        serviceMap = new HashMap<>();
        for (LikeService strategy : strategies) {
            String key = strategy.getClass().getSimpleName().replace("LikeStrategy", "").toLowerCase();
            serviceMap.put(key, strategy);
        }
    }
    public Result<LikeAndFollowResult> Likes(Long userId, String contentId, int num, int isCancel, String type) {
        LikeService likeService = serviceMap.get(type);
        if (likeService == null) {
            return new Result<>(null, "无效的类型", "400");
        }
        return likeService.Likes(userId, contentId, num, isCancel);
    }

    @Override
    public Result<LikeAndFollowResult> Likes(Long userId, String contentId, int num, int isCancel) {
        return null;
    }
}
