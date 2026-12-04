package com.sid.gl.workflow.impl.activities;

import com.sid.gl.entities.Contract;
import com.sid.gl.entities.ContractStatus;
import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.CreditStatus;
import com.sid.gl.repositories.ContractRepository;
import com.sid.gl.repositories.CreditApplicationRepository;
import com.sid.gl.service.ContractService;
import com.sid.gl.workflow.inter.NotificationActivities;
import com.sid.gl.workflow.inter.SignatureActivities;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SignatureActivitiesImpl implements SignatureActivities {

    private final LevelValidationSupport support;
    private final CreditApplicationRepository creditApplicationRepository;
    private final ContractRepository contractRepository;
    private final ContractService contractService;
    private final NotificationActivities notificationActivities;

    public SignatureActivitiesImpl(
            LevelValidationSupport support,
            CreditApplicationRepository creditApplicationRepository,
            ContractRepository contractRepository,
            ContractService contractService,
            NotificationActivities notificationActivities
    ) {
        this.support = support;
        this.creditApplicationRepository = creditApplicationRepository;
        this.contractRepository = contractRepository;
        this.contractService = contractService;
        this.notificationActivities = notificationActivities;
    }

    @Override
    public void notifyClientForSignature(String applicationId, String clientEmail) {
        notificationActivities.notifyProfile(
                clientEmail,
                "Signature du contrat de prêt",
                "Votre demande " + applicationId
                        + " est acceptée. Prévisualisez puis signez le contrat PDF sur la plateforme "
                        + "pour déclencher le déblocage des fonds.",
                applicationId
        );
    }

    @Override
    @Transactional
    public void createContractDocSignature(String applicationId) {
        // Génère l'entité contrat + PDF (MinIO si disponible)
        contractService.ensureContractWithPdf(applicationId);
    }

    @Override
    @Transactional
    public void markContracted(String applicationId) {
        CreditApplication app = support.requireApplication(applicationId);
        app.setStatus(CreditStatus.CONTRACTED);
        contractRepository.findByCreditApplicationId(app.getId()).ifPresent(contract -> {
            contract.setStatus(ContractStatus.SIGNED);
            contract.setSignedAt(LocalDateTime.now());
            contractRepository.save(contract);
        });
        creditApplicationRepository.save(app);
    }
}
