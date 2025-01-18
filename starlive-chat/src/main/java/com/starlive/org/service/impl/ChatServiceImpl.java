package com.starlive.org.service.impl;

import com.starlive.org.handler.ChatMessageHandler;
import com.starlive.org.model.ChatMessage;
import com.starlive.org.service.ChatService;
import com.starlive.org.service.MessageFileStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.Set;

/**
 * 聊天服务实现类
 * 实现了聊天系统的核心业务逻辑
 */
@Slf4j
@Service
public class ChatServiceImpl implements ChatService {

    @Autowired
    private MessageFileStorage messageStorage;
    
    @Autowired
    private ChatMessageHandler chatMessageHandler;

    // 在线用户和房间用户映射
    private final ConcurrentMap<String, Set<String>> roomUsers = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, Boolean> onlineUsers = new ConcurrentHashMap<>();

    @Override
    public void sendPrivateMessage(ChatMessage message) {
        validateMessage(message);
        message.setMessageId(UUID.randomUUID().toString());
        message.setTimestamp(String.valueOf(LocalDateTime.now()));
        
        // 存储消息
        messageStorage.savePrivateMessage(message);
        
        // 发送消息
        chatMessageHandler.handlePrivateChat(message);
    }

    @Override
    public void sendRoomMessage(ChatMessage message) {
        validateMessage(message);
        message.setMessageId(UUID.randomUUID().toString());
        message.setTimestamp(String.valueOf(LocalDateTime.now()));
        
        // 存储消息
        messageStorage.saveRoomMessage(message);
        
        // 发送消息
        chatMessageHandler.handleRoomChat(message);
    }

    @Override
    public List<ChatMessage> getPrivateMessageHistory(String fromUserId, String toUserId, int limit) {
        return messageStorage.getPrivateMessages(fromUserId, toUserId, limit);
    }

    @Override
    public List<ChatMessage> getRoomMessageHistory(String roomId, int limit) {
        return messageStorage.getRoomMessages(roomId, limit);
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
            joinMessage.setTimestamp(String.valueOf(LocalDateTime.now()));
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
            leaveMessage.setTimestamp(String.valueOf(LocalDateTime.now()));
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
            throw new IllegalArgumentException("消息不能为空");
        }
        if (message.getFromUserId() == null || message.getFromUserId().trim().isEmpty()) {
            throw new IllegalArgumentException("发送者ID不能为空");
        }
        if (message.getContent() == null || message.getContent().trim().isEmpty()) {
            throw new IllegalArgumentException("消息内容不能为空");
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