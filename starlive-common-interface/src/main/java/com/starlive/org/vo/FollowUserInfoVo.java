package com.starlive.org.vo;

import lombok.Data;

@Data
public class FollowUserInfoVo {
    private Long userId;
    private String username;
    private String avatarUrl;
    private String bio;
}
