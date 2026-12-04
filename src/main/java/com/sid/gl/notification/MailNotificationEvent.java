package com.sid.gl.notification;

import java.time.Instant;
import java.util.Map;

/**
 * Événement Kafka déclenchant l'envoi d'un e-mail de notification.
 */
public record MailNotificationEvent(
        String eventId,
        String to,
        String subject,
        String body,
        String template,
        Map<String, Object> variables,
        Long creditApplicationId,
        Instant createdAt
) {
    public static MailNotificationEvent of(
            String to,
            String subject,
            String body,
            Long creditApplicationId
    ) {
        return new MailNotificationEvent(
                java.util.UUID.randomUUID().toString(),
                to,
                subject,
                body,
                null,
                Map.of(),
                creditApplicationId,
                Instant.now()
        );
    }
}
