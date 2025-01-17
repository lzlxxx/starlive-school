package com.starlive.org.service;

import com.starlive.org.model.ChatMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Redis消息存储服务
 */
@Slf4j
@Service
public class RedisChatMessageService {

    @Autowired
    private RedisTemplate<String, ChatMessage> redisTemplate;

    // Redis key前缀
    private static final String PRIVATE_CHAT_KEY = "chat:private:";
    private static final String ROOM_CHAT_KEY = "chat:room:";
    private static final int MESSAGE_EXPIRE_DAYS = 7; // 消息保存7天

    /**
     * 存储私聊消息
     */
    public void savePrivateMessage(ChatMessage message) {
        try {
            String key = getPrivateChatKey(message.getFromUserId(), message.getToUserId());
            redisTemplate.opsForList().rightPush(key, message);
            redisTemplate.expire(key, MESSAGE_EXPIRE_DAYS, TimeUnit.DAYS);
            log.debug("私聊消息已存储: {}", key);
        } catch (Exception e) {
            log.error("存储私聊消息失败", e);
        }
    }

    /**
     * 存储房间消息
     */
    public void saveRoomMessage(ChatMessage message) {
        try {
            String key = getRoomChatKey(message.getRoomId());
            redisTemplate.opsForList().rightPush(key, message);
            redisTemplate.expire(key, MESSAGE_EXPIRE_DAYS, TimeUnit.DAYS);
            log.debug("房间消息已存储: {}", key);
        } catch (Exception e) {
            log.error("存储房间消息失败", e);
        }
    }

    /**
     * 获取私聊历史消息
     */
    public List<ChatMessage> getPrivateMessages(String fromUserId, String toUserId, int limit) {
        try {
            String key = getPrivateChatKey(fromUserId, toUserId);
            Long size = redisTemplate.opsForList().size(key);
            if (size == null || size == 0) {
                return new ArrayList<>();
            }
            // 获取最新的消息
            return redisTemplate.opsForList().range(key, -limit, -1);
        } catch (Exception e) {
            log.error("获取私聊历史消息失败", e);
            return new ArrayList<>();
        }
    }

    /**
     * 获取房间历史消息
     */
    public List<ChatMessage> getRoomMessages(String roomId, int limit) {
        try {
            String key = getRoomChatKey(roomId);
            Long size = redisTemplate.opsForList().size(key);
            if (size == null || size == 0) {
                return new ArrayList<>();
            }
            // 获取最新的消息
            return redisTemplate.opsForList().range(key, -limit, -1);
        } catch (Exception e) {
            log.error("获取房间历史消息失败", e);
            return new ArrayList<>();
        }
    }

    /**
     * 生成私聊消息的key
     */
    private String getPrivateChatKey(String fromUserId, String toUserId) {
        // 确保key的一致性，将两个用户ID按字典序排序
        String[] users = new String[]{fromUserId, toUserId};
        java.util.Arrays.sort(users);
        return PRIVATE_CHAT_KEY + users[0] + ":" + users[1];
    }

    /**
     * 生成房间消息的key
     */
    private String getRoomChatKey(String roomId) {
        return ROOM_CHAT_KEY + roomId;
    }
}
