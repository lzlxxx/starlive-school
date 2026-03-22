package com.starlive.org.vo;

import lombok.Data;

import java.util.Date;

@Data
public class NoticeVo {
    private Long id;
    private Long userId;
    private Long actorId;
    private String actorName;
    private String actorAvatarUrl;
    private String type;
    private Integer readFlag;
    private Date createTime;
}
