package com.lawyus.chatweb.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.lawyus.chatweb.dto.ApiResponse;
import com.lawyus.chatweb.dto.ContactDto;
import com.lawyus.chatweb.dto.auth.AuthResponse;
import com.lawyus.chatweb.service.IContactService;

@RestController
@RequestMapping("/api/chat/contacts")
public class ContactController {

    private final IContactService contactService;

    public ContactController(IContactService contactService) {
        this.contactService = contactService;
    }

    @GetMapping
    public ApiResponse<List<ContactDto>> getContacts() {
        List<ContactDto> contacts = contactService.getContactsForCurrentUser();
        return ApiResponse.success(contacts);
    }

    @GetMapping("/pending")
    public ApiResponse<List<ContactDto>> getPendingContactRequests() {
        List<ContactDto> pendingRequests = contactService.getPendingContactRequestsForCurrentUser();
        return ApiResponse.success(pendingRequests);
    }

    @GetMapping("/pending/count")
    public ApiResponse<Long> getPendingRequestCount() {
        Long count = contactService.getPendingRequestCountForCurrentUser();
        return ApiResponse.success(count);
    }

    @GetMapping("/search")
    public ApiResponse<List<AuthResponse.UserInfo>> searchUsers(@RequestParam String keyword) {
        List<AuthResponse.UserInfo> users = contactService.searchUsersAsUserInfo(keyword);
        return ApiResponse.success(users);
    }

    @PostMapping
    public ApiResponse<ContactDto> addContact(
            @RequestParam Long contactUserId,
            @RequestParam(required = false) String alias) {
        ContactDto contact = contactService.addContactForCurrentUser(contactUserId, alias);
        return ApiResponse.success("联系人请求已发送", contact);
    }

    @PostMapping("/{contactUserId}/confirm")
    public ApiResponse<ContactDto> confirmContact(@PathVariable Long contactUserId) {
        ContactDto contact = contactService.confirmContactForCurrentUser(contactUserId);
        return ApiResponse.success("联系人已添加", contact);
    }

    @PostMapping("/{contactUserId}/reject")
    public ApiResponse<Void> rejectContact(@PathVariable Long contactUserId) {
        contactService.rejectContactForCurrentUser(contactUserId);
        return ApiResponse.success("已拒绝联系人请求", null);
    }

    @DeleteMapping("/{contactUserId}")
    public ApiResponse<Void> deleteContact(@PathVariable Long contactUserId) {
        contactService.deleteContactForCurrentUser(contactUserId);
        return ApiResponse.success("联系人已删除", null);
    }
}
