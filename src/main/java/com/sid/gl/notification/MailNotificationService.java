package com.sid.gl.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * Envoie concrètement l'e-mail à partir d'un événement Kafka.
 */
@Service
public class MailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(MailNotificationService.class);

    private final JavaMailSender mailSender;
    private final NotificationProperties properties;

    public MailNotificationService(JavaMailSender mailSender, NotificationProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    public void send(MailNotificationEvent event) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(properties.mail().from());
        message.setTo(event.to());
        message.setSubject(event.subject());
        message.setText(event.body());

        mailSender.send(message);
        log.info(
                "E-mail envoyé to={} subject={} creditApplicationId={}",
                event.to(),
                event.subject(),
                event.creditApplicationId()
        );
    }
}
