package com.starlive.org.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.starlive.org.constant.ChatConstant;
import com.starlive.org.model.ChatMessage;
import com.starlive.org.service.PrivateChatService;
import com.starlive.org.service.RoomChatService;
import com.starlive.org.service.ActivityChatService;
import com.starlive.org.service.MessageSender;
import com.starlive.org.service.MessageSyncService;
import com.starlive.org.service.impl.MessageFileStorage;
import com.starlive.org.service.impl.PrivateChatServiceImpl;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler.Sharable;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.timeout.IdleState;
import io.netty.handler.timeout.IdleStateEvent;
import io.netty.util.Attribute;
import io.netty.util.AttributeKey;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.time.LocalDateTime;
import java.util.List;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

@Slf4j
@Component
@Sharable
public class ChatMessageHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    private static final AttributeKey<String> USER_ID_KEY = AttributeKey.valueOf("userId");

    @Autowired
    private ObjectMapper objectMapper;
    
    @Autowired
    private PrivateChatService privateChatService;
    
    @Autowired
    private RoomChatService roomChatService;
    
    @Autowired
    private ActivityChatService activityChatService;
    
    @Autowired
    private MessageSender messageSender;
   @Autowired
    private MessageFileStorage messageFileStorage;

    @Autowired
    private MessageSyncService messageSyncService;

    @Override
    public void channelActive(ChannelHandlerContext ctx) {
        log.debug("Channel active: {}", ctx.channel().id());
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame frame) {
        try {
            ChatMessage message = objectMapper.readValue(frame.text(), ChatMessage.class);
            log.debug("Received message: {}", message);

            if (message.getFromUserId() != null) {
                ctx.channel().attr(USER_ID_KEY).set(message.getFromUserId());
                messageSender.bindUserChannel(message.getFromUserId(), ctx.channel());
            }

            switch (message.getType()) {
                case CONNECT -> {
                    handleConnect(message, ctx.channel());
                    // 连接时进行消息同步
                    handleMessageSync(message, ctx.channel());
                }
                case PRIVATE_CHAT -> {
                    handlePrivateChat(message);
                    // 同步给发送者的其他设备
                    syncToOtherDevices(message.getFromUserId(), message);
                }
                case ROOM_CHAT -> handleRoomChat(message);
                case ACTIVITY_CHAT -> {
                    handleActivityChat(message);
                    // 同步给活动中的所有用户
                    syncActivityMessage(message);
                }
                case SEARCH_MESSAGE -> handleMessageSearch(message, ctx);
                case GET_HISTORY -> handleGetHistory(message, ctx);

                case JOIN_ROOM -> handleJoinRoom(message, ctx.channel());
                case JOIN_ACTIVITY -> handleJoinActivity(message, ctx.channel());
                case LEAVE_ROOM -> handleLeaveRoom(message);
                case LEAVE_ACTIVITY -> handleLeaveActivity(message);
                case HEARTBEAT -> handleHeartbeat(ctx);
                default -> log.warn("Unknown message type: {}", message.getType());
            }
        } catch (Exception e) {
            log.error("Error processing message", e);
            sendErrorMessage(ctx, "处理消息出错: " + e.getMessage());
        }
    }

    private void handleHeartbeat(ChannelHandlerContext ctx) {
        // 心跳消息只需要更新最后活动时间，不需要响应
        // 如果需要响应，可以发送一个简单的确认消息
        try {
            ChatMessage heartbeatResponse = new ChatMessage();
            heartbeatResponse.setType(ChatMessage.MessageType.HEARTBEAT);
            heartbeatResponse.setTimestamp(String.valueOf(LocalDateTime.now()));
            String responseJson = objectMapper.writeValueAsString(heartbeatResponse);
            ctx.channel().writeAndFlush(new TextWebSocketFrame(responseJson));
        } catch (Exception e) {
            log.error("Error sending heartbeat response", e);
        }
    }

    private void handleConnect(ChatMessage message, Channel channel) {
        log.debug("User {} connecting", message.getFromUserId());
        messageSender.bindUserChannel(message.getFromUserId(), channel);
    }

    public void handlePrivateChat(ChatMessage message) {
        if (message.getToUserId() == null || message.getToUserId().isEmpty()) {
            log.warn("Private chat message missing target user ID");
            return;
        }

        log.debug("Sending private message from {} to {}",
                message.getFromUserId(), message.getToUserId());

        privateChatService.sendMessage(message);
    }

    public void handleRoomChat(ChatMessage message) {
        log.debug("Handling room chat message. RoomId: {}, FromUser: {}", 
                message.getRoomId(), message.getFromUserId());
        roomChatService.sendMessage(message);
    }

    public void handleJoinRoom(ChatMessage message, Channel channel) {
        log.debug("User {} joining room {}", message.getFromUserId(), message.getRoomId());
        roomChatService.joinRoom(message.getFromUserId(), message.getRoomId());
        // 发送系统消息通知房间
        ChatMessage notification = new ChatMessage();
        notification.setType(ChatMessage.MessageType.SYSTEM);
        notification.setContent("上线");
        notification.setFromUserId(message.getFromUserId());
        notification.setRoomId(message.getRoomId());
        notification.setTimestamp(String.valueOf(LocalDateTime.now()));
        roomChatService.sendMessage(notification);
    }

    public void handleLeaveRoom(ChatMessage message) {
        roomChatService.leaveRoom(message.getFromUserId(), message.getRoomId());
        // 发送系统消息通知房间
        ChatMessage notification = new ChatMessage();
        notification.setType(ChatMessage.MessageType.SYSTEM);
        notification.setContent("下线");
        notification.setFromUserId(message.getFromUserId());
        notification.setRoomId(message.getRoomId());
        notification.setTimestamp(String.valueOf(LocalDateTime.now()));
        roomChatService.sendMessage(notification);
    }

    private void handleActivityChat(ChatMessage message) {
        if (message.getActivityId() == null || message.getFromUserId() == null) {
            log.warn("Invalid activity chat message: missing required fields");
            return;
        }
        
        try {
            activityChatService.sendActivityMessage(message);
            log.debug("Activity chat message processed: activityId={}, fromUser={}", 
                    message.getActivityId(), message.getFromUserId());
        } catch (Exception e) {
            log.error("Error handling activity chat message", e);
        }
    }

    private void handleJoinActivity(ChatMessage message, Channel channel) {
        String userId = message.getFromUserId();
        String activityId = message.getActivityId();
        
        if (userId == null || activityId == null) {
            log.warn("Invalid join activity message: missing required fields");
            return;
        }

        try {
            activityChatService.joinActivity(userId, activityId);
            
            // 发送历史消息
            List<ChatMessage> history = activityChatService.getActivityMessageHistory(activityId, 50);
            for (ChatMessage historyMessage : history) {
                messageSender.sendToUser(userId, historyMessage);
            }
            
            // 发送在线用户数量
            sendActivityUserCount(activityId);
            
            log.debug("User {} joined activity {}", userId, activityId);
        } catch (Exception e) {
            log.error("Error handling join activity", e);
            sendErrorMessage((ChannelHandlerContext) channel, "加入活动失败: " + e.getMessage());
        }
    }

    private void handleLeaveActivity(ChatMessage message) {
        String userId = message.getFromUserId();
        String activityId = message.getActivityId();
        
        if (userId == null || activityId == null) {
            log.warn("Invalid leave activity message: missing required fields");
            return;
        }

        try {
            activityChatService.leaveActivity(userId, activityId);
            
            // 发送更新后的在线用户数量
            sendActivityUserCount(activityId);
            
            log.debug("User {} left activity {}", userId, activityId);
        } catch (Exception e) {
            log.error("Error handling leave activity", e);
        }
    }

    private void sendActivityUserCount(String activityId) {
        try {
            int userCount = activityChatService.getActivityOnlineCount(activityId);
            
            ChatMessage countMessage = new ChatMessage();
            countMessage.setType(ChatMessage.MessageType.SYSTEM);
            countMessage.setActivityId(activityId);
            countMessage.setContent("当前在线人数: " + userCount);
            countMessage.setTimestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            
            // 发送给活动中的所有用户
            List<String> onlineUsers = activityChatService.getActivityOnlineUsers(activityId);
            for (String userId : onlineUsers) {
                messageSender.sendToUser(userId, countMessage);
            }
        } catch (Exception e) {
            log.error("Error sending activity user count", e);
        }
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent event) {
            if (event.state() == IdleState.READER_IDLE) {
                log.warn("Reader idle timeout, closing channel: {}", ctx.channel().id());
                ctx.close();
            }
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) {
        String userId = ctx.channel().attr(USER_ID_KEY).get();
        if (userId != null) {
            messageSender.unbindUserChannel(userId);
            // 处理用户断开连接时的清理工作
            handleUserDisconnect(userId);
        }
    }

    private void handleUserDisconnect(String userId) {
        try {
            // 查找用户所在的所有活动并处理离开
            for (String activityId : activityChatService.getActivityOnlineUsers(userId)) {
                activityChatService.leaveActivity(userId, activityId);
                sendActivityUserCount(activityId);
            }
        } catch (Exception e) {
            log.error("Error handling user disconnect for activities", e);
        }
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("Channel exception caught", cause);
        ctx.close();
    }

    private void sendErrorMessage(ChannelHandlerContext ctx, String errorMessage) {
        try {
            ChatMessage errorMsg = new ChatMessage();
            errorMsg.setType(ChatMessage.MessageType.SYSTEM);
            errorMsg.setContent(errorMessage);
            errorMsg.setTimestamp(String.valueOf(LocalDateTime.now()));
            ctx.channel().writeAndFlush(new TextWebSocketFrame(objectMapper.writeValueAsString(errorMsg)));
        } catch (Exception e) {
            log.error("Error sending error message", e);
        }
    }

    private void syncToOtherDevices(String userId, ChatMessage message) {
        try {
            // 获取用户的所有在线设备
            List<Channel> userChannels = messageSender.getUserChannels(userId);
            
            // 发送给除了当前设备外的其他设备
            for (Channel channel : userChannels) {
                if (channel != null && channel.isActive()) {
                    String responseJson = objectMapper.writeValueAsString(message);
                    channel.writeAndFlush(new TextWebSocketFrame(responseJson));
                }
            }
        } catch (Exception e) {
            log.error("Error syncing message to other devices", e);
        }
    }

    private void syncActivityMessage(ChatMessage message) {
        try {
            // 获取活动中的所有用户
            List<String> activityUsers = activityChatService.getActivityOnlineUsers(message.getActivityId());
            
            // 发送给活动中的所有用户
            for (String userId : activityUsers) {
                messageSender.sendToUser(userId, message);
            }
        } catch (Exception e) {
            log.error("Error syncing activity message", e);
        }
    }

    private void handleMessageSync(ChatMessage message, Channel channel) {
        try {
            String userId = message.getFromUserId();
            String lastSyncTime = message.getTimestamp(); // 使用消息中的时间戳作为同步时间点
            int limit = ChatConstant.DEFAULT_HISTORY_SIZE;

            // 同步私聊消息
            List<ChatMessage> privateMessages = messageSyncService.syncPrivateMessages(
                userId, lastSyncTime, limit
            );
            
            // 如果是活动消息，同步活动消息
            if (message.getActivityId() != null) {
                List<ChatMessage> activityMessages = messageSyncService.syncActivityMessages(
                    userId, message.getActivityId(), lastSyncTime, limit
                );
                
                // 合并私聊和活动消息
                List<ChatMessage> allMessages = new ArrayList<>();
                allMessages.addAll(privateMessages);
                allMessages.addAll(activityMessages);
                
                // 按时间排序
                allMessages.sort((m1, m2) -> m1.getTimestamp().compareTo(m2.getTimestamp()));
                
                // 发送同步消息
                for (ChatMessage syncMessage : allMessages) {
                    String messageJson = objectMapper.writeValueAsString(syncMessage);
                    channel.writeAndFlush(new TextWebSocketFrame(messageJson));
                }
            } else {
                // 只发送私聊消息
                for (ChatMessage syncMessage : privateMessages) {
                    String messageJson = objectMapper.writeValueAsString(syncMessage);
                    channel.writeAndFlush(new TextWebSocketFrame(messageJson));
                }
            }
            
            log.debug("Message sync completed for user: {}", userId);
        } catch (Exception e) {
            log.error("Error syncing messages", e);
        }
    }
private void handleMessageSearch(ChatMessage message, ChannelHandlerContext ctx) {
    try {
        List<ChatMessage> results = messageFileStorage.searchMessages(
                message.getFromUserId(),
                message.getContent()
        );

        // 发送搜索结果
        ChatMessage response = new ChatMessage();
        response.setType(ChatMessage.MessageType.SEARCH_RESULT);
        response.setContent(objectMapper.writeValueAsString(results));

        ctx.channel().writeAndFlush(new TextWebSocketFrame(
                objectMapper.writeValueAsString(response)
        ));

    } catch (Exception e) {
        log.error("Error handling message search", e);
    }
}

private void handleGetHistory(ChatMessage message, ChannelHandlerContext ctx) {
    try {
        List<ChatMessage> history;
        if (message.getToUserId() != null) {
            // 私聊历史
            history = messageFileStorage.getPrivateMessages(
                    message.getFromUserId(),
                    message.getToUserId(),
                    20  // 默认获取20条
            );
        } else {
            // 群聊历史
            history = messageFileStorage.getActivityMessages(
                    message.getRoomId(),
                    20
            );
        }

        ChatMessage response = new ChatMessage();
        response.setType(ChatMessage.MessageType.HISTORY_RESULT);
        response.setContent(objectMapper.writeValueAsString(history));

        ctx.channel().writeAndFlush(new TextWebSocketFrame(
                objectMapper.writeValueAsString(response)
        ));

    } catch (Exception e) {
        log.error("Error handling get history", e);
    }
}
}