package com.starlive.org.Service.Impl;

import com.starlive.org.Dto.LikeAndFollowResult;
import com.starlive.org.Dto.Result;
import com.starlive.org.Pojo.LiveCount;
import com.starlive.org.Service.LikeService;
import com.starlive.org.mapper.LiveCountMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class LiveLikeStrategy implements LikeService {
    @Autowired
    private LiveCountMapper liveCountMapper;

    @Override
    public Result<LikeAndFollowResult> Likes(Long userId, String contentId, int num, int isCancel) {
        //操作数据库点赞数加num个   默认没有取消点赞
        LiveCount liveCount = liveCountMapper.selectById(contentId);
        if (liveCount == null) {
            return new Result<>(null, "未找到对应的直播内容", "404");
        }
        liveCount.setLiveLikes(liveCount.getLiveLikes() + num);
        liveCountMapper.updateById(liveCount);
        return new Result<>(new LikeAndFollowResult(liveCount.getLiveLikes(), true), "点赞成功", "200");
    }
}
