package com.lawyus.chatweb.repository;

import com.lawyus.chatweb.entity.Contact;
import com.lawyus.chatweb.entity.ContactStatus;
import com.lawyus.chatweb.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 联系人仓库接口
 */
@Repository
public interface ContactRepository extends JpaRepository<Contact, Long> {
    
    /**
     * 根据用户查找所有联系人
     */
    List<Contact> findByUserAndStatusOrderByLastMessageTimeDesc(User user, ContactStatus status);
    
    /**
     * 根据用户和联系人用户查找联系人关系
     */
    Optional<Contact> findByUserAndContactUser(User user, User contactUser);
    
    /**
     * 检查联系人关系是否存在
     */
    boolean existsByUserAndContactUserAndStatus(User user, User contactUser, ContactStatus status);
    
    /**
     * 根据用户和联系人用户ID查找联系人
     */
    @Query("SELECT c FROM Contact c WHERE c.user.id = :userId AND c.contactUser.id = :contactUserId")
    Optional<Contact> findByUserIdAndContactUserId(
            @Param("userId") Long userId,
            @Param("contactUserId") Long contactUserId);
    
    /**
     * 查找待确认的联系人请求
     */
    List<Contact> findByContactUserAndStatus(User contactUser, ContactStatus status);

    /**
     * 统计指定用户、指定状态的联系人数量
     */
    long countByContactUserAndStatus(User contactUser, ContactStatus status);

    /**
     * 原子自增未读计数
     */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Contact c SET c.unreadCount = c.unreadCount + 1, c.updatedAt = :now " +
           "WHERE c.user.id = :userId AND c.contactUser.id = :contactUserId")
    int incrementUnreadCount(
            @Param("userId") Long userId,
            @Param("contactUserId") Long contactUserId,
            @Param("now") LocalDateTime now);

    /**
     * 原子自减未读计数（不低于 0）
     */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Contact c SET c.unreadCount = c.unreadCount - 1, c.updatedAt = :now " +
           "WHERE c.user.id = :userId AND c.contactUser.id = :contactUserId AND c.unreadCount > 0")
    int decrementUnreadCount(
            @Param("userId") Long userId,
            @Param("contactUserId") Long contactUserId,
            @Param("now") LocalDateTime now);

    /**
     * 重置未读计数为 0
     */
    @Modifying
    @Query("UPDATE Contact c SET c.unreadCount = 0, c.updatedAt = :now " +
           "WHERE c.user.id = :userId AND c.contactUser.id = :contactUserId")
    int resetUnreadCount(
            @Param("userId") Long userId,
            @Param("contactUserId") Long contactUserId,
            @Param("now") LocalDateTime now);
    
    /**
     * 统计用户的未读消息总数
     */
    @Query("SELECT SUM(c.unreadCount) FROM Contact c WHERE c.user.id = :userId AND c.status = com.lawyus.chatweb.entity.ContactStatus.ACTIVE")
    Integer sumUnreadCountByUserId(@Param("userId") Long userId);

    /**
     * 根据用户ID查找所有联系人（包括对方信息）
     */
    @Query("SELECT c FROM Contact c JOIN FETCH c.contactUser WHERE c.user.id = :userId AND c.status = com.lawyus.chatweb.entity.ContactStatus.ACTIVE ORDER BY c.lastMessageTime DESC NULLS LAST, c.updatedAt DESC")
    List<Contact> findContactsWithUserInfo(@Param("userId") Long userId);
}