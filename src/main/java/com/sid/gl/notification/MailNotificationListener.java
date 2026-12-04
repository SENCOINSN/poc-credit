package com.sid.gl.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consomme les événements Kafka de notification et déclenche l'envoi mail.
 */
@Component
public class MailNotificationListener {

    private static final Logger log = LoggerFactory.getLogger(MailNotificationListener.class);

    private final MailNotificationService mailNotificationService;

    public MailNotificationListener(MailNotificationService mailNotificationService) {
        this.mailNotificationService = mailNotificationService;
    }

    @KafkaListener(
            topics = "${notification.kafka.topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onMailNotification(MailNotificationEvent event) {
        log.debug("Réception notification mail eventId={} to={}", event.eventId(), event.to());
        mailNotificationService.send(event);
    }
}
