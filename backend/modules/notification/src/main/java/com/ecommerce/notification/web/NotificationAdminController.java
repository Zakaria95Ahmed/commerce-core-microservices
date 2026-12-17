package com.ecommerce.notification.web;

import com.ecommerce.notification.application.NotificationService;
import com.ecommerce.notification.web.dto.NotificationDtos.NotificationLogResponse;
import com.ecommerce.notification.web.dto.NotificationDtos.NotificationPageResponse;
import com.ecommerce.notification.web.dto.NotificationDtos.SendTestNotificationRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/notifications")
public class NotificationAdminController {

    private final NotificationService notificationService;

    public NotificationAdminController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('order:read', 'audit:read')")
    public NotificationPageResponse listLogs(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "30") int size
    ) {
        return notificationService.listLogs(page, size);
    }

    @PostMapping("/test")
    @PreAuthorize("hasAuthority('settings:manage')")
    public ResponseEntity<NotificationLogResponse> sendTest(@Valid @RequestBody SendTestNotificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notificationService.sendTest(request));
    }
}