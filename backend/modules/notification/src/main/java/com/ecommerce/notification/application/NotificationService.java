package com.ecommerce.notification.application;

import com.ecommerce.notification.api.NotificationDispatcher;
import com.ecommerce.notification.domain.entity.NotificationInboxEvent;
import com.ecommerce.notification.domain.entity.NotificationLog;
import com.ecommerce.notification.domain.model.NotificationChannel;
import com.ecommerce.notification.infrastructure.persistence.NotificationInboxRepository;
import com.ecommerce.notification.infrastructure.persistence.NotificationLogRepository;
import com.ecommerce.notification.web.dto.NotificationDtos.NotificationLogResponse;
import com.ecommerce.notification.web.dto.NotificationDtos.NotificationPageResponse;
import com.ecommerce.notification.web.dto.NotificationDtos.SendTestNotificationRequest;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class NotificationService implements NotificationDispatcher {

    private final NotificationLogRepository repository;
    private final NotificationInboxRepository inboxRepository;
    private final ObjectProvider<NotificationSseBroker> sseBrokerProvider;
    private final NotificationMapper notificationMapper;

    @Autowired
    public NotificationService(
            NotificationLogRepository repository,
            NotificationInboxRepository inboxRepository,
            ObjectProvider<NotificationSseBroker> sseBrokerProvider,
            ObjectProvider<NotificationMapper> notificationMapperProvider
    ) {
        this.repository = repository;
        this.inboxRepository = inboxRepository;
        this.sseBrokerProvider = sseBrokerProvider;
        NotificationMapper injected = notificationMapperProvider == null ? null : notificationMapperProvider.getIfAvailable();
        this.notificationMapper = injected != null ? injected : Mappers.getMapper(NotificationMapper.class);
    }

    public NotificationService(
            NotificationLogRepository repository,
            NotificationInboxRepository inboxRepository,
            ObjectProvider<NotificationSseBroker> sseBrokerProvider
    ) {
        this(repository, inboxRepository, sseBrokerProvider, null);
    }

    public NotificationService(
            NotificationLogRepository repository,
            NotificationInboxRepository inboxRepository
    ) {
        this(repository, inboxRepository, null);
    }

    public NotificationService(NotificationLogRepository repository) {
        this(repository, null, null);
    }

    @Override
    @Transactional
    public void dispatch(String channel, String recipient, String subject, String body, String templateCode, String referenceId) {
        NotificationChannel ch = NotificationChannel.valueOf(channel.trim().toUpperCase(Locale.ROOT));
        NotificationLog saved = repository.save(
                NotificationLog.recordSent(ch, recipient, subject, body, templateCode, referenceId, Instant.now())
        );
        broadcastAfterCommit(toResponse(saved));
    }

    @Override
    @Transactional
    public boolean dispatchIdempotent(
            UUID eventId,
            String eventType,
            String channel,
            String recipient,
            String subject,
            String body,
            String templateCode,
            String referenceId
    ) {
        if (inboxRepository != null && eventId != null) {
            if (inboxRepository.existsById(eventId)) {
                return false;
            }
            inboxRepository.save(NotificationInboxEvent.record(eventId, eventType, Instant.now()));
        }
        dispatch(channel, recipient, subject, body, templateCode, referenceId);
        return true;
    }

    @Transactional(readOnly = true)
    public NotificationPageResponse listLogs(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<NotificationLog> result = repository.findAllByOrderByCreatedAtDesc(PageRequest.of(safePage, safeSize));
        var items = result.getContent().stream().map(this::toResponse).toList();
        return new NotificationPageResponse(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public NotificationLogResponse sendTest(SendTestNotificationRequest req) {
        NotificationLog saved = repository.save(NotificationLog.recordSent(
                req.channel(), req.recipient(), req.subject(), req.body(), "ADMIN_TEST", null, Instant.now()
        ));
        NotificationLogResponse response = toResponse(saved);
        broadcastAfterCommit(response);
        return response;
    }

    private void broadcastAfterCommit(NotificationLogResponse payload) {
        if (sseBrokerProvider == null) {
            return;
        }
        NotificationSseBroker broker = sseBrokerProvider.getIfAvailable();
        if (broker == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    broker.publish(payload);
                }
            });
        } else {
            broker.publish(payload);
        }
    }

    private NotificationLogResponse toResponse(NotificationLog n) {
        return notificationMapper.toResponse(n);
    }
}