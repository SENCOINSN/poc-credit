package com.sid.gl.workflow.impl.activities;

import com.sid.gl.dto.ValidationSignal;
import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.CreditStatus;
import com.sid.gl.entities.ValidationDecision;
import com.sid.gl.entities.ValidationLevel;
import com.sid.gl.repositories.CreditApplicationRepository;
import com.sid.gl.workflow.inter.DecisionActivities;
import com.sid.gl.workflow.inter.NotificationActivities;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DecisionActivitiesImpl implements DecisionActivities {

    private final LevelValidationSupport support;
    private final CreditApplicationRepository repository;
    private final NotificationActivities notificationActivities;

    public DecisionActivitiesImpl(
            LevelValidationSupport support,
            CreditApplicationRepository repository,
            NotificationActivities notificationActivities
    ) {
        this.support = support;
        this.repository = repository;
        this.notificationActivities = notificationActivities;
    }

    @Override
    public void notifyManagerDecision(String applicationId, String managerEmail) {
        notificationActivities.notifyProfile(
                managerEmail,
                "Décision manager requise — dossier " + applicationId,
                "Le dossier " + applicationId + " est en attente de votre décision.",
                applicationId
        );
    }

    @Override
    @Transactional
    public void recordManagerDecision(ValidationSignal signal) {
        support.upsertDecision(signal.applicationId(), ValidationLevel.MANAGER, signal, null);

        CreditApplication app = support.requireApplication(signal.applicationId());
        if (signal.decision() == ValidationDecision.APPROVED) {
            app.setStatus(CreditStatus.ACCEPTED);
            app.setCurrentValidationLevel(null);
        } else if (signal.decision() == ValidationDecision.REJECTED) {
            app.setStatus(CreditStatus.REJECTED);
            app.setRejectionReason(signal.comment());
            app.setCurrentValidationLevel(null);
        }
        repository.save(app);
    }
}
