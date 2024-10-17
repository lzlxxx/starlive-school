package com.starlive.org.Pojo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//{
//        "userId": "string",  // 用户ID
//        "contentId": "string", // 视频或直播ID
//        "isCancel": "int",     //是否取消   0是1否
//        "num": "int",          //点赞数     直播可以多个   视频默认为1
//        "type": "string"      // 类型，"video" 或 "live"
//        }
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LikeRequest {
    public String userId;//用户ID
    public String contentId;//视频或直播ID
    public int isCancel;//是否取消   0是1否
    public int num;//点赞数     直播可以多个   视频默认为1
    public String type;//类型，"video" 或 "live"
}
