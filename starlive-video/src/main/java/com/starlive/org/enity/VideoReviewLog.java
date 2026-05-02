package com.starlive.org.enity;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
public class VideoReviewLog implements Serializable {
    private Long id;
    private Integer videoId;
    private String action;
    private Long reviewerId;
    private String reason;
    private Date createdTime;
}
