package com.sid.gl.service;

import com.sid.gl.entities.CreditApplication;
import com.sid.gl.repositories.CreditApplicationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Résolution d'une demande par sa référence métier (clé API).
 */
@Component
public class CreditApplicationLookup {

    private final CreditApplicationRepository creditApplicationRepository;

    public CreditApplicationLookup(CreditApplicationRepository creditApplicationRepository) {
        this.creditApplicationRepository = creditApplicationRepository;
    }

    public CreditApplication requireByReference(String reference) {
        if (reference == null || reference.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "reference requise");
        }
        return creditApplicationRepository.findByReference(reference.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande introuvable: " + reference
                ));
    }

    public CreditApplication requireByReferenceWithDetails(String reference) {
        if (reference == null || reference.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "reference requise");
        }
        return creditApplicationRepository.findByReferenceWithClientAndDocuments(reference.trim())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande introuvable: " + reference
                ));
    }
}
