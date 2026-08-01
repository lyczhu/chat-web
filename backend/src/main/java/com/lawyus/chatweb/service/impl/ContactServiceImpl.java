package com.lawyus.chatweb.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.lawyus.chatweb.security.CurrentUserProvider;
import com.lawyus.chatweb.service.IAuthService;
import com.lawyus.chatweb.service.IContactService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lawyus.chatweb.dto.ContactDto;
import com.lawyus.chatweb.dto.auth.AuthResponse;
import com.lawyus.chatweb.entity.Contact;
import com.lawyus.chatweb.entity.ContactStatus;
import com.lawyus.chatweb.entity.User;
import com.lawyus.chatweb.exception.ContactRequestPendingException;
import com.lawyus.chatweb.exception.DuplicateResourceException;
import com.lawyus.chatweb.exception.ForbiddenException;
import com.lawyus.chatweb.exception.ResourceNotFoundException;
import com.lawyus.chatweb.repository.ContactRepository;
import com.lawyus.chatweb.repository.UserRepository;

@Service
public class ContactServiceImpl implements IContactService {

    private final ContactRepository contactRepository;
    private final UserRepository userRepository;
    private final IAuthService authService;
    private final CurrentUserProvider currentUserProvider;

    public ContactServiceImpl(ContactRepository contactRepository, UserRepository userRepository,
            IAuthService authService, CurrentUserProvider currentUserProvider) {
        this.contactRepository = contactRepository;
        this.userRepository = userRepository;
        this.authService = authService;
        this.currentUserProvider = currentUserProvider;
    }

    @Override
    public List<ContactDto> getContactsForCurrentUser() {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        return getContacts(currentUserId);
    }

    @Override
    public List<ContactDto> getPendingContactRequestsForCurrentUser() {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        return getPendingContactRequests(currentUserId);
    }

    @Override
    public Long getPendingRequestCountForCurrentUser() {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        return getPendingRequestCount(currentUserId);
    }

    @Override
    public List<AuthResponse.UserInfo> searchUsersAsUserInfo(String keyword) {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        return searchUsers(keyword).stream()
                .filter(user -> !user.getId().equals(currentUserId))
                .map(authService::toUserInfo)
                .toList();
    }

    @Override
    public ContactDto addContactForCurrentUser(Long contactUserId, String alias) {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        return addContact(currentUserId, contactUserId, alias);
    }

    @Override
    public ContactDto confirmContactForCurrentUser(Long contactUserId) {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        return confirmContact(currentUserId, contactUserId);
    }

    @Override
    public void rejectContactForCurrentUser(Long contactUserId) {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        rejectContact(currentUserId, contactUserId);
    }

    @Override
    public void deleteContactForCurrentUser(Long contactUserId) {
        Long currentUserId = currentUserProvider.getCurrentUserId();
        deleteContact(currentUserId, contactUserId);
    }

    @Override
    public List<ContactDto> getContacts(Long userId) {
        List<Contact> contacts = contactRepository.findContactsWithUserInfo(userId);
        return contacts.stream().map(this::convertToContactDto).toList();
    }

    @Override
    public List<ContactDto> getPendingContactRequests(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("用户", userId));
        List<Contact> pendingRequests = contactRepository.findByContactUserAndStatus(user, ContactStatus.PENDING);
        return pendingRequests.stream().map(this::convertToContactDto).toList();
    }

    @Override
    public Long getPendingRequestCount(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("用户", userId));
        return contactRepository.countByContactUserAndStatus(user, ContactStatus.PENDING);
    }

    @Override
    public List<User> searchUsers(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return new ArrayList<>();
        }
        return userRepository.searchByKeyword(keyword);
    }

    @Transactional
    @Override
    public ContactDto addContact(Long userId, Long contactUserId, String alias) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("用户", userId));
        User contactUser = userRepository.findById(contactUserId)
                .orElseThrow(() -> new ResourceNotFoundException("联系人", contactUserId));

        if (userId.equals(contactUserId)) {
            throw new DuplicateResourceException("联系人", "用户", "不能添加自己为联系人");
        }
        if (contactRepository.existsByUserAndContactUserAndStatus(user, contactUser, ContactStatus.ACTIVE)) {
            throw new DuplicateResourceException("联系人", "关系", "已经是联系人");
        }
        if (contactRepository.existsByUserAndContactUserAndStatus(user, contactUser, ContactStatus.PENDING)) {
            throw new ContactRequestPendingException("联系人请求已存在");
        }

        Contact reverseRequest = contactRepository.findByUserIdAndContactUserId(contactUserId, userId)
                .orElse(null);
        if (reverseRequest != null && reverseRequest.getStatus() == ContactStatus.PENDING) {
            reverseRequest.setStatus(ContactStatus.ACTIVE);
            reverseRequest.setUpdatedAt(LocalDateTime.now());
            contactRepository.save(reverseRequest);

            Contact existingContact = contactRepository.findByUserIdAndContactUserId(userId, contactUserId)
                    .orElse(null);
            if (existingContact != null) {
                existingContact.setStatus(ContactStatus.ACTIVE);
                existingContact.setAlias(alias);
                existingContact.setUpdatedAt(LocalDateTime.now());
                return convertToContactDto(contactRepository.save(existingContact));
            }

            Contact contact = new Contact();
            contact.setUser(user);
            contact.setContactUser(contactUser);
            contact.setAlias(alias);
            contact.setStatus(ContactStatus.ACTIVE);
            contact.setUnreadCount(0);
            contact.setCreatedAt(LocalDateTime.now());
            contact.setUpdatedAt(LocalDateTime.now());
            return convertToContactDto(contactRepository.save(contact));
        }

        Contact existingContact = contactRepository.findByUserIdAndContactUserId(userId, contactUserId)
                .orElse(null);
        if (existingContact != null) {
            existingContact.setStatus(ContactStatus.PENDING);
            existingContact.setAlias(alias);
            existingContact.setUnreadCount(0);
            existingContact.setUpdatedAt(LocalDateTime.now());
            return convertToContactDto(contactRepository.save(existingContact));
        }

        Contact contact = new Contact();
        contact.setUser(user);
        contact.setContactUser(contactUser);
        contact.setAlias(alias);
        contact.setStatus(ContactStatus.PENDING);
        contact.setUnreadCount(0);
        contact.setCreatedAt(LocalDateTime.now());
        contact.setUpdatedAt(LocalDateTime.now());
        return convertToContactDto(contactRepository.save(contact));
    }

    @Transactional
    public ContactDto confirmContact(Long userId, Long contactUserId) {
        Contact contact = contactRepository.findByUserIdAndContactUserId(contactUserId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("联系人请求", contactUserId));

        if (contact.getStatus() != ContactStatus.PENDING) {
            throw new ForbiddenException("联系人请求状态不正确");
        }

        contact.setStatus(ContactStatus.ACTIVE);
        contact.setUpdatedAt(LocalDateTime.now());
        contactRepository.save(contact);

        Contact existingReverseContact = contactRepository.findByUserIdAndContactUserId(userId, contactUserId)
                .orElse(null);
        if (existingReverseContact != null) {
            existingReverseContact.setStatus(ContactStatus.ACTIVE);
            existingReverseContact.setUnreadCount(0);
            existingReverseContact.setUpdatedAt(LocalDateTime.now());
            contactRepository.save(existingReverseContact);
            return convertToContactDto(existingReverseContact);
        }

        Contact reverseContact = new Contact();
        reverseContact.setUser(contact.getContactUser());
        reverseContact.setContactUser(contact.getUser());
        reverseContact.setStatus(ContactStatus.ACTIVE);
        reverseContact.setUnreadCount(0);
        reverseContact.setCreatedAt(LocalDateTime.now());
        reverseContact.setUpdatedAt(LocalDateTime.now());
        contactRepository.save(reverseContact);

        return convertToContactDto(reverseContact);
    }

    @Transactional
    @Override
    public void rejectContact(Long userId, Long contactUserId) {
        Contact contact = contactRepository.findByUserIdAndContactUserId(contactUserId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("联系人请求", contactUserId));

        if (contact.getStatus() != ContactStatus.PENDING) {
            throw new ForbiddenException("联系人请求状态不正确");
        }

        contact.setStatus(ContactStatus.DELETED);
        contact.setUpdatedAt(LocalDateTime.now());
        contactRepository.save(contact);
    }

    @Transactional
    @Override
    public void deleteContact(Long userId, Long contactUserId) {
        Contact contact = contactRepository.findByUserIdAndContactUserId(userId, contactUserId)
                .orElseThrow(() -> new ResourceNotFoundException("联系人", contactUserId));

        contact.setStatus(ContactStatus.DELETED);
        contact.setUpdatedAt(LocalDateTime.now());
        contactRepository.save(contact);
    }

    @Transactional
    @Override
    public void updateContactLastMessage(Long userId, Long contactUserId, String lastMessage, LocalDateTime timestamp) {
        updateSingleContactLastMessage(userId, contactUserId, lastMessage, timestamp);
        updateSingleContactLastMessage(contactUserId, userId, lastMessage, timestamp);
    }

    @Transactional
    @Override
    public void incrementUnreadCount(Long senderId, Long receiverId) {
        contactRepository.incrementUnreadCount(receiverId, senderId, LocalDateTime.now());
    }

    @Transactional
    @Override
    public void decrementUnreadCount(Long senderId, Long receiverId) {
        contactRepository.decrementUnreadCount(receiverId, senderId, LocalDateTime.now());
    }

    @Transactional
    @Override
    public void resetUnreadCount(Long senderId, Long receiverId) {
        contactRepository.resetUnreadCount(receiverId, senderId, LocalDateTime.now());
    }

    private void updateSingleContactLastMessage(Long userId, Long contactUserId, String lastMessage, LocalDateTime timestamp) {
        contactRepository.findByUserIdAndContactUserId(userId, contactUserId)
                .ifPresent(contact -> {
                    contact.setLastMessageContent(lastMessage);
                    contact.setLastMessageTime(timestamp);
                    contact.setUpdatedAt(LocalDateTime.now());
                    contactRepository.save(contact);
                });
    }

    private ContactDto convertToContactDto(Contact contact) {
        ContactDto dto = new ContactDto();
        dto.setId(contact.getId());

        if (contact.getStatus() == ContactStatus.PENDING) {
            dto.setContactUserId(contact.getUser().getId());
            dto.setContactUsername(contact.getUser().getUsername());
            dto.setContactNickname(contact.getUser().getNickname());
            dto.setContactAvatar(contact.getUser().getAvatarUrl());
        } else {
            dto.setContactUserId(contact.getContactUser().getId());
            dto.setContactUsername(contact.getContactUser().getUsername());
            dto.setContactNickname(contact.getContactUser().getNickname());
            dto.setContactAvatar(contact.getContactUser().getAvatarUrl());
        }

        dto.setAlias(contact.getAlias());
        dto.setStatus(contact.getStatus());
        dto.setUnreadCount(contact.getUnreadCount());
        dto.setLastMessageTime(contact.getLastMessageTime());
        dto.setLastMessageContent(contact.getLastMessageContent());
        dto.setCreatedAt(contact.getCreatedAt());
        dto.setUpdatedAt(contact.getUpdatedAt());
        return dto;
    }
}
