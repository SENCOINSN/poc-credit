package com.sid.gl.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/**
 * Publie un événement de notification mail sur Kafka.
 */
@Service
public class MailNotificationPublisher {

    private static final Logger log = LoggerFactory.getLogger(MailNotificationPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final NotificationProperties properties;

    @SuppressWarnings({"rawtypes", "unchecked"})
    public MailNotificationPublisher(
            KafkaTemplate kafkaTemplate,
            NotificationProperties properties
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    public void publish(MailNotificationEvent event) {
        String topic = properties.kafka().topic();
        String key = event.creditApplicationId() != null
                ? event.creditApplicationId().toString()
                : event.eventId();

        kafkaTemplate.send(topic, key, event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Échec publication notification mail topic={} key={}", topic, key, ex);
                    } else {
                        log.info(
                                "Notification mail publiée topic={} partition={} offset={} to={}",
                                topic,
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset(),
                                event.to()
                        );
                    }
                });
    }

    public void publishMail(String to, String subject, String body, Long creditApplicationId) {
        publish(MailNotificationEvent.of(to, subject, body, creditApplicationId));
    }
}
