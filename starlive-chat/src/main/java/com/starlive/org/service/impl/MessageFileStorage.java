package com.starlive.org.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.starlive.org.model.ChatMessage;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantReadWriteLock;

@Slf4j
@Service
public class MessageFileStorage {

    @Value("${chat.storage.path}")
    private String baseStoragePath;

    private static final String PRIVATE_CHAT_DIR = "private";
    private static final String ROOM_CHAT_DIR = "room";
    private static final String FILE_SUFFIX = ".txt";
    private static final String ACTIVITY_CHAT_DIR = "activity";

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final ObjectMapper objectMapper;

    public MessageFileStorage() {
        this.objectMapper = new ObjectMapper();

    }

    @PostConstruct
    public void init() throws IOException {
        // 创建存储目录
        createDirectories(
            Paths.get(baseStoragePath, PRIVATE_CHAT_DIR),
            Paths.get(baseStoragePath, ROOM_CHAT_DIR),
            Paths.get(baseStoragePath, ACTIVITY_CHAT_DIR)
        );
        // 配置 ObjectMapper jdk8不支持Jackson的LocalDateTime
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    private void createDirectories(Path... paths) throws IOException {
        for (Path path : paths) {
            if (!Files.exists(path)) {
                Files.createDirectories(path);
                log.info("Created directory: {}", path);
            }
        }
    }

    // 存储私聊消息
    public void savePrivateMessage(ChatMessage message) {
        String fileName = getPrivateMessageFileName(message.getFromUserId(), message.getToUserId());
        saveMessage(fileName, message);
    }

    // 存储房间消息
    public void saveRoomMessage(ChatMessage message) {
        String fileName = getRoomMessageFileName(message.getRoomId());
        saveMessage(fileName, message);
    }

    // 获取私聊历史消息
    public List<ChatMessage> getPrivateMessages(String fromUserId, String toUserId, int limit) {
        String fileName = getPrivateMessageFileName(fromUserId, toUserId);
        return getMessages(fileName, limit);
    }

    // 获取房间历史消息
    public List<ChatMessage> getRoomMessages(String roomId, int limit) {
        String fileName = getRoomMessageFileName(roomId);
        return getMessages(fileName, limit);
    }

    public void saveActivityMessage(ChatMessage message) {
        if (message.getActivityId() == null) {
            log.warn("Invalid activity message: missing activity ID");
            return;
        }
        String fileName = getActivityMessageFileName(message.getActivityId());
        saveMessage(fileName, message);
        log.debug("Activity message saved: activityId={}", message.getActivityId());
    }

    private String getActivityMessageFileName(String activityId) {
        return ACTIVITY_CHAT_DIR + "/" + activityId + FILE_SUFFIX;
    }

    public List<ChatMessage> getActivityMessages(String activityId, int limit) {
        String fileName = getActivityMessageFileName(activityId);
        return getMessages(fileName, limit);
    }

    private void saveMessage(String fileName, ChatMessage message) {
        lock.writeLock().lock();
        try {
            Path filePath = Paths.get(baseStoragePath, fileName);
            String messageJson = objectMapper.writeValueAsString(message) + "\n";
            Files.write(filePath, messageJson.getBytes(), 
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            log.debug("Message saved to file: {}", fileName);
        } catch (IOException e) {
            log.error("Error saving message to file: {}", fileName, e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    private List<ChatMessage> getMessages(String fileName, int limit) {
        lock.readLock().lock();
        List<ChatMessage> messages = new ArrayList<>();
        try {
            Path filePath = Paths.get(baseStoragePath, fileName);
            if (!Files.exists(filePath)) {
                return messages;
            }

            List<String> lines = Files.readAllLines(filePath);
            int start = Math.max(0, lines.size() - limit);

            for (int i = start; i < lines.size(); i++) {
                String line = lines.get(i);
                if (!line.trim().isEmpty()) {
                    ChatMessage message = objectMapper.readValue(line, ChatMessage.class);
                    // 只添加活动相关的消息
                    if (isActivityMessage(message)) {
                        messages.add(message);
                    }
                }
            }
        } catch (IOException e) {
            log.error("Error reading messages from file: {}", fileName, e);
        } finally {
            lock.readLock().unlock();
        }
        return messages;
    }

    // 判断是否为活动消息
    private boolean isActivityMessage(ChatMessage message) {
        if (message == null) {
            return false;
        }
        return Objects.requireNonNull(message.getType()) == ChatMessage.MessageType.ACTIVITY_CHAT;

    }

    private String getPrivateMessageFileName(String fromUserId, String toUserId) {
        // 确保文件名的一致性,将两个ID按字典序排序
        String[] ids = {fromUserId, toUserId};
        Arrays.sort(ids);
        return PRIVATE_CHAT_DIR + "/" + ids[0] + "_" + ids[1] + FILE_SUFFIX;
    }

    private String getRoomMessageFileName(String roomId) {
        return ROOM_CHAT_DIR + "/" + roomId + FILE_SUFFIX;
    }
}