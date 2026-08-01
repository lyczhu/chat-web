package com.lawyus.chatweb.service;

import java.time.LocalDateTime;
import java.util.List;

import com.lawyus.chatweb.dto.ContactDto;
import com.lawyus.chatweb.dto.auth.AuthResponse;
import com.lawyus.chatweb.entity.User;

public interface IContactService {

    List<ContactDto> getContactsForCurrentUser();

    List<ContactDto> getPendingContactRequestsForCurrentUser();

    Long getPendingRequestCountForCurrentUser();

    List<AuthResponse.UserInfo> searchUsersAsUserInfo(String keyword);

    ContactDto addContactForCurrentUser(Long contactUserId, String alias);

    ContactDto confirmContactForCurrentUser(Long contactUserId);

    void rejectContactForCurrentUser(Long contactUserId);

    void deleteContactForCurrentUser(Long contactUserId);

    List<ContactDto> getContacts(Long userId);

    List<ContactDto> getPendingContactRequests(Long userId);

    Long getPendingRequestCount(Long userId);

    List<User> searchUsers(String keyword);

    ContactDto addContact(Long userId, Long contactUserId, String alias);

    ContactDto confirmContact(Long userId, Long contactUserId);

    void rejectContact(Long userId, Long contactUserId);

    void deleteContact(Long userId, Long contactUserId);

    void updateContactLastMessage(Long userId, Long contactUserId, String lastMessage, LocalDateTime timestamp);

    void incrementUnreadCount(Long senderId, Long receiverId);

    void decrementUnreadCount(Long senderId, Long receiverId);

    void resetUnreadCount(Long senderId, Long receiverId);
}