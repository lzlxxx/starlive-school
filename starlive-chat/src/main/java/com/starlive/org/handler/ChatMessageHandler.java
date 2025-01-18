package com.starlive.org.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.starlive.org.model.ChatMessage;
import com.starlive.org.service.PrivateChatService;
import com.starlive.org.service.RoomChatService;
import com.starlive.org.service.MessageSender;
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
    private MessageSender messageSender;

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
                case CONNECT -> handleConnect(message, ctx.channel());
                case PRIVATE_CHAT -> {
                    log.debug("Processing private chat message: {}", message);
                    handlePrivateChat(message);
                }
                case ROOM_CHAT -> {
                    log.debug("Processing room chat message: {}", message);
                    handleRoomChat(message);
                }
                case JOIN_ROOM -> handleJoinRoom(message, ctx.channel());
                case LEAVE_ROOM -> handleLeaveRoom(message);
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
        // 当连接断开时，清理相关资源
        try {
            Attribute<String> attr = ctx.channel().attr(USER_ID_KEY);
            String userId = attr.get();
            if (userId != null) {
                messageSender.unbindUserChannel(userId);
                ((PrivateChatServiceImpl)privateChatService).setUserOnline(userId, false);
                log.info("User {} disconnected", userId);
            }
        } catch (Exception e) {
            log.error("Error cleaning up channel resources", e);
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
}