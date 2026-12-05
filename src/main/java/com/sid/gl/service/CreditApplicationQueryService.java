package com.sid.gl.service;

import com.sid.gl.dto.CreditApplicationSummaryResponse;
import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.CreditStatus;
import com.sid.gl.entities.ValidationLevel;
import com.sid.gl.repositories.CreditApplicationRepository;
import com.sid.gl.security.ConnectedUserProvider;
import com.sid.gl.security.SecurityRoles;
import com.sid.gl.security.SecurityUtils;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Liste des demandes de crédit selon le profil connecté.
 * CLIENT → uniquement ses dossiers (email JWT = email client).
 */
@Service
public class CreditApplicationQueryService {

    private final CreditApplicationRepository creditApplicationRepository;
    private final CreditApplicationLookup lookup;
    private final ConnectedUserProvider connectedUserProvider;

    public CreditApplicationQueryService(
            CreditApplicationRepository creditApplicationRepository,
            CreditApplicationLookup lookup,
            ConnectedUserProvider connectedUserProvider
    ) {
        this.creditApplicationRepository = creditApplicationRepository;
        this.lookup = lookup;
        this.connectedUserProvider = connectedUserProvider;
    }

    @Transactional(readOnly = true)
    public List<CreditApplicationSummaryResponse> listForCurrentUser() {
        if (SecurityUtils.hasRole(SecurityRoles.MANAGER)) {
            return map(creditApplicationRepository.findInboxByLevelOrStatuses(
                    ValidationLevel.MANAGER,
                    List.of(CreditStatus.AWAITING_DECISION, CreditStatus.ACCEPTED, CreditStatus.CONTRACTED)
            ));
        }
        if (SecurityUtils.hasRole(SecurityRoles.ADVISOR)) {
            return map(creditApplicationRepository.findInboxByLevelOrStatuses(
                    ValidationLevel.ADVISOR,
                    List.of(CreditStatus.ACCEPTED_KYC, CreditStatus.AWAITING_DECISION)
            ));
        }
        if (SecurityUtils.hasRole(SecurityRoles.KYC)) {
            return map(creditApplicationRepository.findInboxByLevelOrStatuses(
                    ValidationLevel.KYC,
                    List.of(
                            CreditStatus.PENDING_KYC,
                            CreditStatus.SUBMITTED,
                            CreditStatus.UNDER_REVIEW,
                            CreditStatus.PENDING_ADDITIONAL_INFORMATION
                    )
            ));
        }

        if (SecurityUtils.hasRole(SecurityRoles.ADMIN)) {
            return map(creditApplicationRepository.findAllForAdmin());
        }
        if (SecurityUtils.hasRole(SecurityRoles.CLIENT)) {
            return listMine();
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Aucun profil métier reconnu");
    }

    @Transactional(readOnly = true)
    public List<CreditApplicationSummaryResponse> listMine() {
        String email = connectedUserProvider.current()
                .map(u -> u.email())
                .filter(e -> e != null && !e.isBlank())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Email utilisateur manquant dans le token JWT"
                ));
        return map(creditApplicationRepository.findAllByClientEmailWithDocuments(email));
    }

    @Transactional(readOnly = true)
    public CreditApplicationSummaryResponse getByReference(String reference) {
        CreditApplication application = lookup.requireByReferenceWithDetails(reference);

        if (SecurityUtils.isClientOnly()) {
            String email = connectedUserProvider.current().map(u -> u.email()).orElse(null);
            if (email == null || application.getClient() == null
                    || application.getClient().getEmail() == null
                    || !email.equalsIgnoreCase(application.getClient().getEmail())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé à cette demande");
            }
        }
        return CreditApplicationSummaryResponse.from(application);
    }

    private List<CreditApplicationSummaryResponse> map(List<CreditApplication> apps) {
        return apps.stream().map(CreditApplicationSummaryResponse::from).toList();
    }
}
