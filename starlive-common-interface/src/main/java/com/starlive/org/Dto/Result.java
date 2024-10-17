package com.starlive.org.Pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Component;

//        "likeCount": 123,               // 当前内容的点赞总数
//                "status": "liked",              // 用户的点赞状态
//                "type": "video",                // 点赞内容的类型
//                "contentId": "abc123",          // 点赞对象的ID
//                "userId": "user456",            // 用户ID（可选）
//
@Component
@AllArgsConstructor
@NoArgsConstructor
@Data
public class Result<T> {
    public T data;
    public String message;
    public String code;
}
