package com.sid.gl.workflow.impl.activities;

import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.CreditStatus;
import com.sid.gl.entities.ValidationLevel;
import com.sid.gl.repositories.CreditApplicationRepository;
import com.sid.gl.workflow.inter.CreditApplicationActivities;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CreditApplicationActivitiesImpl implements CreditApplicationActivities {

    private final LevelValidationSupport support;
    private final CreditApplicationRepository repository;

    public CreditApplicationActivitiesImpl(
            LevelValidationSupport support,
            CreditApplicationRepository repository
    ) {
        this.support = support;
        this.repository = repository;
    }

    @Override
    @Transactional
    public void attachWorkflowId(String applicationId, String workflowId) {
        CreditApplication app = support.requireApplication(applicationId);
        app.setWorkflowId(workflowId);
        if (app.getSubmittedAt() == null) {
            app.setSubmittedAt(LocalDateTime.now());
        }
        repository.save(app);
    }

    @Override
    @Transactional
    public void updateStatus(String applicationId, CreditStatus status, String rejectionReason) {
        CreditApplication app = support.requireApplication(applicationId);
        app.setStatus(status);
        if (rejectionReason != null) {
            app.setRejectionReason(rejectionReason);
        }
        if (status == CreditStatus.ACCEPTED
                || status == CreditStatus.REJECTED
                || status == CreditStatus.REJECTED_KYC
                || status == CreditStatus.RELEASED) {
            app.setDecisionAt(LocalDateTime.now());
        }
        repository.save(app);
    }

    @Override
    @Transactional
    public void setCurrentValidationLevel(String applicationId, ValidationLevel level) {
        CreditApplication app = support.requireApplication(applicationId);
        app.setCurrentValidationLevel(level);
        repository.save(app);
    }
}
