package com.starlive.org.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.starlive.org.model.ChatMessage;
import com.starlive.org.service.MessageSender;
import io.netty.channel.Channel;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class MessageSenderImpl implements MessageSender {

    @Autowired
    private ObjectMapper objectMapper;

    // 存储用户ID和WebSocket连接的映射
    private final Map<String, Channel> userChannels = new ConcurrentHashMap<>();

    @Override
    public void sendToUser(String userId, ChatMessage message) {
        Channel channel = userChannels.get(userId);
        if (channel != null && channel.isActive()) {
            try {
                ensureMessageTimestamp(message);
                String messageJson = objectMapper.writeValueAsString(message);
                channel.writeAndFlush(new TextWebSocketFrame(messageJson));
                log.debug("Message sent to user {}: {}", userId, messageJson);
            } catch (Exception e) {
                log.error("Error sending message to user: {}", userId, e);
            }
        } else {
            log.warn("User channel not found or inactive: {}", userId);
        }
    }

    @Override
    public void sendToRoom(String roomId, ChatMessage message, Collection<String> roomUsers) {
        try {
            ensureMessageTimestamp(message);
            String messageJson = objectMapper.writeValueAsString(message);
            log.debug("Sending room message: {}", messageJson);
            
            // 发送给房间内的其他用户
            for (String userId : roomUsers) {
                if (!userId.equals(message.getFromUserId())) {
                    sendToUser(userId, message);
                }
            }
            
            // 给发送者发送消息（回显）
            if (message.getFromUserId() != null) {
                sendToUser(message.getFromUserId(), message);
            }
        } catch (Exception e) {
            log.error("Error sending message to room: {}", roomId, e);
        }
    }

    @Override
    public void sendToActivity(String activityId, ChatMessage message, Collection<String> activityUsers) {
        try {
            ensureMessageTimestamp(message);
            String messageJson = objectMapper.writeValueAsString(message);
            log.debug("Sending activity message: {}", messageJson);
            
            // 发送给活动内的所有用户
            for (String userId : activityUsers) {
                if (!userId.equals(message.getFromUserId())) {
                    Channel channel = userChannels.get(userId);
                    if (channel != null && channel.isActive()) {
                        channel.writeAndFlush(new TextWebSocketFrame(messageJson));
                        log.debug("Activity message sent to user: {}", userId);
                    }
                }
            }
            
            // 给发送者发送消息（回显）
            if (message.getFromUserId() != null) {
                Channel senderChannel = userChannels.get(message.getFromUserId());
                if (senderChannel != null && senderChannel.isActive()) {
                    senderChannel.writeAndFlush(new TextWebSocketFrame(messageJson));
                    log.debug("Activity message sent back to sender: {}", message.getFromUserId());
                }
            }
        } catch (Exception e) {
            log.error("Error sending message to activity: {}", activityId, e);
        }
    }

    @Override
    public void bindUserChannel(String userId, Channel channel) {
        if (userId != null && channel != null) {
            Channel oldChannel = userChannels.put(userId, channel);
            if (oldChannel != null && oldChannel != channel) {
                // 关闭旧的连接
                oldChannel.close();
                log.debug("Closed old channel for user: {}", userId);
            }
            log.debug("User channel bound: {}", userId);
        }
    }

    @Override
    public void unbindUserChannel(String userId) {
        if (userId != null) {
            Channel channel = userChannels.remove(userId);
            if (channel != null) {
                channel.close();
                log.debug("User channel unbound and closed: {}", userId);
            }
        }
    }

    private void ensureMessageTimestamp(ChatMessage message) {
        if (message.getTimestamp() == null) {
            message.setTimestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        }
    }
} 