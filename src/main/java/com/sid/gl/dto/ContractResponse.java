package com.sid.gl.dto;

import com.sid.gl.entities.Contract;
import com.sid.gl.entities.ContractStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ContractResponse(
        Long id,
        String reference,
        String applicationReference,
        BigDecimal amount,
        Integer durationMonths,
        BigDecimal interestRate,
        ContractStatus status,
        LocalDateTime signedAt,
        LocalDateTime createdAt,
        boolean pdfAvailable,
        String pdfFileName
) {
    public static ContractResponse from(Contract contract, String applicationReference) {
        return new ContractResponse(
                contract.getId(),
                contract.getReference(),
                applicationReference,
                contract.getAmount(),
                contract.getDurationMonths(),
                contract.getInterestRate(),
                contract.getStatus(),
                contract.getSignedAt(),
                contract.getCreatedAt(),
                contract.hasPdfStorage()
                        || (contract.getPdfFileName() != null && !contract.getPdfFileName().isBlank()),
                contract.getPdfFileName() != null ? contract.getPdfFileName() : "contrat-pret.pdf"
        );
    }
}
