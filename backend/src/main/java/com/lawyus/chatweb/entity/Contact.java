package com.lawyus.chatweb.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

import com.lawyus.chatweb.entity.converter.ContactStatusConverter;

/**
 * 联系人实体类
 */
@Entity
@Table(name = "contacts", indexes = {
    @Index(name = "idx_user_id", columnList = "user_id"),
    @Index(name = "idx_contact_user_id", columnList = "contact_user_id"),
    @Index(name = "idx_user_contact", columnList = "user_id, contact_user_id", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Contact {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contact_user_id", nullable = false)
    private User contactUser;
    
    @Column(name = "alias", length = 50)
    private String alias;
    
    @Column(name = "status", nullable = false)
    @Convert(converter = ContactStatusConverter.class)
    private ContactStatus status = ContactStatus.ACTIVE;


    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }


    @Column(name = "unread_count", nullable = false)
    private Integer unreadCount = 0;

    @Column(name = "last_message_time")
    private LocalDateTime lastMessageTime;

    @Column(name = "last_message_content", length = 500)
    private String lastMessageContent;
}