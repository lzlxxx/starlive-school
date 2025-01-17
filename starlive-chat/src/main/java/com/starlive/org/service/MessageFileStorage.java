package com.starlive.org.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.starlive.org.model.ChatMessage;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;


import java.io.*;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.locks.ReentrantReadWriteLock;

@Slf4j
@Service
public class MessageFileStorage {

    @Value("${chat.storage.path}")
    private String baseStoragePath;

    private static final String PRIVATE_CHAT_DIR = "private";
    private static final String ROOM_CHAT_DIR = "room";
    private static final String FILE_SUFFIX = ".txt";

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostConstruct
    public void init() throws IOException {
        // 创建存储目录
        createDirectories(
                Paths.get(baseStoragePath, PRIVATE_CHAT_DIR),
                Paths.get(baseStoragePath, ROOM_CHAT_DIR)
        );
        log.info("Message storage directories initialized at: {}", baseStoragePath);
    }

    private void createDirectories(Path... paths) throws IOException {
        for (Path path : paths) {
            if (!Files.exists(path)) {
                Files.createDirectories(path);
                log.info("Created directory: {}", path);
            }
        }
    }

    public void savePrivateMessage(ChatMessage message) {
        String fileName = getPrivateChatFileName(message.getFromUserId(), message.getToUserId());
        saveMessageToFile(fileName, message);
    }

    public void saveRoomMessage(ChatMessage message) {
        String fileName = getRoomChatFileName(message.getRoomId());
        saveMessageToFile(fileName, message);
    }

    private void saveMessageToFile(String fileName, ChatMessage message) {
        lock.writeLock().lock();
        try {
            Path filePath = Paths.get(fileName);
            if (!Files.exists(filePath)) {
                Files.createFile(filePath);
                log.info("Created new message file: {}", fileName);
            }

            String messageJson = objectMapper.writeValueAsString(message);

            // 使用 Files.write 进行追加写入
            Files.write(filePath,
                    (messageJson + System.lineSeparator()).getBytes(),
                    StandardOpenOption.APPEND);

            log.debug("Message saved to file: {}", fileName);
        } catch (IOException e) {
            log.error("Error saving message to file: {}", fileName, e);
            throw new RuntimeException("Failed to save message", e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public List<ChatMessage> readPrivateMessages(String fromUserId, String toUserId, int limit) {
        String fileName = getPrivateChatFileName(fromUserId, toUserId);
        return readMessagesFromFile(fileName, limit);
    }

    public List<ChatMessage> readRoomMessages(String roomId, int limit) {
        String fileName = getRoomChatFileName(roomId);
        return readMessagesFromFile(fileName, limit);
    }

    private List<ChatMessage> readMessagesFromFile(String fileName, int limit) {
        lock.readLock().lock();
        try {
            List<ChatMessage> messages = new ArrayList<>();
            Path filePath = Paths.get(fileName);

            if (!Files.exists(filePath)) {
                log.debug("Message file not found: {}", fileName);
                return messages;
            }

            // 使用LinkedList存储最近的消息
            LinkedList<String> recentLines = new LinkedList<>();

            // 使用Files.readAllLines读取文件
            List<String> allLines = Files.readAllLines(filePath);

            // 只保留最新的limit条消息
            int startIndex = Math.max(0, allLines.size() - limit);
            for (int i = startIndex; i < allLines.size(); i++) {
                recentLines.add(allLines.get(i));
            }

            // 解析消息
            for (String line : recentLines) {
                try {
                    messages.add(objectMapper.readValue(line, ChatMessage.class));
                } catch (IOException e) {
                    log.error("Error parsing message: {}", line, e);
                }
            }

            log.debug("Read {} messages from file: {}", messages.size(), fileName);
            return messages;

        } catch (IOException e) {
            log.error("Error reading messages from file: {}", fileName, e);
            throw new RuntimeException("Failed to read messages", e);
        } finally {
            lock.readLock().unlock();
        }
    }

    private String getPrivateChatFileName(String fromUserId, String toUserId) {
        String[] userIds = {fromUserId, toUserId};
        Arrays.sort(userIds);
        return Paths.get(baseStoragePath, PRIVATE_CHAT_DIR,
                userIds[0] + "_" + userIds[1] + FILE_SUFFIX).toString();
    }

    private String getRoomChatFileName(String roomId) {
        return Paths.get(baseStoragePath, ROOM_CHAT_DIR,
                roomId + FILE_SUFFIX).toString();
    }

    // 清理过期消息（可选）
    public void cleanupOldMessages(int daysToKeep) {
        try {
            long cutoffTime = System.currentTimeMillis() - (daysToKeep * 24 * 60 * 60 * 1000L);

            // 清理私聊消息
            cleanupDirectory(Paths.get(baseStoragePath, PRIVATE_CHAT_DIR), cutoffTime);
            // 清理房间消息
            cleanupDirectory(Paths.get(baseStoragePath, ROOM_CHAT_DIR), cutoffTime);

            log.info("Cleaned up messages older than {} days", daysToKeep);
        } catch (IOException e) {
            log.error("Error cleaning up old messages", e);
        }
    }

    private void cleanupDirectory(Path directory, long cutoffTime) throws IOException {
        if (!Files.exists(directory)) {
            return;
        }

        Files.list(directory)
                .filter(path -> {
                    try {
                        return Files.getLastModifiedTime(path).toMillis() < cutoffTime;
                    } catch (IOException e) {
                        log.error("Error getting file modification time: {}", path, e);
                        return false;
                    }
                })
                .forEach(path -> {
                    try {
                        Files.delete(path);
                        log.info("Deleted old message file: {}", path);
                    } catch (IOException e) {
                        log.error("Error deleting file: {}", path, e);
                    }
                });
    }
}