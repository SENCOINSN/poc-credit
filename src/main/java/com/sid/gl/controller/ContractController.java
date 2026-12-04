package com.sid.gl.controller;

import com.sid.gl.LoanApiPath;
import com.sid.gl.dto.ContractResponse;
import com.sid.gl.service.ContractService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping
@Tag(name = "Contract", description = "Contrat de prêt PDF — prévisualisation / métadonnées")
public class ContractController {

    private final ContractService contractService;

    public ContractController(ContractService contractService) {
        this.contractService = contractService;
    }

    @Operation(summary = "Métadonnées du contrat")
    @GetMapping(LoanApiPath.CONTRACT)
    public ResponseEntity<ContractResponse> get(
            @Parameter(description = "Reference métier de la demande") @PathVariable String reference
    ) {
        return ResponseEntity.ok(contractService.getContract(reference));
    }

    @Operation(summary = "Télécharger / prévisualiser le PDF du contrat")
    @GetMapping(LoanApiPath.CONTRACT_PDF)
    public ResponseEntity<byte[]> pdf(
            @Parameter(description = "Reference métier de la demande") @PathVariable String reference
    ) {
        byte[] pdf = contractService.getContractPdf(reference);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"contrat-" + reference + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
