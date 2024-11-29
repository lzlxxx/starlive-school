package com.starlive.org.mapper;

import com.starlive.org.pojo.EventSchedule;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;

/**
* @author nan
* @description 针对表【event_schedule】的数据库操作Mapper
* @createDate 2024-11-20 16:54:21
* @Entity com.starlive.org.pojo.EventSchedule
*/
@Mapper
public interface EventScheduleMapper extends BaseMapper<EventSchedule> {
    @Insert("insert into event_schedule (event_id, schedule_name, schedule_time,location,description,create_time,update_time,del_flag) values (#{eventId}, #{scheduleName}, #{scheduleTime}, #{location},#{description},NOW(),NOW(),0)")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    public void insertSchedule(EventSchedule eventSchedule);
}




