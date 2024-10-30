package com.starlive.org.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.starlive.org.dto.CommentsRequest;
import com.starlive.org.exception.ServiceException;
import com.starlive.org.mapper.CommentsMapper;
import com.starlive.org.pojo.Comments;
import com.starlive.org.service.CommentsService;
import com.starlive.org.vo.CommentsResult;
import com.starlive.org.vo.Reply;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
* @author nan
* @description 针对表【comments(è§†é¢‘è¯„è®ºè¡¨)】的数据库操作Service实现
* @createDate 2024-10-29 17:14:28
*/
@Service
public class CommentsServiceImpl extends ServiceImpl<CommentsMapper, Comments>
    implements CommentsService{
    @Autowired
    private CommentsMapper commentsMapper;

    @Override
    public List<CommentsResult> getComments(String videoId) {
        // 1、获取一级评论
        List<CommentsResult> topComments = commentsMapper.getAllTopComments(videoId);
        System.out.println(topComments);
        // 2.获取所有回复
        List<Reply> replies = commentsMapper.getReplies(videoId);
        System.out.println(replies);
        // 3.将回复对应到其的一级评论中
        Map<String, List<Reply>> repliesMap = replies.stream()
                .collect(Collectors.groupingBy(Reply::getFatherCommentId));
        for (CommentsResult comment : topComments) {
            List<Reply> commentReplies = repliesMap.get(comment.getCommentId());
            if (commentReplies != null) {
                comment.setReplies(commentReplies);
            }
        }
        return topComments;
    }

    @Override
    public void insertComment(CommentsRequest commentsRequest){//插入评论或回复
        //1、获取被回复的评论的id也就是一级评论
        String fatherCommentId = commentsRequest.getFatherCommentId();
        try {
            Comments comments = getComments(commentsRequest);
            commentsMapper.insertComment(comments);
            //2.判断如果是回复评论的话也就是二级评论  则一级评论数+1
            if (fatherCommentId != null) {
                commentsMapper.addRepliesCount(fatherCommentId);
            }
        }catch(Exception e){
            throw new ServiceException("操作失败");
        }
    }
    @Override
    public void removeComment(String commentId,String userId) {//删除评论或回复
        //1、根据评论id获取评论信息
        Comments commentById = commentsMapper.getCommentById(commentId);
        if (commentById == null) {
            throw new ServiceException("评论不存在");
        }
        if (!commentById.getFromUserId().equals(userId)) {
            throw new ServiceException("无权限删除");
        }
        //2.删除评论
        commentsMapper.deleteComment(commentId);
        String fatherCommentId = commentById.getFatherCommentId();
        //3.如果该评论是回复评论的话 则一级评论数-1
        if (fatherCommentId != null) {
         commentsMapper.reduceRepliesCount(fatherCommentId);
        }
    }

    @Override
    public void updateLikeCount(String commentId, Integer num, String type) {
        try {
            //1，根据前端返回的类型判断是点赞还是取消点赞    取消点赞的话num只能为1
            switch (type) {
                case "1":
                    commentsMapper.addLikesCount(commentId, num);
                    break;
                case "0":
                    commentsMapper.reduceLikesCount(commentId);
                    break;
            }
        }catch (Exception e){
            throw new ServiceException("操作失败");
        }
    }

    private static Comments getComments(CommentsRequest commentsRequest) {
        //将请求参数转换为实体类
        Comments comments = new Comments();
        comments.setId(commentsRequest.getId());
        comments.setFatherCommentId(commentsRequest.getFatherCommentId());
        comments.setToUserId(commentsRequest.getToUserId());
        comments.setVideoId(commentsRequest.getVideoId());
        comments.setFromUserId(commentsRequest.getFromUserId());
        comments.setComment(commentsRequest.getComment());
        comments.setCreateTime(new Date());
        comments.setUpdateTime(new Date());
        return comments;
    }
}




