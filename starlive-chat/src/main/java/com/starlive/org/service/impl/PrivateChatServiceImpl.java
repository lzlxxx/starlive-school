package com.starlive.org.service.impl;

import com.starlive.org.entity.Notice;
import com.starlive.org.mapper.FollowersMapper;
import com.starlive.org.mapper.NoticeMapper;
import com.starlive.org.model.ChatMessage;
import com.starlive.org.service.MessageSender;
import com.starlive.org.service.PrivateChatService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * 
 *
 * @author [Your Name]
 * @since [Version]
 */
@Slf4j
@Service
public class PrivateChatServiceImpl implements PrivateChatService {
    
    @Autowired
    private MessageFileStorage messageStorage;
    
    @Autowired
    private MessageSender messageSender;

    @Autowired
    private FollowersMapper followersMapper;

    @Autowired
    private NoticeMapper noticeMapper;
    
    private final ConcurrentMap<String, Boolean> onlineUsers = new ConcurrentHashMap<>();

    @Override
    public void sendMessage(ChatMessage message) {
        validateMessage(message);
        message.setMessageId(UUID.randomUUID().toString());
        message.setType(ChatMessage.MessageType.PRIVATE_CHAT);

        Long fromUserId = Long.parseLong(message.getFromUserId());
        Long toUserId = Long.parseLong(message.getToUserId());
        boolean mutual = followersMapper.isFollowing(fromUserId, toUserId)
                && followersMapper.isFollowing(toUserId, fromUserId);
        if (!mutual) {
            throw new IllegalArgumentException("互关后才可以发送私信");
        }

        messageSender.sendToUser(message.getToUserId(), message);

        Date now = new Date();
        int touched = noticeMapper.touchUnread(toUserId, fromUserId, "PRIVATE_CHAT", now);
        if (touched == 0) {
            Notice notice = new Notice();
            notice.setUserId(toUserId);
            notice.setActorId(fromUserId);
            notice.setType("PRIVATE_CHAT");
            notice.setReadFlag(0);
            notice.setCreateTime(now);
            noticeMapper.insert(notice);
        }
        
        log.debug("Private message sent from {} to {}", 
                message.getFromUserId(), message.getToUserId());
    }



    private void validateMessage(ChatMessage message) {
        if (message == null) {
            throw new IllegalArgumentException("消息不能为空");
        }
        if (message.getFromUserId() == null || message.getFromUserId().trim().isEmpty()) {
            throw new IllegalArgumentException("发送者ID不能为空");
        }
        if (message.getToUserId() == null || message.getToUserId().trim().isEmpty()) {
            throw new IllegalArgumentException("接收者ID不能为空");
        }
        if (message.getContent() == null || message.getContent().trim().isEmpty()) {
            throw new IllegalArgumentException("消息内容不能为空");
        }
    }

    private void validateUserIds(String... userIds) {
        for (String userId : userIds) {
            if (userId == null || userId.trim().isEmpty()) {
                throw new IllegalArgumentException("用户ID不能为空");
            }
        }
    }
} 