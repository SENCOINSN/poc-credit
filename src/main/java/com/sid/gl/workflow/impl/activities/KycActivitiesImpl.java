package com.sid.gl.workflow.impl.activities;

import com.sid.gl.dto.ValidationSignal;
import com.sid.gl.entities.CreditStatus;
import com.sid.gl.entities.ValidationDecision;
import com.sid.gl.entities.ValidationLevel;
import com.sid.gl.repositories.CreditApplicationRepository;
import com.sid.gl.workflow.inter.KycActivities;
import com.sid.gl.workflow.inter.NotificationActivities;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class KycActivitiesImpl implements KycActivities {

    private final LevelValidationSupport support;
    private final CreditApplicationRepository repository;
    private final NotificationActivities notificationActivities;

    public KycActivitiesImpl(
            LevelValidationSupport support,
            CreditApplicationRepository repository,
            NotificationActivities notificationActivities
    ) {
        this.support = support;
        this.repository = repository;
        this.notificationActivities = notificationActivities;
    }

    @Override
    public void notifyKycReview(String applicationId, String kycEmail) {
        notificationActivities.notifyProfile(
                kycEmail,
                "Dossier crédit à contrôler (KYC)",
                "Une demande de crédit (" + applicationId + ") est en attente de vérification KYC.",
                applicationId
        );
    }

    @Override
    @Transactional
    public void recordKycDecision(ValidationSignal signal) {
        ValidationLevel next = signal.decision() == ValidationDecision.APPROVED
                ? ValidationLevel.ADVISOR
                : ValidationLevel.KYC;

        support.upsertDecision(signal.applicationId(), ValidationLevel.KYC, signal, next);

        var app = support.requireApplication(signal.applicationId());
        switch (signal.decision()) {
            case APPROVED -> app.setStatus(CreditStatus.ACCEPTED_KYC);
            case REJECTED -> {
                app.setStatus(CreditStatus.REJECTED_KYC);
                app.setRejectionReason(signal.comment());
                app.setCurrentValidationLevel(null);
            }
            case REQUEST_INFO -> app.setStatus(CreditStatus.PENDING_ADDITIONAL_INFORMATION);
            case PENDING -> app.setStatus(CreditStatus.UNDER_REVIEW);
        }
        repository.save(app);
    }

    @Override
    public void notifyClientAdditionalInfo(String applicationId, String clientEmail, String comment) {
        notificationActivities.notifyProfile(
                clientEmail,
                "Complément de dossier requis",
                "Des pièces complémentaires sont demandées pour votre dossier "
                        + applicationId + ". Détail: " + (comment != null ? comment : ""),
                applicationId
        );
    }
}
