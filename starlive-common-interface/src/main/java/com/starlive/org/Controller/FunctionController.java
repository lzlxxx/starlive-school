package com.starlive.org.Controller;

import com.starlive.org.Pojo.LikeRequest;
import com.starlive.org.Pojo.Result;
import com.starlive.org.Service.LikeServiceRegistry;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/function")
public class LikeController {
   @GetMapping("/xxx")
    public Result xxx(@RequestBody LikeRequest likeRequest) {
       String userId = likeRequest.getUserId();
       String contentId = likeRequest.getContentId();
       int isCancel = likeRequest.getIsCancel();
       int num = likeRequest.getNum();
       String type = likeRequest.getType();
       return  LikeServiceRegistry.serviceMap.get(type).Likes(contentId, num, isCancel);
    }

}
