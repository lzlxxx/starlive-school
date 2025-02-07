package com.starlive.org.service;

import com.starlive.org.model.ChatMessage;

import java.util.List;

/**
 * 消息同步服务接口
 * 定义了同步私聊消息和活动消息的方法
 */
public interface MessageSyncService {

    /**
     * 同步私聊消息
     * @param userId 用户ID
     * @param lastSyncTime 最后同步时间
     * @param limit 获取消息数量限制
     * @return 新消息列表
     */
    List<ChatMessage> syncPrivateMessages(String userId, String lastSyncTime, int limit);

    /**
     * 同步活动消息
     * @param userId 用户ID
     * @param activityId 活动ID
     * @param lastSyncTime 最后同步时间
     * @param limit 获取消息数量限制
     * @return 新消息列表
     */
    List<ChatMessage> syncActivityMessages(String userId, String activityId, String lastSyncTime, int limit);
}