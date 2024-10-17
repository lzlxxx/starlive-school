package com.starlive.org.Pojo;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Component;

//{
//        "userId": "string",  // 用户ID
//        "authorId": "string", // 被关注ID
//        }
@Component
@AllArgsConstructor
@NoArgsConstructor
@Data
public class FollowRequest {
    public String userId;
    public String authorId;
}
