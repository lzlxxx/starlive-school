package com.starlive.org.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.starlive.org.dto.CommentsRequest;
import com.starlive.org.pojo.Comments;
import com.starlive.org.vo.CommentsResult;

import java.util.List;

/**
* @author nan
* @description 针对表【comments(è§†é¢‘è¯„è®ºè¡¨)】的数据库操作Service
* @createDate 2024-10-29 17:14:28
*/
public interface CommentsService extends IService<Comments> {
    public void insertComment(CommentsRequest commentsRequest);
    public void removeComment(String commentId,String userId);
    public void updateLikeCount(String commentId,Integer num,String userId);
    public List<CommentsResult> getComments(String videoId);
}
