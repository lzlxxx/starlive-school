package com.starlive.org.service;

import com.starlive.org.model.ChatMessage;
import java.util.List;

/**
 * 聊天服务接口
 * 定义了聊天系统的核心业务功能
 */
public interface ChatService {

    /**
     * 发送私聊消息
     * @param message 待发送的消息对象，必须包含发送者ID和接收者ID
     * @throws RuntimeException 当消息发送失败时抛出
     */
    void sendPrivateMessage(ChatMessage message);

    /**
     * 发送房间消息
     * @param message 待发送的消息对象，必须包含发送者ID和房间ID
     * @throws RuntimeException 当消息发送失败时抛出
     */
    void sendRoomMessage(ChatMessage message);

    /**
     * 获取私聊历史消息
     * @param fromUserId 发送者ID
     * @param toUserId 接收者ID
     * @param limit 返回的消息数量上限
     * @return 按时间倒序排列的消息列表
     */
    List<ChatMessage> getPrivateMessageHistory(String fromUserId, String toUserId, int limit);

    /**
     * 获取房间历史消息
     * @param roomId 房间ID
     * @param limit 返回的消息数量上限
     * @return 按时间倒序排列的消息列表
     */
    List<ChatMessage> getRoomMessageHistory(String roomId, int limit);

    /**
     * 用户加入聊天房间
     * @param userId 用户ID
     * @param roomId 房间ID
     * @throws RuntimeException 当加入房间失败时抛出
     */
    void joinRoom(String userId, String roomId);

    /**
     * 用户离开聊天房间
     * @param userId 用户ID
     * @param roomId 房间ID
     * @throws RuntimeException 当离开房间失败时抛出
     */
    void leaveRoom(String userId, String roomId);

    /**
     * 获取房间当前在线用户数
     * @param roomId 房间ID
     * @return 在线用户数量
     */
    int getRoomOnlineCount(String roomId);

    /**
     * 检查用户是否在线
     * @param userId 用户ID
     * @return true表示用户在线，false表示用户离线
     */
    boolean isUserOnline(String userId);
}