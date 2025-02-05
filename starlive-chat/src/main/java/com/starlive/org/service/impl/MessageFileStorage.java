package com.starlive.org.service.impl;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.starlive.org.config.MessageStorageConfig;
import com.starlive.org.model.ChatMessage;
import com.starlive.org.model.MessageTimeIndex;
import com.starlive.org.model.Result;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Stream;

@Slf4j
@Service
public class MessageFileStorage {

    @Value("${chat.storage.path}")
    private String baseStoragePath;

    @Autowired
    private MessageStorageConfig config;

    private static final String PRIVATE_CHAT_DIR = "private";
    private static final String ROOM_CHAT_DIR = "room";
    private static final String FILE_SUFFIX = ".txt";
    private static final String ACTIVITY_CHAT_DIR = "activity";

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final ObjectMapper objectMapper;

    private static final String MESSAGE_FILE_PREFIX = "messages_";
    private static final String CURRENT_FILE_INDEX = "current_index";


    // 文件索引管理
    private final ConcurrentMap<String, MessageFileIndex> fileIndices = new ConcurrentHashMap<>();

    @Data
    private static class MessageFileIndex {
        private int currentIndex = 0;
        private long currentSize = 0;
        private int messageCount = 0;
    }

    // 消息缓存配置
    private static final int CACHE_MAX_SIZE = 1000;  // 最大缓存消息数
    private static final int CACHE_EXPIRE_MINUTES = 5;  // 缓存过期时间

    // 消息缓存，key为文件名，value为消息列表
    private final Cache<String, List<ChatMessage>> messageCache = Caffeine.newBuilder()
            .maximumSize(CACHE_MAX_SIZE)
            .expireAfterWrite(CACHE_EXPIRE_MINUTES, TimeUnit.MINUTES)
            .recordStats()  // 记录缓存统计信息
            .build(this::loadMessagesFromFile);

    // 批量消息处理
    private static final int BATCH_SIZE = 100;
    private final Map<String, List<ChatMessage>> messageBuffer = new ConcurrentHashMap<>();

    // 时间索引缓存
    private final Map<String, MessageTimeIndex> timeIndices = new ConcurrentHashMap<>();

    // 分页大小
    private static final int PAGE_SIZE = 20;

    // 存储时使用的时间格式（精确到秒）
    private static final String STORAGE_TIME_PATTERN = "yyyy-MM-dd HH:mm:ss";
    private static final DateTimeFormatter STORAGE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern(STORAGE_TIME_PATTERN);

    // 查询时使用的时间格式（精确到日）
    private static final String QUERY_TIME_PATTERN = "yyyy-MM-dd";
    private static final DateTimeFormatter QUERY_TIME_FORMATTER =
            DateTimeFormatter.ofPattern(QUERY_TIME_PATTERN);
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
        // 设置字符编码
        objectMapper.configure(JsonParser.Feature.AUTO_CLOSE_SOURCE, true);
        // 允许特殊字符
        objectMapper.configure(JsonGenerator.Feature.ESCAPE_NON_ASCII, true);
        // 允许单引号
        objectMapper.configure(JsonParser.Feature.ALLOW_SINGLE_QUOTES, true);
        // 允许不带引号的字段名
        objectMapper.configure(JsonParser.Feature.ALLOW_UNQUOTED_FIELD_NAMES, true);
        // 允许注释
        objectMapper.configure(JsonParser.Feature.ALLOW_COMMENTS, true);
        // 允许尾部逗号
        objectMapper.configure(JsonParser.Feature.ALLOW_TRAILING_COMMA, true);
        // 允许反斜杠转义
        objectMapper.configure(JsonParser.Feature.ALLOW_BACKSLASH_ESCAPING_ANY_CHARACTER, true);
        // 允许数字开头的字段名
        objectMapper.configure(JsonParser.Feature.ALLOW_NUMERIC_LEADING_ZEROS, true);
        // 强制所有字段名使用双引号
        objectMapper.configure(JsonGenerator.Feature.QUOTE_FIELD_NAMES, true);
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
            // 确定消息类型并获取基础目录
            String baseDir = message.getRoomId() != null ? ROOM_CHAT_DIR : PRIVATE_CHAT_DIR;

            // 创建聊天目录
            Path chatDir = Paths.get(baseStoragePath, baseDir, fileName);
            if (!Files.exists(chatDir)) {
                Files.createDirectories(chatDir);
                log.info("Created chat directory: {}", chatDir);
            }

            // 获取当前消息文件
            MessageFileIndex index = fileIndices.computeIfAbsent(fileName, k -> new MessageFileIndex());
            Path messageFile = chatDir.resolve(String.format("messages_%d%s", index.getCurrentIndex(), FILE_SUFFIX));

            // 格式化时间戳（精确到秒）
            if (message.getTimestamp() != null) {
                LocalDateTime dateTime = LocalDateTime.parse(message.getTimestamp());
                String formattedTime = dateTime.format(STORAGE_TIME_FORMATTER);
                message.setTimestamp(formattedTime);
            } else {
                String currentTime = LocalDateTime.now().format(STORAGE_TIME_FORMATTER);
                message.setTimestamp(currentTime);
            }

            // 写入消息
            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(
                            new FileOutputStream(messageFile.toFile(), true),
                            StandardCharsets.UTF_8))) {
                // 确保生成的 JSON 格式正确
                String messageJson = objectMapper.writeValueAsString(message);
                log.debug("Writing message: {}", messageJson);

                // 确保 JSON 格式正确
                if (!messageJson.startsWith("{\"")) {
                    messageJson = "{\"" + messageJson.substring(1);
                }

                writer.write(messageJson);
                writer.newLine();
                writer.flush();

                // 更新时间索引
                updateTimeIndex(fileName, message, Files.size(messageFile) -
                        (messageJson.getBytes(StandardCharsets.UTF_8).length +
                                System.lineSeparator().getBytes(StandardCharsets.UTF_8).length));

                log.info("Saved message to file: {}", messageFile);
            }

            // 更新缓存
            messageCache.invalidate(fileName);

        } catch (IOException e) {
            log.error("Error saving message to file: {}", fileName, e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    private List<ChatMessage> getMessages(String fileName, int limit) {
        List<ChatMessage> messages = messageCache.get(fileName, this::loadMessagesFromFile);
        int start = Math.max(0, messages.size() - limit);
        return messages.subList(start, messages.size());
    }

    private List<ChatMessage> loadMessagesFromFile(String fileName) {
        List<ChatMessage> messages = new ArrayList<>();
        Path filePath = Paths.get(baseStoragePath, fileName);

        if (Files.exists(filePath)) {
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(filePath.toFile()), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.trim().isEmpty()) {
                        try {
                            ChatMessage message = objectMapper.readValue(line, ChatMessage.class);
                            messages.add(message);
                        } catch (Exception e) {
                            log.error("Error parsing message line: {} -> {}", line, e.getMessage());
                        }
                    }
                }
            } catch (IOException e) {
                log.error("Error loading messages from file: {}", fileName, e);
            }
        }
        return messages;
    }



    private String getPrivateMessageFileName(String fromUserId, String toUserId) {
        String[] userIds = {fromUserId, toUserId};
        Arrays.sort(userIds);
        // 只返回用户ID组合，不包含文件后缀
        return String.format("%s_%s", userIds[0], userIds[1]);
    }

    private String getRoomMessageFileName(String roomId) {
        // 只返回房间ID，不包含文件后缀
        return roomId;
    }


    /**
     * 获取当前可写入的文件
     */
    private Path getCurrentMessageFile(String baseFileName) {
        lock.readLock().lock();
        try {
            MessageFileIndex index = fileIndices.computeIfAbsent(baseFileName,
                    k -> new MessageFileIndex());

            // 确定基础目录
            String baseDir = baseFileName.contains("_") ? PRIVATE_CHAT_DIR : ROOM_CHAT_DIR;

            // 构建完整路径：baseStoragePath/baseDir/chatDir/file
            Path chatDir = Paths.get(baseStoragePath, baseDir, baseFileName);

            // 确保目录存在
            if (!Files.exists(chatDir)) {
                Files.createDirectories(chatDir);
            }

            // 构建文件路径
            Path currentFile = chatDir.resolve(
                    String.format("messages_%d%s", index.getCurrentIndex(), FILE_SUFFIX));

            if (Files.exists(currentFile) &&
                    Files.size(currentFile) >= config.getMaxFileSize()) {
                // 需要创建新文件
                lock.readLock().unlock();
                lock.writeLock().lock();
                try {
                    // 双重检查
                    if (Files.size(currentFile) >= config.getMaxFileSize()) {
                        index.setCurrentIndex(index.getCurrentIndex() + 1);
                        currentFile = chatDir.resolve(
                                String.format("messages_%d%s", index.getCurrentIndex(), FILE_SUFFIX));
                    }
                } finally {
                    lock.writeLock().unlock();
                    lock.readLock().lock();
                }
            }
            return currentFile;
        } catch (IOException e) {
            log.error("Error getting current message file: {}", baseFileName, e);
            return Paths.get(baseStoragePath, "error.txt");
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * 清理过期消息
     */
    @Scheduled(cron = "0 0 0 * * ?") // 每天凌晨执行
    public void cleanupOldMessages() {
        try {
            long cutoffTime = System.currentTimeMillis() -
                    (config.getRetentionDays() * 24 * 60 * 60 * 1000L);

            Files.walk(Paths.get(baseStoragePath))
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(FILE_SUFFIX))
                    .forEach(p -> {
                        try {
                            if (Files.getLastModifiedTime(p).toMillis() < cutoffTime) {
                                Files.delete(p);
                                log.info("Deleted old message file: {}", p);
                            }
                        } catch (IOException e) {
                            log.error("Error deleting old message file: {}", p, e);
                        }
                    });
        } catch (IOException e) {
            log.error("Error cleaning up old messages", e);
        }
    }

    public void updateMessageReadStatus(String messageId, String userId) {
        // 遍历所有消息文件查找并更新消息状态
        try {
            Files.walk(Paths.get(baseStoragePath))
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(FILE_SUFFIX))
                    .forEach(p -> updateMessageInFile(p, messageId, userId));
        } catch (IOException e) {
            log.error("Error updating message read status", e);
        }
    }

    private void updateMessageInFile(Path file, String messageId, String userId) {
        lock.writeLock().lock();
        try {
            List<String> lines = Files.readAllLines(file);
            boolean updated = false;

            for (int i = 0; i < lines.size(); i++) {
                String line = lines.get(i);
                ChatMessage message = objectMapper.readValue(line, ChatMessage.class);

                if (message.getMessageId().equals(messageId)) {
                    lines.set(i, objectMapper.writeValueAsString(message));
                    updated = true;
                    break;
                }
            }

            if (updated) {
                Files.write(file, lines);
                messageCache.invalidate(file.getFileName().toString());
            }
        } catch (IOException e) {
            log.error("Error updating message in file: {}", file, e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    // 添加缓存统计方法
    public Map<String, Object> getCacheStats() {
        com.github.benmanes.caffeine.cache.stats.CacheStats stats = messageCache.stats();
        Map<String, Object> statsMap = new HashMap<>();
        statsMap.put("hitCount", stats.hitCount());
        statsMap.put("missCount", stats.missCount());
        statsMap.put("evictionCount", stats.evictionCount());
        statsMap.put("averageLoadPenalty", stats.averageLoadPenalty());
        return statsMap;
    }

    @Scheduled(fixedDelay = 10000) // 每十秒执行一次
    public void flushMessageBuffer() {
        messageBuffer.forEach((fileName, messages) -> {
            if (messages.size() >= BATCH_SIZE) {
                flushMessages(fileName, messages);
            }
        });
    }

    private void flushMessages(String fileName, List<ChatMessage> messages) {
        lock.writeLock().lock();
        try {
            Path messageFile = getCurrentMessageFile(fileName);
            try (BufferedWriter writer = Files.newBufferedWriter(messageFile,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                for (ChatMessage message : messages) {
                    String messageJson = objectMapper.writeValueAsString(message) + "\n";
                    writer.write(messageJson);
                }
                writer.flush();
            }

            // 清空缓冲区
            messages.clear();
            // 更新缓存
            messageCache.invalidate(fileName);

        } catch (IOException e) {
            log.error("Error flushing messages to file: {}", fileName, e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    // 添加时间范围判断方法
    private boolean isInTimeRange(ChatMessage message, long startTime, long endTime) {
        try {
            // 将消息的时间戳转换为long类型进行比较
            long messageTime = LocalDateTime.parse(message.getTimestamp(),
                            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli();

            return messageTime >= startTime && messageTime <= endTime;
        } catch (Exception e) {
            log.error("Error parsing message timestamp: {}", message.getTimestamp(), e);
            return false;
        }
    }
    //
//    // 修改按时间范围查找消息的方法
//    public List<ChatMessage> findMessagesByTimeRange(String userId, long startTime, long endTime) {
//        List<ChatMessage> results = new ArrayList<>();
//        try {
//            // 遍历用户相关的所有消息文件
//            Path privatePath = Paths.get(baseStoragePath, PRIVATE_CHAT_DIR);
//            if (Files.exists(privatePath)) {
//                Files.list(privatePath)
//                    .filter(p -> p.toString().contains(userId))
//                    .forEach(p -> {
//                        try {
//                            // 从文件加载消息
//                            List<ChatMessage> messages = loadMessagesFromFile(p.toString());
//                            // 过滤符合时间范围的消息
//                            messages.stream()
//                                .filter(msg -> isInTimeRange(msg, startTime, endTime))
//                                .forEach(results::add);
//                        } catch (Exception e) {
//                            log.error("Error loading messages from file: {}", p, e);
//                        }
//                    });
//            }
//        } catch (IOException e) {
//            log.error("Error searching messages by time range", e);
//        }
//        // 按时间排序
//        results.sort((m1, m2) -> m1.getTimestamp().compareTo(m2.getTimestamp()));
//        return results;
//    }
    // 添加消息搜索功能
    public List<ChatMessage> searchMessages(String userId, String keyword) {
        List<ChatMessage> results = new ArrayList<>();
        try {
            Files.walk(Paths.get(baseStoragePath))
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().contains(userId))
                    .forEach(p -> {
                        try {
                            List<String> lines = Files.readAllLines(p);
                            for (String line : lines) {
                                ChatMessage message = objectMapper.readValue(line, ChatMessage.class);
                                if (message.getContent().contains(keyword)) {
                                    results.add(message);
                                }
                            }
                        } catch (IOException e) {
                            log.error("Error searching messages in file: {}", p, e);
                        }
                    });
        } catch (IOException e) {
            log.error("Error searching messages", e);
        }
        return results;
    }
    /**
     * 构建时间索引
     */
    private void buildTimeIndex(String filePath) {
        String fileName = Paths.get(filePath).getFileName().toString();
        MessageTimeIndex index = new MessageTimeIndex();
        long position = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(filePath), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                // 跳过空行
                if (line.trim().isEmpty()) {
                    position += line.length() + System.lineSeparator().length();
                    continue;
                }

                try {
                    // 修复 JSON 格式
                    String jsonLine = line.trim();
                    if (!jsonLine.startsWith("{")) {
                        if (jsonLine.contains("messageId")) {
                            int start = jsonLine.indexOf("messageId");
                            jsonLine = "{\"" + jsonLine.substring(start);
                        } else if (jsonLine.contains("geId")) {
                            jsonLine = "{\"messa" + jsonLine;
                        } else if (jsonLine.contains("\"d\":")) {
                            jsonLine = "{\"messageI" + jsonLine.substring(1);
                        } else if (jsonLine.startsWith(":")) {
                            jsonLine = jsonLine.substring(1).trim();
                        }
                    }

                    jsonLine = jsonLine.replaceAll("([a-zA-Z]+):", "\"$1\":");
                    jsonLine = jsonLine.replaceAll(",\\s*}", "}");
                    if (!jsonLine.endsWith("}")) {
                        jsonLine = jsonLine + "}";
                    }

                    log.debug("Processing JSON line: {}", jsonLine);
                    ChatMessage message = objectMapper.readValue(jsonLine, ChatMessage.class);
                    LocalDateTime messageTime = LocalDateTime.parse(
                            message.getTimestamp(),
                            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

                    index.getTimeToFileMap().put(messageTime, fileName);
                    index.getTimeToPositionMap().put(messageTime, position);
                    index.updateFileTimeRange(fileName, messageTime);

                    // 更新消息计数
                    index.getFileMessageCount().merge(fileName, 1, Integer::sum);

                    log.debug("Indexed message: {} at position: {} in file: {}",
                            message.getMessageId(), position, fileName);
                } catch (Exception e) {
                    log.error("Error parsing message at position {} in file {}: {}\nLine content: {}",
                            position, fileName, e.getMessage(), line);
                }

                position += line.length() + System.lineSeparator().length();
            }

            timeIndices.put(fileName, index);
            log.info("Built time index for file: {}, total messages: {}",
                    fileName, index.getFileMessageCount().get(fileName));

        } catch (IOException e) {
            log.error("Error building time index for file: {}", filePath, e);
        }
    }
    private String readMessage(RandomAccessFile raf) throws IOException {
        String line = raf.readLine();
        if (line == null || line.trim().isEmpty()) {
            return null;
        }

        // 修复 JSON 格式
        String jsonLine = line.trim();

        // 1. 处理开头缺失的情况
        if (!jsonLine.startsWith("{")) {
            if (jsonLine.contains("messageId")) {
                int start = jsonLine.indexOf("messageId");
                jsonLine = "{\"" + jsonLine.substring(start);
            } else if (jsonLine.contains("geId")) {
                // 处理 messageId 被截断的情况
                jsonLine = "{\"messa" + jsonLine;
            } else if (jsonLine.contains("\"d\":")) {
                jsonLine = "{\"messageI" + jsonLine.substring(1);
            } else if (jsonLine.startsWith(":")) {
                jsonLine = jsonLine.substring(1).trim();
            }
        }

        // 2. 确保所有字段名都有引号
        jsonLine = jsonLine.replaceAll("([a-zA-Z]+):", "\"$1\":");

        // 3. 修复可能的多余逗号
        jsonLine = jsonLine.replaceAll(",\\s*}", "}");

        // 4. 确保以 } 结尾
        if (!jsonLine.endsWith("}")) {
            jsonLine = jsonLine + "}";
        }

        log.debug("Processed JSON line: {}", jsonLine);
        return jsonLine;
    }

    /**
     * 按时间范围分页查询消息
     */
    public Result<ChatMessage> findMessagesByTimeRange(
            String userId, LocalDateTime startTime, LocalDateTime endTime, int page) {

        List<ChatMessage> messages = new ArrayList<>();
        int total = 0;
        int start = page * PAGE_SIZE;

        try {
            // 分别获取私聊和群聊目录下的相关文件
            List<Path> relevantFiles = new ArrayList<>();

            // 检查私聊目录
            Path privatePath = Paths.get(baseStoragePath, PRIVATE_CHAT_DIR);
            log.info("Checking private chat directory: {}", privatePath);

            if (Files.exists(privatePath)) {
                // 修改：遍历私聊目录下的所有子目录
                try (Stream<Path> privateChats = Files.list(privatePath)) {
                    privateChats
                            .filter(Files::isDirectory)
                            .filter(p -> p.getFileName().toString().contains(userId))
                            .forEach(chatDir -> {
                                try (DirectoryStream<Path> messageFiles =
                                             Files.newDirectoryStream(chatDir, "messages_*.txt")) {
                                    for (Path messageFile : messageFiles) {
                                        relevantFiles.add(messageFile);
                                    }
                                } catch (IOException e) {
                                    log.error("Error listing message files in directory: {}", chatDir, e);
                                }
                            });
                }
                log.info("Found private files: {}", relevantFiles);
            } else {
                log.warn("Private chat directory does not exist: {}", privatePath);
            }

            // 检查群聊目录
            Path roomPath = Paths.get(baseStoragePath, ROOM_CHAT_DIR);
            log.info("Checking room chat directory: {}", roomPath);

            if (Files.exists(roomPath)) {
                // 修改：遍历群聊目录下的所有子目录
                try (Stream<Path> roomChats = Files.list(roomPath)) {
                    roomChats
                            .filter(Files::isDirectory)
                            .forEach(chatDir -> {
                                try (DirectoryStream<Path> messageFiles =
                                             Files.newDirectoryStream(chatDir, "messages_*.txt")) {
                                    for (Path messageFile : messageFiles) {
                                        relevantFiles.add(messageFile);
                                        log.debug("Added room message file: {}", messageFile);
                                    }
                                } catch (IOException e) {
                                    log.error("Error listing message files in directory: {}", chatDir, e);
                                }
                            });
                }
                log.info("Found room files: {}", relevantFiles);
            } else {
                log.warn("Room chat directory does not exist: {}", roomPath);
            }

            log.info("Total relevant files found: {}", relevantFiles.size());

            // 使用 TreeMap 确保消息按时间排序
            TreeMap<LocalDateTime, ChatMessage> timeOrderedMessages = new TreeMap<>();

            // 处理每个文件
            for (Path file : relevantFiles) {
                String fileName = file.getFileName().toString();
                MessageTimeIndex index = timeIndices.get(fileName);

                if (index == null) {
                    log.info("Building time index for file: {}", file);
                    buildTimeIndex(file.toAbsolutePath().toString());
                    index = timeIndices.get(fileName);
                    if (index == null) {
                        log.error("Failed to build time index for file: {}", fileName);
                        continue;
                    }
                }

                // 获取时间范围内的消息位置
                NavigableMap<LocalDateTime, Long> positions = index.getTimeToPositionMap()
                        .subMap(startTime, true, endTime, true);

                log.info("Found {} messages in time range for file: {}", positions.size(), fileName);

                // 读取消息
                try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "r")) {
                    for (Map.Entry<LocalDateTime, Long> entry : positions.entrySet()) {
                        try {
                            raf.seek(entry.getValue());
                            String jsonLine = readMessage(raf);
                            if (jsonLine != null) {
                                ChatMessage message = objectMapper.readValue(jsonLine, ChatMessage.class);
                                // 只添加属于该用户的消息
                                if (message.getFromUserId().equals(userId)) {
                                    timeOrderedMessages.put(entry.getKey(), message);
                                    log.debug("Added message: {} for user: {}", message.getMessageId(), userId);
                                }
                            }
                        } catch (Exception e) {
                            log.error("Error reading message at position {} in file {}: {}",
                                    entry.getValue(), fileName, e.getMessage());
                        }
                    }
                }
            }

            // 计算总数
            total = timeOrderedMessages.size();

            // 分页获取消息
            if (total > 0) {
                List<ChatMessage> allMessages = new ArrayList<>(timeOrderedMessages.values());
                Collections.reverse(allMessages); // 按时间倒序排列

                int fromIndex = page * PAGE_SIZE;
                int toIndex = Math.min(fromIndex + PAGE_SIZE, total);

                if (fromIndex < total) {
                    messages = allMessages.subList(fromIndex, toIndex);
                }
            }

            log.info("Retrieved {} messages out of total {} for user {}",
                    messages.size(), total, userId);

        } catch (IOException e) {
            log.error("Error searching messages by time range", e);
        }

        return new Result<>(messages, total, page, PAGE_SIZE);
    }
    /**
     * 更新时间索引
     */
    private void updateTimeIndex(String fileName, ChatMessage message, long position) {
        MessageTimeIndex index = timeIndices.computeIfAbsent(fileName, k -> new MessageTimeIndex());

        try {
            LocalDateTime messageTime = LocalDateTime.parse(
                    message.getTimestamp(),
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

            index.getTimeToFileMap().put(messageTime, fileName);
            index.getTimeToPositionMap().put(messageTime, position);
            index.updateFileTimeRange(fileName, messageTime);

            // 使用 merge 来更新消息计数
            index.getFileMessageCount().merge(fileName, 1, Integer::sum);

            log.debug("Updated time index for message: {} at position: {} in file: {}",
                    message.getMessageId(), position, fileName);
        } catch (Exception e) {
            log.error("Error updating time index for message: {} in file: {}",
                    message.getMessageId(), fileName, e);
        }
    }
    /**
     * 查询私聊消息
     */
    public Result<ChatMessage> findPrivateMessagesByTimeRange(
            String userId, String targetUserId, LocalDateTime startTime, LocalDateTime endTime, int page) {

        List<ChatMessage> messages = new ArrayList<>();
        int total = 0;
        int start = page * PAGE_SIZE;

        try {
            // 获取私聊文件
            String fileName = getPrivateMessageFileName(userId, targetUserId);
            Path filePath = Paths.get(baseStoragePath, PRIVATE_CHAT_DIR, fileName);
            log.info("Looking for private messages in file: {}", filePath);

            if (Files.exists(filePath)) {
                log.info("File exists: {}", filePath);
                // 检查目录下的所有消息文件
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(filePath, "messages_*.txt")) {
                    for (Path messageFile : stream) {
                        log.info("Processing message file: {}", messageFile);
                        String messageFileName = messageFile.getFileName().toString();
                        MessageTimeIndex index = timeIndices.get(messageFileName);

                        if (index == null) {
                            log.info("Building time index for file: {}", messageFile);
                            buildTimeIndex(messageFile.toAbsolutePath().toString());
                            index = timeIndices.get(messageFileName);
                            if (index == null) {
                                log.error("Failed to build time index for file: {}", messageFileName);
                                continue;
                            }
                        }

                        // 获取时间范围内的消息位置
                        NavigableMap<LocalDateTime, Long> positions = index.getTimeToPositionMap()
                                .subMap(startTime, true, endTime, true);

                        log.info("Found {} messages in time range [{} - {}] for file: {}",
                                positions.size(), startTime, endTime, messageFileName);
                        total += positions.size();

                        // 读取指定位置的消息
                        if (!positions.isEmpty()) {
                            try (RandomAccessFile raf = new RandomAccessFile(messageFile.toFile(), "r")) {
                                for (Map.Entry<LocalDateTime, Long> entry : positions.entrySet()) {
                                    if (messages.size() >= PAGE_SIZE) {
                                        break;
                                    }
                                    if (start > 0) {
                                        start--;
                                        continue;
                                    }
                                    raf.seek(entry.getValue());
                                    String jsonLine = readMessage(raf);
                                    if (jsonLine != null) {
                                        ChatMessage message = objectMapper.readValue(jsonLine, ChatMessage.class);
                                        // 只添加属于该用户的消息
                                        if (message.getFromUserId().equals(userId)) {
                                            messages.add(message);
                                            log.debug("Added message: {} for user: {}", message.getMessageId(), userId);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                log.warn("Private chat directory does not exist: {}", filePath);
            }

            log.info("Retrieved {} messages out of total {} for users {}-{}",
                    messages.size(), total, userId, targetUserId);

        } catch (IOException e) {
            log.error("Error searching private messages", e);
        }

        return new Result<>(messages, total, page, PAGE_SIZE);
    }

    /**
     * 查询群聊消息
     */
    public Result<ChatMessage> findRoomMessagesByTimeRange(
            String roomId, LocalDateTime startTime, LocalDateTime endTime, int page) {
        List<ChatMessage> messages = new ArrayList<>();
        int total = 0;

        try {
            Path roomPath = Paths.get(baseStoragePath, ROOM_CHAT_DIR, roomId);
            log.info("Looking for room messages in directory: {}", roomPath);

            if (Files.exists(roomPath)) {
                try (DirectoryStream<Path> messageFiles =
                             Files.newDirectoryStream(roomPath, "messages_*.txt")) {
                    for (Path messageFile : messageFiles) {
                        String fileName = messageFile.getFileName().toString();
                        MessageTimeIndex index = timeIndices.get(fileName);

                        if (index == null) {
                            log.info("Building time index for file: {}", messageFile);
                            buildTimeIndex(messageFile.toAbsolutePath().toString());
                            index = timeIndices.get(fileName);
                            if (index == null) {
                                log.error("Failed to build time index for file: {}", fileName);
                                continue;
                            }
                        }

                        // 获取时间范围内的消息位置
                        NavigableMap<LocalDateTime, Long> positions = index.getTimeToPositionMap()
                                .subMap(startTime, true, endTime, true);

                        log.info("Found {} messages in time range [{}] for file: {}",
                                positions.size(), startTime + " - " + endTime, fileName);

                        // 读取消息
                        try (RandomAccessFile raf = new RandomAccessFile(messageFile.toFile(), "r")) {
                            for (Map.Entry<LocalDateTime, Long> entry : positions.entrySet()) {
                                try {
                                    raf.seek(entry.getValue());
                                    String jsonLine = readMessage(raf);
                                    if (jsonLine != null) {
                                        ChatMessage message = objectMapper.readValue(jsonLine, ChatMessage.class);
                                        // 只添加属于该群的消息
                                        if (message.getRoomId() != null && message.getRoomId().equals(roomId)) {
                                            messages.add(message);
                                            log.debug("Added room message: {} for room: {}",
                                                    message.getMessageId(), roomId);
                                        }
                                    }
                                } catch (Exception e) {
                                    log.error("Error reading message at position {} in file {}: {}",
                                            entry.getValue(), fileName, e.getMessage());
                                }
                            }
                        }
                    }
                }
            } else {
                log.warn("Room directory does not exist: {}", roomPath);
            }

            // 按时间排序
            messages.sort((m1, m2) -> {
                LocalDateTime t1 = LocalDateTime.parse(m1.getTimestamp(),
                        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                LocalDateTime t2 = LocalDateTime.parse(m2.getTimestamp(),
                        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
                return t2.compareTo(t1); // 倒序排列
            });

            // 计算总数
            total = messages.size();

            // 分页
            int fromIndex = page * PAGE_SIZE;
            int toIndex = Math.min(fromIndex + PAGE_SIZE, total);

            if (fromIndex < total) {
                messages = messages.subList(fromIndex, toIndex);
            } else {
                messages = new ArrayList<>();
            }

            log.info("Retrieved {} messages out of total {} for room {}",
                    messages.size(), total, roomId);

        } catch (IOException e) {
            log.error("Error searching room messages", e);
        }

        return new Result<>(messages, total, page, PAGE_SIZE);
    }

    // 判断是否为活动消息
    private boolean isActivityMessage(ChatMessage message) {
        if (message == null) {
            return false;
        }
        return Objects.requireNonNull(message.getType()) == ChatMessage.MessageType.ACTIVITY_CHAT;

    }
}