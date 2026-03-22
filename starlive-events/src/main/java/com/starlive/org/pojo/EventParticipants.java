package com.starlive.org.pojo;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

//CREATE TABLE event_participants (
//        id BIGINT PRIMARY KEY AUTO_INCREMENT,
//        event_id BIGINT NOT NULL COMMENT '活动ID',
//        user_id BIGINT NOT NULL COMMENT '参与者用户ID',
//        status ENUM('registered', 'attended', 'cancelled') DEFAULT 'registered' COMMENT '参与状态',
//create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '报名时间',
//update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
//del_flag TINYINT(1) DEFAULT 0 COMMENT '逻辑删除标志，0为未删除，1为已删除'
//        );
@TableName(value ="event_participants")
@Data
public class EventParticipants {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long eventId;
    private Long userId;
    private String status;
    private String createTime;
    private String updateTime;
    private Integer delFlag;
    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
