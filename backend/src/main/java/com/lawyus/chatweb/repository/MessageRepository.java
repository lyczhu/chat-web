package com.lawyus.chatweb.repository;

import com.lawyus.chatweb.entity.Message;
import com.lawyus.chatweb.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息仓库接口
 */
@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
    
    /**
     * 查找两个用户之间的消息
     */
    List<Message> findBySenderAndReceiverOrSenderAndReceiverOrderByCreatedAtDesc(
            User user1, User user2, User user3, User user4);
    
    /**
     * 分页查找两个用户之间的消息
     */
    @Query("SELECT m FROM Message m WHERE " +
           "(m.sender.id = :userId1 AND m.receiver.id = :userId2) OR " +
           "(m.sender.id = :userId2 AND m.receiver.id = :userId1) " +
           "ORDER BY m.createdAt DESC")
    Page<Message> findMessagesBetweenUsers(
            @Param("userId1") Long userId1,
            @Param("userId2") Long userId2,
            Pageable pageable);

    /**
     * 分页查找指定用户参与（发送或接收）的最近消息
     */
    @Query("SELECT m FROM Message m WHERE " +
           "m.sender.id = :userId OR m.receiver.id = :userId " +
           "ORDER BY m.createdAt DESC")
    Page<Message> findRecentMessagesByUser(
            @Param("userId") Long userId,
            Pageable pageable);
    
    /**
     * 查找用户发送的未读消息
     */
    List<Message> findByReceiverAndStatus(User receiver, String status);
    
    /**
     * 查找两个用户之间指定时间之后的消息
     */
    @Query("SELECT m FROM Message m WHERE " +
           "((m.sender.id = :userId1 AND m.receiver.id = :userId2) OR " +
           "(m.sender.id = :userId2 AND m.receiver.id = :userId1)) AND " +
           "m.createdAt > :since " +
           "ORDER BY m.createdAt ASC")
    List<Message> findNewMessagesSince(
            @Param("userId1") Long userId1,
            @Param("userId2") Long userId2,
            @Param("since") LocalDateTime since);
    
    /**
     * 将消息标记为已读
     */
    @Modifying
    @Transactional
    @Query("UPDATE Message m SET m.status = 'read', m.readAt = :readAt WHERE " +
           "m.receiver.id = :receiverId AND m.sender.id = :senderId AND m.status IN ('sent', 'delivered')")
    int markMessagesAsRead(
            @Param("senderId") Long senderId,
            @Param("receiverId") Long receiverId,
            @Param("readAt") LocalDateTime readAt);
    
    /**
     * 统计两个用户之间的未读消息数量
     */
    @Query("SELECT COUNT(m) FROM Message m WHERE " +
           "m.sender.id = :senderId AND m.receiver.id = :receiverId AND m.status IN ('sent', 'delivered')")
    Long countUnreadMessages(
            @Param("senderId") Long senderId,
            @Param("receiverId") Long receiverId);
    
    /**
     * 查找用户最近联系过的用户
     */
    @Query("SELECT DISTINCT CASE " +
           "WHEN m.sender.id = :userId THEN m.receiver " +
           "WHEN m.receiver.id = :userId THEN m.sender " +
           "END " +
           "FROM Message m " +
           "WHERE m.sender.id = :userId OR m.receiver.id = :userId " +
           "ORDER BY m.createdAt DESC")
    List<User> findRecentContacts(@Param("userId") Long userId, Pageable pageable);
}