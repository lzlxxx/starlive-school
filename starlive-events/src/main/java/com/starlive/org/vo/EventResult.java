package com.starlive.org.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Date;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EventResult {
    public Long id;//活动id
    public Long organizerId;//活动组织id
    public String organizerName; // 组织者名称
    public String title;//活动标题
    public String description;//活动描述
    public String location;//活动地点
    private Date startTime; // 活动开始时间
    private Date endTime;//活动结束时间
    public String status;//活动状态

    public EventResult(Long event_id,Long organizer_id){
        this.id=event_id;
        this.organizerId=organizer_id;
    }
}
