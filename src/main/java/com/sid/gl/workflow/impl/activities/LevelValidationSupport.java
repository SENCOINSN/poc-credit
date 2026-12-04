package com.sid.gl.workflow.impl.activities;

import com.sid.gl.dto.ValidationSignal;
import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.LevelValidation;
import com.sid.gl.entities.ValidationDecision;
import com.sid.gl.entities.ValidationLevel;
import com.sid.gl.repositories.CreditApplicationRepository;
import com.sid.gl.repositories.LevelValidationRepository;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class LevelValidationSupport {

    private final CreditApplicationRepository creditApplicationRepository;
    private final LevelValidationRepository levelValidationRepository;

    public LevelValidationSupport(
            CreditApplicationRepository creditApplicationRepository,
            LevelValidationRepository levelValidationRepository
    ) {
        this.creditApplicationRepository = creditApplicationRepository;
        this.levelValidationRepository = levelValidationRepository;
    }

    /**
     * @param reference référence métier (ex. CR-2026-000001), pas l'id Long
     */
    public CreditApplication requireApplication(String reference) {
        return creditApplicationRepository.findByReference(reference)
                .orElseThrow(() -> new IllegalArgumentException("CreditApplication introuvable: " + reference));
    }

    @Transactional
    public LevelValidation upsertDecision(
            String reference,
            ValidationLevel level,
            ValidationSignal signal,
            ValidationLevel nextLevel
    ) {
        CreditApplication application = requireApplication(reference);
        LevelValidation validation = levelValidationRepository
                .findByCreditApplicationIdAndLevel(application.getId(), level)
                .orElseGet(() -> LevelValidation.builder()
                        .creditApplication(application)
                        .level(level)
                        .decision(ValidationDecision.PENDING)
                        .build());

        validation.setDecision(signal.decision());
        validation.setValidatorUserId(signal.validatorUserId());
        validation.setValidatorName(signal.validatorName());
        validation.setComment(signal.comment());
        if (signal.decision() != ValidationDecision.PENDING) {
            validation.setDecidedAt(LocalDateTime.now());
        }

        application.setCurrentValidationLevel(nextLevel);
        levelValidationRepository.save(validation);
        creditApplicationRepository.save(application);
        return validation;
    }
}
