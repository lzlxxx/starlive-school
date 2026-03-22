package com.starlive.org.mapper;

import com.github.jeffreyning.mybatisplus.base.MppBaseMapper;
import com.starlive.org.pojo.Followers;
import com.starlive.org.vo.FollowUserInfoVo;
import org.apache.ibatis.annotations.*;

import java.util.Date;
import java.util.List;

@Mapper
public interface FollowersMapper extends MppBaseMapper<Followers> {
    @Select(" select follower_id, followed_id, status, create_time, update_time from followers where follower_id = #{userId} and followed_id = #{authorId}")
    public Followers findByDoubleId(@Param("userId") long userId, @Param("authorId") long authorId );

    @Select("select count(1) from followers where follower_id = #{userId} and status = 1")
    Long countFollowing(@Param("userId") long userId);

    @Select("select count(1) from followers where followed_id = #{userId} and status = 1")
    Long countFollowers(@Param("userId") long userId);

    @Select("select u.user_id as userId, u.username as username, u.avatar_url as avatarUrl, u.bio as bio " +
            "from followers f join users u on u.user_id = f.followed_id " +
            "where f.follower_id = #{userId} and f.status = 1 " +
            "order by f.update_time desc limit #{pageSize} offset #{offset}")
    List<FollowUserInfoVo> listFollowingUsers(@Param("userId") long userId,
                                              @Param("offset") int offset,
                                              @Param("pageSize") int pageSize);

    @Select("select u.user_id as userId, u.username as username, u.avatar_url as avatarUrl, u.bio as bio " +
            "from followers f join users u on u.user_id = f.follower_id " +
            "where f.followed_id = #{userId} and f.status = 1 " +
            "order by f.update_time desc limit #{pageSize} offset #{offset}")
    List<FollowUserInfoVo> listFollowerUsers(@Param("userId") long userId,
                                             @Param("offset") int offset,
                                             @Param("pageSize") int pageSize);

    @Update("update followers set status = #{status}, update_time = #{updateTime} where follower_id = #{userId} and followed_id = #{authorId}")
    public void updateStatus(@Param("userId") long userId, @Param("authorId") long authorId,@Param("updateTime") Date updateTime,@Param("status") int status);

    @Insert("insert into followers(follower_id,followed_id,status,create_time,update_time) values(#{userId},#{authorId},#{status},#{createTime},#{updateTime})")
    public void insertFollowers(@Param("userId") long userId, @Param("authorId") long authorId,@Param("status") int status,@Param("createTime") Date createTime,@Param("updateTime") Date updateTime);
}
