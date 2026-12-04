package com.sid.gl.controller;

import com.sid.gl.LoanApiPath;
import com.sid.gl.config.OpenApiConfig;
import com.sid.gl.dto.AdvisorScoreRequest;
import com.sid.gl.dto.AdvisorScoreResponse;
import com.sid.gl.dto.StartWorkflowRequest;
import com.sid.gl.dto.WorkflowActionResponse;
import com.sid.gl.dto.WorkflowDecisionRequest;
import com.sid.gl.dto.WorkflowStatusResponse;
import com.sid.gl.service.AdvisorScoringService;
import com.sid.gl.service.LoanWorkflowService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Loan Workflow", description = "Endpoints d'interaction avec le workflow Temporal de crédit (clé = reference)")
/*@SecurityRequirement(name = OpenApiConfig.OAUTH2_SCHEME)
@SecurityRequirement(name = OpenApiConfig.BEARER_SCHEME)*/
public class LoanWorkflowController {

    private final LoanWorkflowService loanWorkflowService;
    private final AdvisorScoringService advisorScoringService;

    public LoanWorkflowController(
            LoanWorkflowService loanWorkflowService,
            AdvisorScoringService advisorScoringService
    ) {
        this.loanWorkflowService = loanWorkflowService;
        this.advisorScoringService = advisorScoringService;
    }

    @Operation(summary = "Démarrer le workflow Temporal", description = "Lance le process KYC → scoring → manager → signature → déblocage")
    @ApiResponses({
            @ApiResponse(responseCode = "202", description = "Workflow démarré",
                    content = @Content(schema = @Schema(implementation = WorkflowActionResponse.class))),
            @ApiResponse(responseCode = "404", description = "Demande introuvable"),
            @ApiResponse(responseCode = "409", description = "Workflow déjà démarré")
    })
    @PostMapping(LoanApiPath.START_WORKFLOW)
    public ResponseEntity<WorkflowActionResponse> startWorkflow(
            @Parameter(description = "Reference métier (ex. CR-2026-000001)") @PathVariable String reference,
            @RequestBody StartWorkflowRequest request
    ) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(loanWorkflowService.startWorkflow(reference, request));
    }

    @Operation(summary = "Décision KYC", description = "APPROVED | REJECTED | REQUEST_INFO — rôle KYC requis")
    @PostMapping(LoanApiPath.KYC_DECISION)
    public ResponseEntity<WorkflowActionResponse> kycDecision(
            @PathVariable String reference,
            @RequestBody WorkflowDecisionRequest request
    ) {
        return ResponseEntity.ok(loanWorkflowService.submitKycDecision(reference, request));
    }

    @Operation(summary = "Complément de documents fourni", description = "Débloque le workflow après REQUEST_INFO KYC")
    @PostMapping(LoanApiPath.DOCUMENTS_COMPLETED)
    public ResponseEntity<WorkflowActionResponse> documentsCompleted(
            @PathVariable String reference
    ) {
        return ResponseEntity.ok(loanWorkflowService.completeDocuments(reference));
    }

    @Operation(
            summary = "Calculer le score (Advisor)",
            description = "Calcule un score d'aide à la décision à partir des paramètres saisis. Aucun rejet automatique."
    )
    @PostMapping(LoanApiPath.ADVISOR_SCORE)
    public ResponseEntity<AdvisorScoreResponse> advisorScore(
            @PathVariable String reference,
            @RequestBody AdvisorScoreRequest request
    ) {
        return ResponseEntity.ok(advisorScoringService.calculate(reference, request));
    }

    @Operation(
            summary = "Décision Advisor",
            description = "APPROVED ou REJECTED (motif obligatoire si rejet) — rôle ADVISOR requis"
    )
    @PostMapping(LoanApiPath.ADVISOR_DECISION)
    public ResponseEntity<WorkflowActionResponse> advisorDecision(
            @PathVariable String reference,
            @RequestBody WorkflowDecisionRequest request
    ) {
        return ResponseEntity.ok(loanWorkflowService.submitAdvisorDecision(reference, request));
    }

    @Operation(summary = "Décision Manager", description = "APPROVED ou REJECTED — rôle MANAGER requis")
    @PostMapping(LoanApiPath.MANAGER_DECISION)
    public ResponseEntity<WorkflowActionResponse> managerDecision(
            @PathVariable String reference,
            @RequestBody WorkflowDecisionRequest request
    ) {
        return ResponseEntity.ok(loanWorkflowService.submitManagerDecision(reference, request));
    }

    @Operation(summary = "Rejet au step courant", description = "Route le REJECTED vers KYC, ADVISOR ou MANAGER selon currentValidationLevel")
    @PostMapping(LoanApiPath.REJECT)
    public ResponseEntity<WorkflowActionResponse> reject(
            @PathVariable String reference,
            @RequestBody(required = false) WorkflowDecisionRequest request
    ) {
        return ResponseEntity.ok(loanWorkflowService.reject(reference, request));
    }

    @Operation(summary = "Signature du contrat", description = "Signale que le client a signé le contrat de prêt")
    @PostMapping(LoanApiPath.CONTRACT_SIGNED)
    public ResponseEntity<WorkflowActionResponse> contractSigned(
            @PathVariable String reference
    ) {
        return ResponseEntity.ok(loanWorkflowService.markContractSigned(reference));
    }

    @Operation(summary = "Statut du dossier / workflow", description = "Retourne status, niveau de validation, score et workflowId")
    @GetMapping(LoanApiPath.STATUS)
    public ResponseEntity<WorkflowStatusResponse> status(
            @PathVariable String reference
    ) {
        return ResponseEntity.ok(loanWorkflowService.getStatus(reference));
    }
}
