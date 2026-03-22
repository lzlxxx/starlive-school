package com.starlive.org.dto;

 
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//{
//        "userId": "string",  // 用户ID
//        "authorId": "string", // 被关注ID
//        }

@AllArgsConstructor
@NoArgsConstructor
@Data
public class FollowRequest {
    private String userId;
    private String authorId;
    private String followerId;
    private String followedId;
}
