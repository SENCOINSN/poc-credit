package com.sid.gl.service;

import com.sid.gl.dto.CreateCreditApplicationRequest;
import com.sid.gl.dto.CreditAppRequest;
import com.sid.gl.dto.CreditApplicationSummaryResponse;
import com.sid.gl.dto.StartWorkflowRequest;
import com.sid.gl.entities.Client;
import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.CreditStatus;
import com.sid.gl.entities.ValidationLevel;
import com.sid.gl.repositories.ClientRepository;
import com.sid.gl.repositories.CreditApplicationRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

/**
 * Création de demandes : brouillon (DRAFT) ou soumission (PENDING_KYC + workflow).
 */
@Service
public class CreditApplicationService {

    private final CreditApplicationRepository creditApplicationRepository;
    private final ClientRepository clientRepository;
    private final CreditReferenceGenerator referenceGenerator;
    private final CreditApplicationLookup lookup;
    private final LoanWorkflowService loanWorkflowService;
    private final String defaultKycEmail;
    private final String defaultAdvisorEmail;
    private final String defaultManagerEmail;

    public CreditApplicationService(
            CreditApplicationRepository creditApplicationRepository,
            ClientRepository clientRepository,
            CreditReferenceGenerator referenceGenerator,
            CreditApplicationLookup lookup,
            LoanWorkflowService loanWorkflowService,
            @Value("${workflow.default-kyc-email:kyc@bank.local}") String defaultKycEmail,
            @Value("${workflow.default-advisor-email:advisor@bank.local}") String defaultAdvisorEmail,
            @Value("${workflow.default-manager-email:manager@bank.local}") String defaultManagerEmail
    ) {
        this.creditApplicationRepository = creditApplicationRepository;
        this.clientRepository = clientRepository;
        this.referenceGenerator = referenceGenerator;
        this.lookup = lookup;
        this.loanWorkflowService = loanWorkflowService;
        this.defaultKycEmail = defaultKycEmail;
        this.defaultAdvisorEmail = defaultAdvisorEmail;
        this.defaultManagerEmail = defaultManagerEmail;
    }

    /** Brouillon : pas de workflow, status DRAFT. */
    @Transactional
    public CreditApplicationSummaryResponse createDraft(CreateCreditApplicationRequest request) {
        CreditApplication application = persistNew(request, CreditStatus.DRAFT, null);
        return CreditApplicationSummaryResponse.from(application);
    }

    /**
     * Soumission : crée la demande, démarre Temporal, status PENDING_KYC.
     * Visible immédiatement dans l'inbox KYC.
     */
    @Transactional
    public CreditApplicationSummaryResponse createAndSubmit(CreateCreditApplicationRequest request) {
        CreditApplication application = persistNew(request, CreditStatus.PENDING_KYC, ValidationLevel.KYC);
        application.setSubmittedAt(LocalDateTime.now());
        application = creditApplicationRepository.save(application);

        scheduleWorkflowStart(application.getReference(), request);
        return CreditApplicationSummaryResponse.from(application);
    }

    /**
     * Soumet un brouillon existant → démarre le workflow + PENDING_KYC.
     */
    @Transactional
    public CreditApplicationSummaryResponse submitDraft(
            String reference,
            CreateCreditApplicationRequest scoringHints
    ) {
        CreditApplication application = lookup.requireByReference(reference);
        if (application.getStatus() != CreditStatus.DRAFT) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Seuls les dossiers DRAFT peuvent être soumis (statut actuel: " + application.getStatus() + ")"
            );
        }
        if (application.getWorkflowId() != null && !application.getWorkflowId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Un workflow est déjà associé");
        }

        application.setStatus(CreditStatus.PENDING_KYC);
        application.setCurrentValidationLevel(ValidationLevel.KYC);
        application.setSubmittedAt(LocalDateTime.now());
        application = creditApplicationRepository.save(application);

        CreateCreditApplicationRequest hints = scoringHints != null
                ? scoringHints
                : new CreateCreditApplicationRequest(
                        application.getClient() != null ? application.getClient().getEmail() : null,
                        application.getCreditType(),
                        application.getAmount(),
                        application.getDurationMonths(),
                        application.getPurpose(),
                        application.getInterestRate(),
                        null, null, null, null, null, null, null, null, null
                );

        scheduleWorkflowStart(application.getReference(), hints);
        return CreditApplicationSummaryResponse.from(application);
    }

    /** Démarre Temporal après commit pour éviter un workflow orphelin si rollback. */
    private void scheduleWorkflowStart(String reference, CreateCreditApplicationRequest request) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            startWorkflowFor(reference, request);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                startWorkflowFor(reference, request);
            }
        });
    }

    private void startWorkflowFor(String reference, CreateCreditApplicationRequest request) {
        CreditApplication application = lookup.requireByReference(reference);
        CreditAppRequest creditAppRequest = toCreditAppRequest(application, request);
        loanWorkflowService.startWorkflow(reference, new StartWorkflowRequest(creditAppRequest));
    }

    private CreditApplication persistNew(
            CreateCreditApplicationRequest request,
            CreditStatus status,
            ValidationLevel level
    ) {
        validateCreateRequest(request);

        String email = request.clientEmail().trim();
        Client client = clientRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Client introuvable pour l'email: " + email
                ));

        assertNoOpenApplication(client);

        CreditApplication application = CreditApplication.builder()
                .reference(referenceGenerator.nextReference())
                .client(client)
                .creditType(request.creditType())
                .amount(request.amount())
                .durationMonths(request.durationMonths())
                .purpose(request.purpose())
                .interestRate(request.interestRate())
                .status(status)
                .currentValidationLevel(level)
                .build();

        return creditApplicationRepository.save(application);
    }

    private CreditAppRequest toCreditAppRequest(
            CreditApplication application,
            CreateCreditApplicationRequest request
    ) {
        Client client = application.getClient();
        String clientEmail = client != null && client.getEmail() != null
                ? client.getEmail()
                : request.clientEmail();
        String clientName = client != null
                ? ((client.getFirstName() != null ? client.getFirstName() : "")
                        + " "
                        + (client.getLastName() != null ? client.getLastName() : "")).trim()
                : clientEmail;

        return new CreditAppRequest(
                client != null ? client.getId() : null,
                clientEmail,
                clientName,
                firstNonBlank(request.kycEmail(), defaultKycEmail),
                firstNonBlank(request.advisorEmail(), defaultAdvisorEmail),
                firstNonBlank(request.managerEmail(), defaultManagerEmail),
                request.monthlyIncome() != null ? request.monthlyIncome() : BigDecimal.ZERO,
                request.monthlyDebt() != null ? request.monthlyDebt() : BigDecimal.ZERO,
                request.employmentSeniorityMonths() != null ? request.employmentSeniorityMonths() : 0,
                request.age() != null ? request.age() : 0,
                Boolean.TRUE.equals(request.existingClient()),
                Boolean.TRUE.equals(request.guarantor())
        );
    }

    /**
     * Une seule demande ouverte par client : tant qu'elle n'est pas terminée
     * (rejetée / annulée / fonds débloqués), interdiction d'en créer une autre.
     */
    private void assertNoOpenApplication(Client client) {
        var open = creditApplicationRepository.findByClientIdAndStatusNotInOrderByCreatedAtDesc(
                client.getId(),
                CreditStatus.TERMINAL
        );
        if (!open.isEmpty()) {
            CreditApplication existing = open.get(0);
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Une demande est déjà en cours ("
                            + existing.getReference()
                            + ", statut: "
                            + existing.getStatus()
                            + "). Impossible d'en créer une autre tant qu'elle n'est pas terminée."
            );
        }
    }

    private void validateCreateRequest(CreateCreditApplicationRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Corps de requête requis");
        }
        if (request.clientEmail() == null || request.clientEmail().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "clientEmail requis");
        }
        if (request.creditType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "creditType requis");
        }
        if (request.amount() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "amount requis");
        }
        if (request.durationMonths() == null || request.durationMonths() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "durationMonths invalide");
        }
    }

    private static String firstNonBlank(String value, String fallback) {
        return value != null && !value.isBlank() ? value.trim() : fallback;
    }
}
