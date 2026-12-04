package com.sid.gl.workflow.impl.activities;

import com.sid.gl.notification.MailNotificationPublisher;
import com.sid.gl.repositories.CreditApplicationRepository;
import com.sid.gl.workflow.inter.NotificationActivities;
import org.springframework.stereotype.Component;

@Component
public class NotificationActivitiesImpl implements NotificationActivities {

    private final MailNotificationPublisher publisher;
    private final CreditApplicationRepository creditApplicationRepository;

    public NotificationActivitiesImpl(
            MailNotificationPublisher publisher,
            CreditApplicationRepository creditApplicationRepository
    ) {
        this.publisher = publisher;
        this.creditApplicationRepository = creditApplicationRepository;
    }

    @Override
    public void notifyProfile(String to, String subject, String body, String reference) {
        if (to == null || to.isBlank()) {
            return;
        }
        Long id = null;
        if (reference != null && !reference.isBlank()) {
            id = creditApplicationRepository.findByReference(reference)
                    .map(app -> app.getId())
                    .orElse(null);
        }
        publisher.publishMail(to, subject, body, id);
    }
}
