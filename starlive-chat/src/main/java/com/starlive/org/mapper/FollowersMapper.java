package com.starlive.org.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface FollowersMapper {

    @Select("SELECT EXISTS(SELECT 1 FROM followers WHERE follower_id = #{followerId} AND followed_id = #{followedId} AND status = 1)")
    boolean isFollowing(@Param("followerId") Long followerId, @Param("followedId") Long followedId);
}
