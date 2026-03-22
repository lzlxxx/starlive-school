package com.starlive.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starlive.org.entity.Notice;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.Date;

@Mapper
public interface NoticeMapper extends BaseMapper<Notice> {

    @Update("update notice set create_time = #{createTime}, read_flag = 0 where user_id = #{userId} and actor_id = #{actorId} and type = #{type} and read_flag = 0")
    int touchUnread(@Param("userId") Long userId,
                    @Param("actorId") Long actorId,
                    @Param("type") String type,
                    @Param("createTime") Date createTime);
}
