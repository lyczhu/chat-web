package com.lawyus.chatweb.service;

import com.lawyus.chatweb.service.dto.ChatSendResult;

/**
 * 聊天消息业务编排服务
 * <p>
 * 封装聊天相关的业务逻辑（消息落库、联系人更新、已读回执解析），
 * 供 WebSocket Controller 与 REST 层复用，使传输层与业务解耦。
 */
public interface IChatMessagingService {

    /**
     * 处理聊天消息发送：落库并更新联系人最近消息。
     *
     * @param senderUsername 发送者用户名
     * @param receiverId     接收者 ID
     * @param content        消息内容
     * @return 发送结果（含推送所需信息）
     */
    ChatSendResult sendChatMessage(String senderUsername, Long receiverId, String content);

    /**
     * 处理消息已读：标记已读并返回需要接收已读回执的发送者用户名。
     *
     * @param messageId     消息 ID
     * @param readerUsername 读者用户名
     * @return 该消息发送者用户名；若无需回执则返回 null
     */
    String markMessageRead(String messageId, String readerUsername);
}
