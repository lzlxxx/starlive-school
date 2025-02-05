package com.starlive.org.controller;

import com.starlive.org.model.ChatMessage;
import com.starlive.org.model.Result;

import com.starlive.org.service.impl.MessageFileStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Slf4j
@RestController
@RequestMapping("/api/messages/history")
public class MessageHistoryController {

    @Autowired
    private MessageFileStorage messageFileStorage;

    /**
     * 获取指定时间范围内的聊天记录
     */
    @GetMapping("/range/{userId}")
    public ResponseEntity<Result<ChatMessage>> getMessagesByTimeRange(
            @PathVariable String userId,
            @RequestParam String startDate,
            @RequestParam String endDate,
            @RequestParam(defaultValue = "0") int page) {
        try {
            // 去除首尾空格后解析日期
            LocalDate start = LocalDate.parse(startDate.trim());
            LocalDate end = LocalDate.parse(endDate.trim());
            
            // 转换为 LocalDateTime，设置时间为当天开始和结束
            LocalDateTime startTime = start.atStartOfDay();
            LocalDateTime endTime = end.atTime(23, 59, 59);
            
            Result<ChatMessage> messages = messageFileStorage.findMessagesByTimeRange(
                userId, startTime, endTime, page);
            return ResponseEntity.ok(messages);
        } catch (Exception e) {
            log.error("Error getting messages by time range", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取最近N天的聊天记录
     */
    @GetMapping("/recent/{userId}/{days}")
    public ResponseEntity<Result<ChatMessage>> getRecentMessages(
            @PathVariable String userId,
            @PathVariable int days,
            @RequestParam(defaultValue = "0") int page) {
        try {
            LocalDateTime endTime = LocalDateTime.now();
            LocalDateTime startTime = endTime.minusDays(days);

            Result<ChatMessage> messages = messageFileStorage.findMessagesByTimeRange(
                userId, startTime, endTime, page);

            return ResponseEntity.ok(messages);
        } catch (Exception e) {
            log.error("Error getting recent messages", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取与指定用户的私聊记录
     */
    @GetMapping("/private/{userId}/{targetUserId}")
    public ResponseEntity<Result<ChatMessage>> getPrivateMessages(
            @PathVariable String userId,
            @PathVariable String targetUserId,
            @RequestParam String startDate,
            @RequestParam String endDate,
            @RequestParam(defaultValue = "0") int page) {
        try {
            // 去除首尾空格后解析日期
            LocalDate start = LocalDate.parse(startDate.trim());
            LocalDate end = LocalDate.parse(endDate.trim());
            
            LocalDateTime startTime = start.atStartOfDay();
            LocalDateTime endTime = end.atTime(23, 59, 59);
            
           Result<ChatMessage> messages = messageFileStorage.findPrivateMessagesByTimeRange(
                userId, targetUserId, startTime, endTime, page);
            return ResponseEntity.ok(messages);
        } catch (Exception e) {
            log.error("Error getting private messages", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 获取指定房间的聊天记录
     */
    @GetMapping("/room/{roomId}")
    public ResponseEntity<Result<ChatMessage>> getRoomMessages(
            @PathVariable String roomId,
            @RequestParam String startDate,
            @RequestParam String endDate,
            @RequestParam(defaultValue = "0") int page) {
        try {
            // 去除首尾空格后解析日期
            LocalDate start = LocalDate.parse(startDate.trim());
            LocalDate end = LocalDate.parse(endDate.trim());
            
            LocalDateTime startTime = start.atStartOfDay();
            LocalDateTime endTime = end.atTime(23, 59, 59);
            
            Result<ChatMessage> messages = messageFileStorage.findRoomMessagesByTimeRange(
                roomId, startTime, endTime, page);
            return ResponseEntity.ok(messages);
        } catch (Exception e) {
            log.error("Error getting room messages", e);
            return ResponseEntity.internalServerError().build();
        }
    }


} 