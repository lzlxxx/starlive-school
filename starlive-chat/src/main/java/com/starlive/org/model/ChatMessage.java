package com.starlive.org.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * 聊天消息实体类
 * 用于封装聊天相关的所有消息类型
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChatMessage {
    /** 消息的唯一标识符 */
    private String messageId;

    /** 发送消息的用户ID */
    private String fromUserId;

    /** 发送消息的用户名称 */
    private String fromUserName;

    /** 接收消息的用户ID（私聊时使用） */
    private String toUserId;

    /** 聊天房间ID（群聊时使用） */
    private String roomId;

    /** 消息内容 */
    private String content;

    /** 消息类型 */
    private MessageType type;

    /** 消息发送时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime timestamp;

    /**
     * 消息类型枚举
     * 用于区分不同类型的消息
     */
    public enum MessageType {
        /** 私聊消息 */
        PRIVATE_CHAT,

        /** 房间群聊消息 */
        ROOM_CHAT,

        /** 加入房间的消息 */
        JOIN_ROOM,

        /** 离开房间的消息 */
        LEAVE_ROOM,

        /** 心跳消息 */
        HEARTBEAT
    }
}