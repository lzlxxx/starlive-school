package com.starlive.org.service.impl;

import com.starlive.org.entity.User;
import com.starlive.org.model.ChatMessage;
import com.starlive.org.model.ChatMessage.MessageType;

import com.starlive.org.service.ActivityChatService;
import com.starlive.org.service.ChatImageService;
import com.starlive.org.service.MessageSender;

import com.starlive.org.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Slf4j
@Service
public class ActivityChatServiceImpl implements ActivityChatService {
    
    @Autowired
    private MessageSender messageSender;
    
    @Autowired
    private MessageFileStorage messageStorage;
    
    @Autowired
    private UserService userService;

   @Autowired
    private ChatImageService chatImageService;

    // 存储活动的在线用户，key是活动ID，value是用户ID集合
    private final ConcurrentMap<String, Set<String>> activityUsers = new ConcurrentHashMap<>();

    @Override
    public void joinActivity(String userId, String activityId) {
        validateUserAndActivity(userId, activityId);
        
        // 将用户添加到活动在线用户集合中
        activityUsers.computeIfAbsent(activityId, k -> new CopyOnWriteArraySet<>()).add(userId);
        
        // 创建并发送系统消息通知其他用户
        ChatMessage joinMessage = createSystemMessage(activityId, userId, "加入了活动聊天");
        sendActivityMessage(joinMessage);
        
        log.debug("User {} joined activity {}", userId, activityId);
    }

    @Override
    public void leaveActivity(String userId, String activityId) {
        validateUserAndActivity(userId, activityId);
        
        Set<String> users = activityUsers.get(activityId);
        if (users != null && users.remove(userId)) {
            // 创建并发送系统消息通知其他用户
            ChatMessage leaveMessage = createSystemMessage(activityId, userId, "离开了活动聊天");
            sendActivityMessage(leaveMessage);
            
            // 如果活动没有用户了，清理活动
            if (users.isEmpty()) {
                activityUsers.remove(activityId);
                log.debug("Activity {} removed due to no users", activityId);
            }
            
            log.debug("User {} left activity {}", userId, activityId);
        }
    }

    @Override
    public void sendActivityMessage(ChatMessage message) {
        if (message == null || message.getActivityId() == null || message.getFromUserId() == null) {
            throw new IllegalArgumentException("Invalid message: missing required fields");
        }
        // 处理图片消息
        if (message.getType() == ChatMessage.MessageType.IMAGE && message.getImageData() != null) {
            String imageUrl = chatImageService.handleBase64Image(message.getImageData(), message.getFromUserId());
            message.setImageUrl(imageUrl);
            message.setImageData(null); // 清除base64数据，避免消息过大
        }
        String activityId = message.getActivityId();
        Set<String> users = activityUsers.get(activityId);
        
        if (users != null && !users.isEmpty()) {
            log.debug("Sending message to activity {}, users: {}", activityId, users);
            
            // 设置消息属性
            message.setMessageId(UUID.randomUUID().toString());
            message.setTimestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

            
            // 设置发送者用户名
            try {
                User fromUser = userService.getUserById(Long.valueOf(message.getFromUserId()));
                message.setFromUserName(fromUser.getUsername());
            } catch (Exception e) {
                log.warn("Failed to get user info for ID: {}", message.getFromUserId(), e);
            }

            // 保存消息
            messageStorage.saveActivityMessage(message);
            
            // 发送消息给活动内的所有用户
            messageSender.sendToActivity(activityId, message, users);
        } else {
            log.warn("Activity not found or empty: {}", activityId);
            throw new IllegalStateException("Activity not found or empty: " + activityId);
        }
    }

    @Override
    public List<ChatMessage> getActivityMessageHistory(String activityId, int limit) {
        validateActivityId(activityId);
        return messageStorage.getActivityMessages(activityId, limit);
    }

    @Override
    public int getActivityOnlineCount(String activityId) {
        validateActivityId(activityId);
        Set<String> users = activityUsers.get(activityId);
        return users != null ? users.size() : 0;
    }

    @Override
    public boolean isUserInActivity(String userId, String activityId) {
        validateUserAndActivity(userId, activityId);
        Set<String> users = activityUsers.get(activityId);
        return users != null && users.contains(userId);
    }

    @Override
    public List<String> getActivityOnlineUsers(String activityId) {
        validateActivityId(activityId);
        Set<String> users = activityUsers.get(activityId);
        return users != null ? new ArrayList<>(users) : Collections.emptyList();
    }

    private void validateUserAndActivity(String userId, String activityId) {
        if (userId == null || userId.isEmpty()) {
            throw new IllegalArgumentException("用户ID不能为空");
        }
        validateActivityId(activityId);
    }

    private void validateActivityId(String activityId) {
        if (activityId == null || activityId.isEmpty()) {
            throw new IllegalArgumentException("活动ID不能为空");
        }
    }

    private ChatMessage createSystemMessage(String activityId, String userId, String action) {
        ChatMessage message = new ChatMessage();
        message.setType(MessageType.SYSTEM);
        message.setActivityId(activityId);
        message.setFromUserId(userId);
        message.setMessageId(UUID.randomUUID().toString());
        message.setTimestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        
        try {
            User user = userService.getUserById(Long.valueOf(userId));
            message.setContent(user.getUsername() + " " + action);
        } catch (Exception e) {
            message.setContent("用户 " + userId + " " + action);
            log.warn("Failed to get user info for ID: {}", userId, e);
        }
        
        return message;
    }
} 