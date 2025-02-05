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
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Component
public class MessageSenderImpl implements MessageSender {

    @Autowired
    private ObjectMapper objectMapper;

    // 存储用户ID和WebSocket连接的映射,一个用户可能有多个设备连接
    private final Map<String, Set<Channel>> userChannels = new ConcurrentHashMap<>();

    @Override
    public void sendToUser(String userId, ChatMessage message) {
        Set<Channel> channels = userChannels.get(userId);
        if (channels != null && !channels.isEmpty()) {
            String messageJson;
            try {
                messageJson = objectMapper.writeValueAsString(message);
                TextWebSocketFrame frame = new TextWebSocketFrame(messageJson);
                
                // 发送到该用户的所有活跃设备
                channels.forEach(channel -> {
                    if (channel.isActive()) {
                        channel.writeAndFlush(frame.retain());
                    } else {
                        channels.remove(channel);
                    }
                });
                
                // 如果没有活跃设备了,清理映射
                if (channels.isEmpty()) {
                    userChannels.remove(userId);
                }
            } catch (Exception e) {
                log.error("Error sending message to user {}", userId, e);
            }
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
                    Channel channel = (Channel) userChannels.get(userId);
                    if (channel != null && channel.isActive()) {
                        channel.writeAndFlush(new TextWebSocketFrame(messageJson));
                        log.debug("Activity message sent to user: {}", userId);
                    }
                }
            }
            
            // 给发送者发送消息（回显）
            if (message.getFromUserId() != null) {
                Channel senderChannel = (Channel) userChannels.get(message.getFromUserId());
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
        userChannels.computeIfAbsent(userId, k -> ConcurrentHashMap.newKeySet()).add(channel);
        log.debug("User {} bound to channel {}", userId, channel.id());
    }

    @Override
    public void unbindUserChannel(String userId) {
        Set<Channel> channels = userChannels.get(userId);
        if (channels != null) {
            channels.removeIf(channel -> !channel.isActive());
            if (channels.isEmpty()) {
                userChannels.remove(userId);
            }
        }
        log.debug("Unbound user {}", userId);
    }

    @Override
    public List<Channel> getUserChannels(String userId) {
        Set<Channel> channels = userChannels.get(userId);
        if (channels == null) {
            return Collections.emptyList();
        }
        // 过滤出活跃的channel
        return channels.stream()
            .filter(Channel::isActive)
            .collect(Collectors.toList());
    }

    private void ensureMessageTimestamp(ChatMessage message) {
        if (message.getTimestamp() == null) {
            message.setTimestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        }
    }
} 