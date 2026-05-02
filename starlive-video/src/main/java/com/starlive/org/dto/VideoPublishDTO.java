package com.starlive.org.dto;

import lombok.Data;

@Data
public class VideoPublishDTO {
    private String md5;
    private Long userId;
    private String title;
    private String description;
    private String tags;
    private String category;
    private String thumbnailPath;
    private String privacy;
}

