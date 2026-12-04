package com.sid.gl.controller;

import com.sid.gl.LoanApiPath;
import com.sid.gl.dto.CreateCreditApplicationRequest;
import com.sid.gl.dto.CreditApplicationSummaryResponse;
import com.sid.gl.service.CreditApplicationQueryService;
import com.sid.gl.service.CreditApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping
@Tag(name = "Credit Applications", description = "Création / liste des demandes (clé API = reference métier)")
public class CreditApplicationController {

    private final CreditApplicationQueryService queryService;
    private final CreditApplicationService creditApplicationService;

    public CreditApplicationController(
            CreditApplicationQueryService queryService,
            CreditApplicationService creditApplicationService
    ) {
        this.queryService = queryService;
        this.creditApplicationService = creditApplicationService;
    }

    @Operation(
            summary = "Soumettre une demande de crédit",
            description = "Crée la demande, démarre le workflow Temporal et passe en PENDING_KYC (visible KYC)."
    )
    @PostMapping(LoanApiPath.CREATE)
    public ResponseEntity<CreditApplicationSummaryResponse> createAndSubmit(
            @RequestBody CreateCreditApplicationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(creditApplicationService.createAndSubmit(request));
    }

    @Operation(
            summary = "Enregistrer un brouillon",
            description = "Crée une demande en DRAFT sans démarrer le workflow. Invisible pour le KYC."
    )
    @PostMapping(LoanApiPath.CREATE_DRAFT)
    public ResponseEntity<CreditApplicationSummaryResponse> createDraft(
            @RequestBody CreateCreditApplicationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(creditApplicationService.createDraft(request));
    }

    @Operation(
            summary = "Soumettre un brouillon",
            description = "Passe un dossier DRAFT en PENDING_KYC et démarre le workflow Temporal."
    )
    @PostMapping(LoanApiPath.SUBMIT_DRAFT)
    public ResponseEntity<CreditApplicationSummaryResponse> submitDraft(
            @Parameter(description = "Reference métier") @PathVariable String reference,
            @RequestBody(required = false) CreateCreditApplicationRequest scoringHints
    ) {
        return ResponseEntity.ok(creditApplicationService.submitDraft(reference, scoringHints));
    }

    @Operation(
            summary = "Liste des demandes pour le profil connecté",
            description = """
                    - CLIENT : uniquement ses demandes (email JWT)
                    - KYC : PENDING_KYC / SUBMITTED / UNDER_REVIEW / PENDING_ADDITIONAL_INFORMATION
                    - ADVISOR : ACCEPTED_KYC / AWAITING_DECISION
                    - MANAGER : AWAITING_DECISION / ACCEPTED / CONTRACTED
                    """
    )
    @GetMapping(LoanApiPath.LIST)
    public ResponseEntity<List<CreditApplicationSummaryResponse>> list() {
        return ResponseEntity.ok(queryService.listForCurrentUser());
    }

    @Operation(summary = "Mes demandes (CLIENT)", description = "Force le filtre propriétaire via email JWT")
    @GetMapping(LoanApiPath.MY_LIST)
    public ResponseEntity<List<CreditApplicationSummaryResponse>> mine() {
        return ResponseEntity.ok(queryService.listMine());
    }

    @Operation(summary = "Détail résumé d'une demande", description = "Path = reference métier (CR-YYYY-NNNNNN)")
    @GetMapping(LoanApiPath.BY_REFERENCE)
    public ResponseEntity<CreditApplicationSummaryResponse> get(
            @Parameter(description = "Reference métier de la demande") @PathVariable String reference
    ) {
        return ResponseEntity.ok(queryService.getByReference(reference));
    }
}
