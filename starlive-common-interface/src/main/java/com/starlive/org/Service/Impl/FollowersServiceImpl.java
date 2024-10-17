package com.starlive.org.Service.Impl;
import com.github.jeffreyning.mybatisplus.service.MppServiceImpl;
import com.starlive.org.Dto.LikeAndFollowResult;
import com.starlive.org.Dto.Result;
import com.starlive.org.Pojo.Followers;
import com.starlive.org.Pojo.Users;
import com.starlive.org.Service.FollowersService;
import com.starlive.org.mapper.FollowersMapper;
import com.starlive.org.mapper.UsersMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
public class FollowersServiceImpl extends MppServiceImpl<FollowersMapper, Followers> implements FollowersService {
    @Autowired
    private FollowersMapper followersMapper;
    @Autowired
    private UsersMapper usersMapper;
    @Override                                                     //被关注者
    public Result<LikeAndFollowResult> follow(String userId, String authorId) {
        System.out.println("关注ing");
        //1.先判断是否已经关注
        //2.如果已经关注则取消关注
        //3.如果未关注则进行关注
        Date date = new Date();
        Followers followers = new Followers(Long.parseLong(userId), Long.parseLong(authorId),1,date,date);
        Followers data = followersMapper.selectByMultiId(followers);
        if(data!=null){//已经关注就取消关注
            Date updateTime = new Date();
            data.setUpdateTime(updateTime);
            data.setStatus(0);
            followersMapper.updateByMultiId(data);
            Users users = usersMapper.selectById(Long.parseLong(authorId));
            users.setFollowersCount(Math.max(0,users.getFollowersCount() - 1));
            Long followersCount = users.getFollowersCount();
            usersMapper.updateById(users);//被关注者粉丝数-1
            return new Result<>(new LikeAndFollowResult(followersCount, false),"取消关注成功","200");
        }
            followersMapper.insert(followers);
            Users users = usersMapper.selectById(Long.parseLong(authorId));
             users.setFollowersCount(users.getFollowersCount() + 1);
            Long followersCount = users.getFollowersCount();
            usersMapper.updateById(users);//被关注者粉丝数+1
            return new Result<>(new LikeAndFollowResult(followersCount, true),"关注成功","200");
    }
}

