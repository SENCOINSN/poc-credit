package com.sid.gl.workflow.impl.activities;

import com.sid.gl.entities.ContractStatus;
import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.CreditStatus;
import com.sid.gl.repositories.ContractRepository;
import com.sid.gl.repositories.CreditApplicationRepository;
import com.sid.gl.workflow.inter.DisbursementActivities;
import com.sid.gl.workflow.inter.NotificationActivities;
import java.time.LocalDate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DisbursementActivitiesImpl implements DisbursementActivities {

    private final LevelValidationSupport support;
    private final CreditApplicationRepository creditApplicationRepository;
    private final ContractRepository contractRepository;
    private final NotificationActivities notificationActivities;

    public DisbursementActivitiesImpl(
            LevelValidationSupport support,
            CreditApplicationRepository creditApplicationRepository,
            ContractRepository contractRepository,
            NotificationActivities notificationActivities
    ) {
        this.support = support;
        this.creditApplicationRepository = creditApplicationRepository;
        this.contractRepository = contractRepository;
        this.notificationActivities = notificationActivities;
    }

    @Override
    public void notifyAndDisburseFunds(String applicationId, String clientEmail) {
        notificationActivities.notifyProfile(
                clientEmail,
                "Déblocage des fonds",
                "Les fonds de votre dossier " + applicationId + " sont en cours de déblocage.",
                applicationId
        );
    }

    @Override
    @Transactional
    public void markReleased(String applicationId) {
        CreditApplication app = support.requireApplication(applicationId);
        app.setStatus(CreditStatus.RELEASED);
        contractRepository.findByCreditApplicationId(app.getId()).ifPresent(contract -> {
            contract.setStatus(ContractStatus.ACTIVE);
            if (contract.getEffectiveDate() == null) {
                contract.setEffectiveDate(LocalDate.now());
            }
            contractRepository.save(contract);
        });
        creditApplicationRepository.save(app);
    }
}
