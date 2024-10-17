package com.starlive.org.Dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
@NoArgsConstructor
@Data
public class LikeResult {
    public String likeCount;//点赞总数
    public boolean status;//用户的点赞状态
}
