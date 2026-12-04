package com.sid.gl.notification;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "notification")
public record NotificationProperties(
        Kafka kafka,
        Mail mail
) {
    public record Kafka(String topic) {}

    public record Mail(String from) {}
}
