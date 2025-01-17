package com.starlive.org.controller;

import com.starlive.org.model.ChatMessage;
import com.starlive.org.service.ChatService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 聊天系统REST API控制器
 * 提供HTTP接口用于发送消息和获取历史记录
 */
@Slf4j
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    @Autowired
    private ChatService chatService;

    /**
     * 发送私聊消息
     * @param message 消息对象，包含发送者、接收者和消息内容
     * @return 200 OK 表示发送成功，400 Bad Request 表示发送失败
     */
    @PostMapping("/private")
    public ResponseEntity<Void> sendPrivateMessage(@RequestBody ChatMessage message) {
        try {
            chatService.sendPrivateMessage(message);
            log.info("Private message sent from {} to {}",
                    message.getFromUserId(), message.getToUserId());
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error sending private message", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * 发送房间消息
     * @param message 消息对象，包含发送者、房间ID和消息内容
     * @return 200 OK 表示发送成功，400 Bad Request 表示发送失败
     */
    @PostMapping("/room")
    public ResponseEntity<Void> sendRoomMessage(@RequestBody ChatMessage message) {
        try {
            chatService.sendRoomMessage(message);
            log.info("Room message sent from {} to room {}",
                    message.getFromUserId(), message.getRoomId());
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error sending room message", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * 获取私聊历史消息
     * @param fromUserId 发送者ID
     * @param toUserId 接收者ID
     * @param limit 返回的消息数量上限，默认20条
     * @return 历史消息列表
     */
    @GetMapping("/history/private/{fromUserId}/{toUserId}")
    public ResponseEntity<List<ChatMessage>> getPrivateHistory(
            @PathVariable String fromUserId,
            @PathVariable String toUserId,
            @RequestParam(defaultValue = "20") int limit) {
        try {
            List<ChatMessage> messages =
                    chatService.getPrivateMessageHistory(fromUserId, toUserId, limit);
            log.info("Retrieved {} private messages between {} and {}",
                    messages.size(), fromUserId, toUserId);
            return ResponseEntity.ok(messages);
        } catch (Exception e) {
            log.error("Error getting private history", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * 获取房间历史消息
     * @param roomId 房间ID
     * @param limit 返回的消息数量上限，默认50条
     * @return 历史消息列表
     */
    @GetMapping("/history/room/{roomId}")
    public ResponseEntity<List<ChatMessage>> getRoomHistory(
            @PathVariable String roomId,
            @RequestParam(defaultValue = "50") int limit) {
        try {
            List<ChatMessage> messages =
                    chatService.getRoomMessageHistory(roomId, limit);
            log.info("Retrieved {} room messages for room {}",
                    messages.size(), roomId);
            return ResponseEntity.ok(messages);
        } catch (Exception e) {
            log.error("Error getting room history", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * 用户加入聊天房间
     * @param roomId 房间ID
     * @param userId 用户ID
     * @return 200 OK 表示加入成功，400 Bad Request 表示加入失败
     */
    @PostMapping("/room/{roomId}/join")
    public ResponseEntity<Void> joinRoom(
            @PathVariable String roomId,
            @RequestParam String userId) {
        try {
            chatService.joinRoom(userId, roomId);
            log.info("User {} joined room {}", userId, roomId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error joining room", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * 用户离开聊天房间
     * @param roomId 房间ID
     * @param userId 用户ID
     * @return 200 OK 表示离开成功，400 Bad Request 表示离开失败
     */
    @PostMapping("/room/{roomId}/leave")
    public ResponseEntity<Void> leaveRoom(
            @PathVariable String roomId,
            @RequestParam String userId) {
        try {
            chatService.leaveRoom(userId, roomId);
            log.info("User {} left room {}", userId, roomId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error leaving room", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * 获取房间在线人数
     * @param roomId 房间ID
     * @return 在线人数
     */
    @GetMapping("/room/{roomId}/count")
    public ResponseEntity<Integer> getRoomOnlineCount(@PathVariable String roomId) {
        try {
            int count = chatService.getRoomOnlineCount(roomId);
            log.info("Room {} has {} online users", roomId, count);
            return ResponseEntity.ok(count);
        } catch (Exception e) {
            log.error("Error getting room online count", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * 检查用户是否在线
     * @param userId 用户ID
     * @return true表示在线，false表示离线
     */
    @GetMapping("/user/{userId}/online")
    public ResponseEntity<Boolean> isUserOnline(@PathVariable String userId) {
        try {
            boolean isOnline = chatService.isUserOnline(userId);
            log.info("User {} is {}", userId, isOnline ? "online" : "offline");
            return ResponseEntity.ok(isOnline);
        } catch (Exception e) {
            log.error("Error checking user online status", e);
            return ResponseEntity.badRequest().build();
        }
    }
}