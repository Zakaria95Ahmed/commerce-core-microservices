package com.ecommerce.notification.web;

import com.ecommerce.notification.application.NotificationService;
import com.ecommerce.notification.application.NotificationSseBroker;
import com.ecommerce.notification.web.dto.NotificationDtos.NotificationLogResponse;
import com.ecommerce.notification.web.dto.NotificationDtos.NotificationPageResponse;
import com.ecommerce.notification.web.dto.NotificationDtos.SendTestNotificationRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/admin/notifications")
public class NotificationAdminController {

    private final NotificationService notificationService;
    private final NotificationSseBroker sseBroker;

    @Autowired
    public NotificationAdminController(
            NotificationService notificationService,
            NotificationSseBroker sseBroker
    ) {
        this.notificationService = notificationService;
        this.sseBroker = sseBroker;
    }

    public NotificationAdminController(NotificationService notificationService) {
        this(notificationService, new NotificationSseBroker());
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('order:read', 'audit:read')")
    public NotificationPageResponse listLogs(
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "30") int size
    ) {
        return notificationService.listLogs(page, size);
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @PreAuthorize("hasAnyAuthority('order:read', 'audit:read')")
    public SseEmitter streamNotifications() {
        return sseBroker.subscribe();
    }

    @PostMapping("/test")
    @PreAuthorize("hasAuthority('settings:manage')")
    public ResponseEntity<NotificationLogResponse> sendTest(@Valid @RequestBody SendTestNotificationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(notificationService.sendTest(request));
    }
}