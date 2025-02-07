package com.starlive.org.service.impl;

import com.starlive.org.model.ChatMessage;
import com.starlive.org.service.MessageSyncService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class MessageSyncServiceImpl implements MessageSyncService {

    @Autowired
    private MessageFileStorage messageStorage;

    @Override
    public List<ChatMessage> syncPrivateMessages(String userId, String lastSyncTime, int limit) {
        LocalDateTime syncTime = LocalDateTime.parse(lastSyncTime);

        // 获取用户的所有私聊消息
        List<ChatMessage> messages = messageStorage.getPrivateMessages(userId, null, limit);
        //。。
        // 过滤出同步时间点之后的消息
        return messages.stream()
                .filter(msg -> LocalDateTime.parse(msg.getTimestamp()).isAfter(syncTime))
                .sorted(Comparator.comparing(ChatMessage::getTimestamp))
                .limit(limit)
                .collect(Collectors.toList());
    }

    @Override
    public List<ChatMessage> syncActivityMessages(String userId, String activityId, String lastSyncTime, int limit) {
        LocalDateTime syncTime = LocalDateTime.parse(lastSyncTime);

        // 获取活动的所有消息
        List<ChatMessage> messages = messageStorage.getActivityMessages(activityId, limit);

        // 过滤出同步时间点之后的消息
        return messages.stream()
                .filter(msg -> LocalDateTime.parse(msg.getTimestamp()).isAfter(syncTime))
                .sorted((m1, m2) -> m1.getTimestamp().compareTo(m2.getTimestamp()))
                .limit(limit)
                .collect(Collectors.toList());
    }
}