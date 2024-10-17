package com.starlive.org.service.impl;

import com.starlive.org.vo.LikeAndFollowResult;
import com.starlive.org.dto.LikeRequest;
import com.starlive.org.errcode.BaseErrorCode;
import com.starlive.org.pojo.LiveCount;
import com.starlive.org.exception.ServiceException;
import com.starlive.org.service.LikeService;
import com.starlive.org.mapper.LiveCountMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class LiveLikeStrategy implements LikeService {
    @Autowired
    private LiveCountMapper liveCountMapper;

    @Override
    public LikeAndFollowResult Likes( LikeRequest likeRequest) {
        String contentId = likeRequest.getContentId();
        int num = likeRequest.getNum();
        //操作数据库点赞数加num个   默认没有取消点赞
        LiveCount liveCount = liveCountMapper.selectById(Long.parseLong(contentId));
        if (liveCount == null) {
          throw new ServiceException("没找到直播间", BaseErrorCode.CLIENT_ERROR);
        }
        liveCount.setLiveLikes(liveCount.getLiveLikes() + num);
        liveCountMapper.updateById(liveCount);
        return new LikeAndFollowResult(liveCount.getLiveLikes(), true);
    }
}
