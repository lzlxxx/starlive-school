package com.starlive.org.Service.Impl;

import com.starlive.org.Dto.LikeAndFollowResult;
import com.starlive.org.Dto.Result;
import com.starlive.org.Service.FollowService;
import org.springframework.stereotype.Service;

@Service
public class FollowServiceImpl implements FollowService {
    @Override
    public Result<LikeAndFollowResult> follow(String userId, String authorId, int isCancel) {
        //先通过这两个属性寻找数据库中是否有记录 没有则创建  有的话就
        //再根据userid 找到对authorId的关注状态看是否为1
        //如果是1的话则进行取消关注的处理
        System.out.println("xxxxx");
        return new Result<>();
    }
}
