package com.starlive.org.controller;

import com.starlive.org.dto.CommentsRequest;
import com.starlive.org.exception.ServiceException;
import com.starlive.org.result.WebResult;
import com.starlive.org.result.WebResultUtil;
import com.starlive.org.service.CommentsService;
import com.starlive.org.vo.CommentsResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/comments")
@Validated
public class CommentsController {
    @Autowired
    private CommentsService commentsService;
    @PostMapping("/addComment")//增加评论
    public WebResult<Void> addComment(@RequestBody CommentsRequest commentsRequest) {
         try {
             commentsService.insertComment(commentsRequest);
         }catch (ServiceException e){
             return WebResultUtil.failure(e);
         }
        return WebResultUtil.success();
    }
    @PostMapping("/addReply")//回复评论
    public WebResult<Void> addReply(@RequestBody CommentsRequest commentsRequest) {
        try{
            commentsService.insertComment(commentsRequest);
        }catch (ServiceException e){
            return WebResultUtil.failure(e);
        }
        return WebResultUtil.success();
}
   @PostMapping("/removeComment")//删除评论
    public WebResult<Void> removeComment(@RequestParam("id")String id, @RequestParam("userId")String  userId) {
        try{
            commentsService.removeComment(id,userId);
        }catch (ServiceException e){
            return WebResultUtil.failure(e);
        }
       return WebResultUtil.success();
    }
    @PostMapping("/updateLikesCount")//增加或减少点赞数    减少时num只能为1
    public WebResult<Void> updateRepliesCount(@RequestParam("id")String id,@RequestParam("num") Integer num,@RequestParam("type") String type) {
        try{
            commentsService.updateLikeCount(id,num,type);
        }catch (ServiceException e){
            return WebResultUtil.failure(e);
        }
        return WebResultUtil.success();
    }
    @GetMapping("/{videoId}")//获取评论
    public WebResult<List<CommentsResult>> getComments(@PathVariable String videoId) {
        List<CommentsResult> comments = commentsService.getComments(videoId);
        return WebResultUtil.success(comments);
    }
}
