package com.starlive.org.service.impl;

import com.starlive.org.handler.ChatMessageHandler;
import com.starlive.org.model.ChatMessage;
import com.starlive.org.service.ChatService;
import com.starlive.org.service.RedisChatMessageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 聊天服务实现类
 * 实现了聊天系统的核心业务逻辑
 */
@Slf4j
@Service
public class ChatServiceImpl implements ChatService {

    @Autowired
    private RedisChatMessageService messageService;
    
    @Autowired
    private ChatMessageHandler chatMessageHandler;

    @Override
    public void sendPrivateMessage(ChatMessage message) {
        try {
            validateMessage(message);
            
            // 设置消息基本信息
            message.setMessageId(UUID.randomUUID().toString());
            message.setTimestamp(LocalDateTime.now());
            message.setType(ChatMessage.MessageType.PRIVATE_CHAT);
            
            // 存储并发送消息
            messageService.savePrivateMessage(message);
            chatMessageHandler.handlePrivateChat(message);
            
            log.info("Private message sent: {}", message.getMessageId());
        } catch (Exception e) {
            log.error("Error sending private message", e);
            throw new RuntimeException("Failed to send private message", e);
        }
    }

    @Override
    public void sendRoomMessage(ChatMessage message) {
        try {
            validateMessage(message);
            
            // 设置消息基本信息
            message.setMessageId(UUID.randomUUID().toString());
            message.setTimestamp(LocalDateTime.now());
            message.setType(ChatMessage.MessageType.ROOM_CHAT);
            
            // 存储并发送消息
            messageService.saveRoomMessage(message);
            chatMessageHandler.handleRoomChat(message);
            
            log.info("Room message sent: {}", message.getMessageId());
        } catch (Exception e) {
            log.error("Error sending room message", e);
            throw new RuntimeException("Failed to send room message", e);
        }
    }

    @Override
    public List<ChatMessage> getPrivateMessageHistory(String fromUserId, String toUserId, int limit) {
        try {
            validateUserIds(fromUserId, toUserId);
            return messageService.getPrivateMessages(fromUserId, toUserId, limit);
        } catch (Exception e) {
            log.error("Error getting private message history", e);
            throw new RuntimeException("Failed to get private message history", e);
        }
    }

    @Override
    public List<ChatMessage> getRoomMessageHistory(String roomId, int limit) {
        try {
            validateRoomId(roomId);
            return messageService.getRoomMessages(roomId, limit);
        } catch (Exception e) {
            log.error("Error getting room message history", e);
            throw new RuntimeException("Failed to get room message history", e);
        }
    }

    @Override
    public void joinRoom(String userId, String roomId) {
        try {
            validateUserIds(userId);
            validateRoomId(roomId);

            ChatMessage joinMessage = new ChatMessage();
            joinMessage.setMessageId(UUID.randomUUID().toString());
            joinMessage.setFromUserId(userId);
            joinMessage.setRoomId(roomId);
            joinMessage.setType(ChatMessage.MessageType.JOIN_ROOM);
            joinMessage.setTimestamp(LocalDateTime.now());
            joinMessage.setContent("用户加入房间");

            chatMessageHandler.handleJoinRoom(joinMessage, null);
            log.info("User {} joined room {}", userId, roomId);
        } catch (Exception e) {
            log.error("Error joining room", e);
            throw new RuntimeException("Failed to join room", e);
        }
    }

    @Override
    public void leaveRoom(String userId, String roomId) {
        try {
            validateUserIds(userId);
            validateRoomId(roomId);

            ChatMessage leaveMessage = new ChatMessage();
            leaveMessage.setMessageId(UUID.randomUUID().toString());
            leaveMessage.setFromUserId(userId);
            leaveMessage.setRoomId(roomId);
            leaveMessage.setType(ChatMessage.MessageType.LEAVE_ROOM);
            leaveMessage.setTimestamp(LocalDateTime.now());
            leaveMessage.setContent("用户离开房间");

            chatMessageHandler.handleLeaveRoom(leaveMessage);
            log.info("User {} left room {}", userId, roomId);
        } catch (Exception e) {
            log.error("Error leaving room", e);
            throw new RuntimeException("Failed to leave room", e);
        }
    }

    @Override
    public int getRoomOnlineCount(String roomId) {
        // 实现获取房间在线用户数的逻辑
        return 0; // 待实现
    }

    @Override
    public boolean isUserOnline(String userId) {
        // 实现检查用户是否在线的逻辑
        return false; // 待实现
    }

    private void validateMessage(ChatMessage message) {
        if (message == null) {
            throw new IllegalArgumentException("Message cannot be null");
        }
        if (message.getFromUserId() == null || message.getFromUserId().trim().isEmpty()) {
            throw new IllegalArgumentException("Sender ID cannot be empty");
        }
        if (message.getContent() == null || message.getContent().trim().isEmpty()) {
            throw new IllegalArgumentException("Message content cannot be empty");
        }
    }

    private void validateUserIds(String... userIds) {
        for (String userId : userIds) {
            if (userId == null || userId.trim().isEmpty()) {
                throw new IllegalArgumentException("User ID cannot be empty");
            }
        }
    }

    private void validateRoomId(String roomId) {
        if (roomId == null || roomId.trim().isEmpty()) {
            throw new IllegalArgumentException("Room ID cannot be empty");
        }
    }
}