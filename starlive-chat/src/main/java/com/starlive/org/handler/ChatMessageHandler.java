package com.starlive.org.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.starlive.org.model.ChatMessage;
import com.starlive.org.service.MessageFileStorage;
import com.starlive.org.service.UserService;
import com.starlive.org.entity.User;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler.Sharable;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;

/**
 * WebSocket消息处理器
 */
@Slf4j
@Component
@Sharable
public class ChatMessageHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    @Autowired
    private MessageFileStorage messageStorage;
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private ObjectMapper objectMapper;
    
    // 添加Channel到userId的反向映射
    private static final Map<Channel, String> channelUserMap = new ConcurrentHashMap<>();
    private static final Map<String, Channel> userChannelMap = new ConcurrentHashMap<>();
    private static final Map<String, Set<String>> roomUsersMap = new ConcurrentHashMap<>();

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame frame) throws Exception {
        String content = frame.text();
        ChatMessage message = objectMapper.readValue(content, ChatMessage.class);
        
        // 设置基本信息
        message.setMessageId(generateMessageId());
        message.setTimestamp(LocalDateTime.now());
        
        log.info("Received message: {}", message);
        
        switch (message.getType()) {
            case PRIVATE_CHAT:
                handlePrivateChat(message);
                break;
            case ROOM_CHAT:
                handleRoomChat(message);
                break;
            case JOIN_ROOM:
                handleJoinRoom(message, ctx.channel());
                break;
            case LEAVE_ROOM:
                handleLeaveRoom(message);
                break;
            case HEARTBEAT:
                // 心跳消息，不需要处理
                break;
        }
    }

    /**
     * 发送私聊消息
     */
    public void sendPrivateMessage(ChatMessage message) {
        try {
            // 设置消息ID和时间戳
            message.setMessageId(generateMessageId());
            message.setTimestamp(LocalDateTime.now());

            // 验证发送者和接收者是否是好友关系
            boolean isFriend = userService.isFriend(
                Long.parseLong(message.getFromUserId()), 
                Long.parseLong(message.getToUserId())
            );
            
            if (!isFriend) {
                log.warn("User {} is not friend with {}", 
                    message.getFromUserId(), message.getToUserId());
                return;
            }
            
            // 获取用户信息
            User fromUser = userService.getUserById(Long.parseLong(message.getFromUserId()));
            if (fromUser != null) {
                message.setFromUserName(fromUser.getUsername());
            }
            
            // 存储消息到文件
            messageStorage.savePrivateMessage(message);
            
            // 发送消息给接收者
            Channel receiverChannel = userChannelMap.get(message.getToUserId());
            if (receiverChannel != null && receiverChannel.isActive()) {
                receiverChannel.writeAndFlush(
                    new TextWebSocketFrame(objectMapper.writeValueAsString(message))
                );
                log.info("Private message sent to user: {}", message.getToUserId());
            } else {
                log.warn("Receiver is offline or Channel is inactive: {}", message.getToUserId());
            }
        } catch (Exception e) {
            log.error("Error sending private message", e);
            throw new RuntimeException("Failed to send private message", e);
        }
    }

    /**
     * 发送房间消息
     */
    public void sendRoomMessage(ChatMessage message) {
        try {
            // 确保消息ID和时间戳已设置
            if (message.getMessageId() == null) {
                message.setMessageId(generateMessageId());
            }
            if (message.getTimestamp() == null) {
                message.setTimestamp(LocalDateTime.now());
            }

            // 如果不是系统消息，则获取用户信息
            if (!"SYSTEM".equals(message.getFromUserId())) {
                User fromUser = userService.getUserById(Long.parseLong(message.getFromUserId()));
                if (fromUser != null) {
                    message.setFromUserName(fromUser.getUsername());
                }
            }

            // 存储消息到文件
            messageStorage.saveRoomMessage(message);
            
            // 广播消息给房间内所有用户
            Set<String> users = roomUsersMap.get(message.getRoomId());
            if (users != null && !users.isEmpty()) {
                String messageJson = objectMapper.writeValueAsString(message);
                for (String userId : users) {
                    Channel userChannel = userChannelMap.get(userId);
                    if (userChannel != null && userChannel.isActive()) {
                        userChannel.writeAndFlush(new TextWebSocketFrame(messageJson));
                    }
                }
                log.info("Room message broadcasted to room: {}, online users: {}", 
                        message.getRoomId(), users.size());
            } else {
                log.warn("No users in room: {}", message.getRoomId());
            }
        } catch (Exception e) {
            log.error("Error sending room message", e);
            throw new RuntimeException("Failed to send room message", e);
        }
    }

    /**
     * 生成唯一的消息ID
     */
    private String generateMessageId() {
        return UUID.randomUUID().toString();
    }

    private void handlePrivateChat(ChatMessage message) throws Exception {
        sendPrivateMessage(message);
    }

    private void handleRoomChat(ChatMessage message) throws Exception {
        try {
            // 获取发送者信息
            User fromUser = userService.getUserById(Long.parseLong(message.getFromUserId()));
            if (fromUser == null) {
                log.warn("User {} not found", message.getFromUserId());
                return;
            }
            
            // 设置发送者用户名
            message.setFromUserName(fromUser.getUsername());
            
            // 验证用户是否在房间内
            Set<String> roomUsers = roomUsersMap.get(message.getRoomId());
            if (roomUsers == null || !roomUsers.contains(message.getFromUserId())) {
                log.warn("User {} is not in room {}", message.getFromUserId(), message.getRoomId());
                return;
            }
            
            // 发送房间消息
            sendRoomMessage(message);
            
        } catch (Exception e) {
            log.error("Error handling room chat message", e);
            throw e;
        }
    }

    public void handleJoinRoom(ChatMessage message, Channel channel) {
        String userId = message.getFromUserId();
        String roomId = message.getRoomId();
        
        try {
            // 获取用户信息
            User user = userService.getUserById(Long.parseLong(userId));
            if (user == null) {
                log.warn("User {} not found", userId);
                return;
            }
            
            // 更新消息中的用户名
            message.setFromUserName(user.getUsername());
            
            // 先清理可能存在的旧连接
            Channel oldChannel = userChannelMap.put(userId, channel);
            if (oldChannel != null) {
                channelUserMap.remove(oldChannel);
            }
            channelUserMap.put(channel, userId);
            
            // 添加用户到房间
            roomUsersMap.computeIfAbsent(roomId, k -> ConcurrentHashMap.newKeySet())
                    .add(userId);
            
            // 发送系统消息通知其他用户
            broadcastRoomMessage(roomId, user.getUsername() + " 加入了房间");
            log.info("User {} joined room {}", user.getUsername(), roomId);
        } catch (Exception e) {
            log.error("Error handling join room", e);
        }
    }

    public void handleLeaveRoom(ChatMessage message) {
        String userId = message.getFromUserId();
        String roomId = message.getRoomId();
        
        // 从房间移除用户
        Set<String> roomUsers = roomUsersMap.get(roomId);
        if (roomUsers != null && roomUsers.remove(userId)) {
            // 发送离开消息
            broadcastRoomMessage(roomId, userId + " 离开了房间");
            
            // 如果房间为空，清理房间
            if (roomUsers.isEmpty()) {
                roomUsersMap.remove(roomId);
                log.info("Room {} removed as it's empty", roomId);
            }
            log.info("User {} left room {}", userId, roomId);
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        Channel channel = ctx.channel();
        String userId = channelUserMap.get(channel);
        
        if (userId != null) {
            handleUserDisconnect(channel, userId);
            log.info("User {} disconnected", userId);
        }
        
        log.info("Client disconnected: {}", ctx.channel().remoteAddress());
    }

    private void handleUserDisconnect(Channel channel, String userId) {
        // 清理channel映射
        channelUserMap.remove(channel);
        userChannelMap.remove(userId);
        
        // 清理用户所在的所有房间
        for (Map.Entry<String, Set<String>> entry : roomUsersMap.entrySet()) {
            if (entry.getValue().remove(userId)) {
                String roomId = entry.getKey();
                broadcastRoomMessage(roomId, userId + " 断开连接");
                
                // 如果房间空了，删除房间
                if (entry.getValue().isEmpty()) {
                    roomUsersMap.remove(roomId);
                    log.info("Room {} removed as it's empty", roomId);
                }
            }
        }
    }

    private void broadcastRoomMessage(String roomId, String content) {
        try {
            ChatMessage message = new ChatMessage();
            message.setMessageId(generateMessageId());
            message.setType(ChatMessage.MessageType.ROOM_CHAT);
            message.setFromUserId("SYSTEM");
            message.setFromUserName("系统消息");
            message.setRoomId(roomId);
            message.setContent(content);
            message.setTimestamp(LocalDateTime.now());
            
            sendRoomMessage(message);
        } catch (Exception e) {
            log.error("Failed to broadcast room message", e);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        String userId = channelUserMap.get(ctx.channel());
        log.error("Channel exception for user {}: {}", userId, cause.getMessage());
        
        // 清理用户连接
        if (userId != null) {
            handleUserDisconnect(ctx.channel(), userId);
        }
        
        ctx.close();
    }
}