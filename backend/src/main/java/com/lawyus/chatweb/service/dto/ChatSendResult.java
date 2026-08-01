package com.lawyus.chatweb.service.dto;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 聊天消息发送结果
 * <p>
 * 由业务服务返回，携带推送所需的发送者/接收者信息与回执数据，
 * 使 WebSocket Controller 无需感知落库与联系人更新等业务细节。
 */
@Data
@AllArgsConstructor
public class ChatSendResult {

    /** 消息发送者用户名（用于回执推送目标） */
    private final String senderUsername;

    /** 消息接收者用户名（用于消息推送目标） */
    private final String receiverUsername;

    /** 落库后的消息 ID */
    private final Long messageId;

    /** 发送者 ID */
    private final Long senderId;

    /** 接收者 ID */
    private final Long receiverId;

    /** 消息内容 */
    private final String content;

    /** 消息时间戳 */
    private final LocalDateTime timestamp;
}
