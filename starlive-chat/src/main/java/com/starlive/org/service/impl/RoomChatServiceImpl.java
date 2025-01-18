package com.starlive.org.service.impl;

import com.starlive.org.entity.User;
import com.starlive.org.model.ChatMessage;
import com.starlive.org.service.MessageFileStorage;
import com.starlive.org.service.MessageSender;
import com.starlive.org.service.RoomChatService;
import com.starlive.org.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Slf4j
@Service
public class RoomChatServiceImpl implements RoomChatService {
    
    @Autowired
    private MessageFileStorage messageStorage;

    @Autowired
    private MessageSender messageSender;

    @Autowired
    private UserService userService;
    
    private final ConcurrentMap<String, Set<String>> roomUsers = new ConcurrentHashMap<>();

    @Override
    public void sendMessage(ChatMessage message) {
        String roomId = message.getRoomId();
        Set<String> users = roomUsers.get(roomId);
        
        if (users != null && !users.isEmpty()) {
            log.debug("Sending message to room {}, users: {}", roomId, users);
            
            // 保存消息到文件
            message.setMessageId(UUID.randomUUID().toString());
            message.setTimestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            User fromUser =userService.getUserById(Long.valueOf(message.getFromUserId()));
            message.setFromUserName(fromUser.getUsername());

            messageStorage.saveRoomMessage(message);
            
            // 发送消息给房间内的所有用户
            messageSender.sendToRoom(roomId, message, users);
        } else {
            log.warn("Room not found or empty: {}", roomId);
        }
    }

    @Override
    public void joinRoom(String userId, String roomId) {
        validateUserIds(userId);
        validateRoomId(roomId);
        
        roomUsers.computeIfAbsent(roomId, k -> new CopyOnWriteArraySet<>()).add(userId);
        
        ChatMessage joinMessage = new ChatMessage();
        joinMessage.setMessageId(UUID.randomUUID().toString());
        joinMessage.setFromUserId(userId);
        joinMessage.setRoomId(roomId);
        joinMessage.setType(ChatMessage.MessageType.JOIN_ROOM);
        joinMessage.setTimestamp(String.valueOf(LocalDateTime.now()));
        joinMessage.setContent("用户加入房间");
        
        messageSender.sendToRoom(roomId, joinMessage, getRoomUsers(roomId));
        log.info("User {} joined room {}", userId, roomId);
    }

    @Override
    public void leaveRoom(String userId, String roomId) {
        validateUserIds(userId);
        validateRoomId(roomId);
        
        Set<String> users = roomUsers.get(roomId);
        if (users != null) {
            users.remove(userId);
        }
        
        ChatMessage leaveMessage = new ChatMessage();
        leaveMessage.setMessageId(UUID.randomUUID().toString());
        leaveMessage.setFromUserId(userId);
        leaveMessage.setRoomId(roomId);
        leaveMessage.setType(ChatMessage.MessageType.LEAVE_ROOM);
        leaveMessage.setTimestamp(String.valueOf(LocalDateTime.now()));
        leaveMessage.setContent("用户离开房间");
        
        messageSender.sendToRoom(roomId, leaveMessage, getRoomUsers(roomId));
        log.info("User {} left room {}", userId, roomId);
    }

    @Override
    public List<ChatMessage> getMessageHistory(String roomId, int limit) {
        validateRoomId(roomId);
        return messageStorage.getRoomMessages(roomId, limit);
    }

    @Override
    public Set<String> getRoomUsers(String roomId) {
        return roomUsers.getOrDefault(roomId, new CopyOnWriteArraySet<>());
    }

    @Override
    public int getRoomOnlineCount(String roomId) {
        Set<String> users = roomUsers.get(roomId);
        return users != null ? users.size() : 0;
    }

    private void validateMessage(ChatMessage message) {
        if (message == null) {
            throw new IllegalArgumentException("消息不能为空");
        }
        if (message.getFromUserId() == null || message.getFromUserId().trim().isEmpty()) {
            throw new IllegalArgumentException("发送者ID不能为空");
        }
        if (message.getRoomId() == null || message.getRoomId().trim().isEmpty()) {
            throw new IllegalArgumentException("房间ID不能为空");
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

    private void validateRoomId(String roomId) {
        if (roomId == null || roomId.trim().isEmpty()) {
            throw new IllegalArgumentException("房间ID不能为空");
        }
    }
} 