package com.sid.gl.workflow.impl.activities;

import com.sid.gl.dto.ValidationSignal;
import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.CreditStatus;
import com.sid.gl.entities.ValidationDecision;
import com.sid.gl.entities.ValidationLevel;
import com.sid.gl.repositories.CreditApplicationRepository;
import com.sid.gl.workflow.inter.NotificationActivities;
import com.sid.gl.workflow.inter.ScoringActivities;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ScoringActivitiesImpl implements ScoringActivities {

    private final LevelValidationSupport support;
    private final CreditApplicationRepository repository;
    private final NotificationActivities notificationActivities;

    public ScoringActivitiesImpl(
            LevelValidationSupport support,
            CreditApplicationRepository repository,
            NotificationActivities notificationActivities
    ) {
        this.support = support;
        this.repository = repository;
        this.notificationActivities = notificationActivities;
    }

    @Override
    public void notifyAdvisorReview(String applicationId, String advisorEmail) {
        notificationActivities.notifyProfile(
                advisorEmail,
                "Revue Advisor requise — dossier " + applicationId,
                "Le dossier " + applicationId
                        + " a passé le KYC. Merci de calculer le score et de statuer (accepter / rejeter).",
                applicationId
        );
    }

    @Override
    @Transactional
    public void recordAdvisorDecision(ValidationSignal signal) {
        if (signal == null || signal.applicationId() == null || signal.applicationId().isBlank()) {
            throw new IllegalArgumentException("applicationId requis pour recordAdvisorDecision");
        }
        if (signal.decision() == null
                || (signal.decision() != ValidationDecision.APPROVED
                && signal.decision() != ValidationDecision.REJECTED)) {
            throw new IllegalArgumentException("L'Advisor doit APPROVED ou REJECTED");
        }
        if (signal.decision() == ValidationDecision.REJECTED
                && (signal.comment() == null || signal.comment().isBlank())) {
            throw new IllegalArgumentException("Motif de rejet obligatoire pour l'Advisor");
        }

        ValidationLevel next = signal.decision() == ValidationDecision.REJECTED
                ? null
                : ValidationLevel.MANAGER;

        support.upsertDecision(signal.applicationId(), ValidationLevel.ADVISOR, signal, next);

        CreditApplication app = support.requireApplication(signal.applicationId());
        if (signal.score() != null) {
            app.setScore(signal.score());
        }
        if (signal.decision() == ValidationDecision.REJECTED) {
            app.setStatus(CreditStatus.REJECTED);
            app.setRejectionReason(signal.comment());
            app.setCurrentValidationLevel(null);
        } else {
            app.setStatus(CreditStatus.AWAITING_DECISION);
            app.setCurrentValidationLevel(ValidationLevel.MANAGER);
        }
        repository.save(app);
    }
}
