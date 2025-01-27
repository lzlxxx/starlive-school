package com.starlive.org.service;

import com.starlive.org.model.ChatMessage;
import java.util.List;

/**
 * 活动聊天服务接口
 * 定义了活动聊天相关的业务功能
 */
public interface ActivityChatService {
    
    /**
     * 加入活动聊天
     * @param userId 用户ID
     * @param activityId 活动ID
     * @throws IllegalArgumentException 当用户ID或活动ID无效时抛出
     */
    void joinActivity(String userId, String activityId);

    /**
     * 离开活动聊天
     * @param userId 用户ID
     * @param activityId 活动ID
     * @throws IllegalArgumentException 当用户ID或活动ID无效时抛出
     */
    void leaveActivity(String userId, String activityId);

    /**
     * 发送活动聊天消息
     * @param message 消息对象，必须包含发送者ID和活动ID
     * @throws IllegalArgumentException 当消息对象无效时抛出
     */
    void sendActivityMessage(ChatMessage message);

    /**
     * 获取活动聊天历史消息
     * @param activityId 活动ID
     * @param limit 返回的消息数量上限
     * @return 按时间倒序排列的消息列表
     * @throws IllegalArgumentException 当活动ID无效时抛出
     */
    List<ChatMessage> getActivityMessageHistory(String activityId, int limit);

    /**
     * 获取活动在线用户数
     * @param activityId 活动ID
     * @return 在线用户数量
     * @throws IllegalArgumentException 当活动ID无效时抛出
     */
    int getActivityOnlineCount(String activityId);

    /**
     * 检查用户是否在活动聊天中
     * @param userId 用户ID
     * @param activityId 活动ID
     * @return true表示用户在活动中，false表示不在
     */
    boolean isUserInActivity(String userId, String activityId);

    /**
     * 获取活动所有在线用户
     * @param activityId 活动ID
     * @return 在线用户ID列表
     */
    List<String> getActivityOnlineUsers(String activityId);
} 