package com.starlive.org.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.starlive.org.model.ChatMessage;
import com.starlive.org.service.MessageSender;
import io.netty.channel.Channel;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Slf4j
@Component
public class MessageSenderImpl implements MessageSender {

    @Autowired
    private ObjectMapper objectMapper;

    private final Map<String, Channel> userChannels = new ConcurrentHashMap<>();

    @Override
    public void sendToUser(String userId, ChatMessage message) {
        Channel channel = userChannels.get(userId);
        if (channel != null && channel.isActive()) {
            try {
                // 确保时间戳格式正确
                if (message.getTimestamp() == null) {
                    message.setTimestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
                }
                
                String messageJson = objectMapper.writeValueAsString(message);
                log.debug("Sending message to user {}: {}", userId, messageJson);
                
                // 使用新的 TextWebSocketFrame 实例
                channel.writeAndFlush(new TextWebSocketFrame(messageJson));
                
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
            // 确保时间戳格式正确
            message.setTimestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            
            String messageJson = objectMapper.writeValueAsString(message);
            log.debug("Sending room message: {}", messageJson);
            
            // 为每个用户创建新的 TextWebSocketFrame 实例
            for (String userId : roomUsers) {
                if (!userId.equals(message.getFromUserId())) {
                    Channel channel = userChannels.get(userId);
                    if (channel != null && channel.isActive()) {
                        channel.writeAndFlush(new TextWebSocketFrame(messageJson));
                        log.debug("Message sent to user: {}", userId);
                    }
                }
            }
            
            // 给发送者发送消息
            Channel senderChannel = userChannels.get(message.getFromUserId());
            if (senderChannel != null && senderChannel.isActive()) {
                senderChannel.writeAndFlush(new TextWebSocketFrame(messageJson));
                log.debug("Message sent back to sender: {}", message.getFromUserId());
            }
            
        } catch (Exception e) {
            log.error("Error sending message to room: {}, message: {}", roomId, message, e);
        }
    }

    @Override
    public void bindUserChannel(String userId, Channel channel) {
        userChannels.put(userId, channel);
        log.debug("User channel bound: {}", userId);
    }

    @Override
    public void unbindUserChannel(String userId) {
        userChannels.remove(userId);
        log.debug("User channel unbound: {}", userId);
    }
} 