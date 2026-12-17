package com.ecommerce.platform.integration;

import com.ecommerce.audit.api.AuditRecorder;
import com.ecommerce.catalog.api.CatalogHardDeleteHook;
import com.ecommerce.identity.api.IdentityNotificationPort;
import com.ecommerce.media.api.MediaCleanupFacade;
import com.ecommerce.notification.api.NotificationDispatcher;
import com.ecommerce.ordering.api.OrderHardDeleteHook;
import com.ecommerce.sharedsecurity.AuthenticatedUser;
import org.springframework.stereotype.Component;

@Component
public class PlatformSecurityHooksAdapter
        implements IdentityNotificationPort, CatalogHardDeleteHook, OrderHardDeleteHook {

    private final NotificationDispatcher notificationDispatcher;
    private final MediaCleanupFacade mediaCleanupFacade;
    private final AuditRecorder auditRecorder;

    public PlatformSecurityHooksAdapter(
            NotificationDispatcher notificationDispatcher,
            MediaCleanupFacade mediaCleanupFacade,
            AuditRecorder auditRecorder
    ) {
        this.notificationDispatcher = notificationDispatcher;
        this.mediaCleanupFacade = mediaCleanupFacade;
        this.auditRecorder = auditRecorder;
    }

    @Override
    public void notifyPasswordResetRequested(String recipientEmail, String fullName, String rawResetToken, String locale) {
        boolean isEn = "en".equalsIgnoreCase(locale);
        String subject = isEn
                ? "Password Reset Request"
                : "طلب إعادة تعيين كلمة المرور";
        String body = isEn
                ? "Hello " + fullName + ", use this one-time token (valid for 30 minutes) to reset your password: " + rawResetToken
                : "مرحبًا " + fullName + "، استخدم رمز إعادة التعيين التالي لمرة واحدة (صالح لمدة 30 دقيقة): " + rawResetToken;

        notificationDispatcher.dispatch(
                "EMAIL",
                recipientEmail,
                subject,
                body,
                "PASSWORD_RESET",
                recipientEmail
        );
    }

    @Override
    public void onHardDeleted(String entityType, String entityId, String displayName, String mediaUrlToClean) {
        if (mediaUrlToClean != null && !mediaUrlToClean.isBlank()) {
            mediaCleanupFacade.releaseAndDeleteIfUnusedByUrl(mediaUrlToClean);
        }
        var actor = AuthenticatedUser.current();
        auditRecorder.record(
                actor.map(AuthenticatedUser::userId).orElse(null),
                actor.map(AuthenticatedUser::username).orElse("superadmin"),
                "HARD_DELETE_" + entityType,
                entityType,
                entityId,
                "Permanently deleted " + entityType + " '" + displayName + "' (ID: " + entityId + ")",
                null
        );
    }

    @Override
    public void onOrderHardDeleted(String orderId, String orderNumber) {
        var actor = AuthenticatedUser.current();
        auditRecorder.record(
                actor.map(AuthenticatedUser::userId).orElse(null),
                actor.map(AuthenticatedUser::username).orElse("superadmin"),
                "HARD_DELETE_ORDER",
                "ORDER",
                orderId,
                "Permanently deleted order " + orderNumber + " (ID: " + orderId + ")",
                null
        );
    }
}