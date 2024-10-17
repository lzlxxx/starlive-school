package com.starlive.org.mapper;

import com.github.jeffreyning.mybatisplus.base.MppBaseMapper;
import com.starlive.org.Pojo.Followers;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface FollowersMapper extends MppBaseMapper<Followers> {
    @Select(" select follower_id, followed_id, status, create_time, update_time from followers where follower_id = #{userId} and followed_id = #{authorId}")
    public Followers findByDoubleId(String userId,String authorId );
}
