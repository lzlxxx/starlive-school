package com.starlive.org.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.starlive.org.pojo.EventParticipants;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface EventParticipantsMapper extends BaseMapper<EventParticipants> {
    
    @Insert("INSERT INTO event_participants (event_id, user_id, status, create_time) " +
            "VALUES (#{eventId}, #{userId}, 'registered', NOW())")
    void insertParticipant(@Param("eventId") Long eventId, @Param("userId") Long userId);
    
    @Select("SELECT COUNT(*) FROM event_participants WHERE event_id = #{eventId} AND user_id = #{userId} AND del_flag = 0")
    int checkParticipant(@Param("eventId") Long eventId, @Param("userId") Long userId);
    
    @Select("SELECT e.* FROM events e " +
            "INNER JOIN event_participants ep ON e.id = ep.event_id " +
            "WHERE ep.user_id = #{userId} AND ep.del_flag = 0 AND e.del_flag = 0 " +
            "ORDER BY ep.create_time DESC")
    List<com.starlive.org.pojo.Events> selectMyEvents(@Param("userId") Long userId);
}

