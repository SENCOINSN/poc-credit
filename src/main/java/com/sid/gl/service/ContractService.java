package com.sid.gl.service;

import com.sid.gl.dto.ContractResponse;
import com.sid.gl.entities.Contract;
import com.sid.gl.entities.ContractStatus;
import com.sid.gl.entities.CreditApplication;
import com.sid.gl.entities.CreditStatus;
import com.sid.gl.repositories.ContractRepository;
import com.sid.gl.repositories.CreditApplicationRepository;
import com.sid.gl.storage.DocumentStorageService;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ContractService {

    private static final Logger log = LoggerFactory.getLogger(ContractService.class);

    private final CreditApplicationLookup lookup;
    private final ContractRepository contractRepository;
    private final CreditApplicationRepository creditApplicationRepository;
    private final ContractPdfGenerator pdfGenerator;
    private final DocumentStorageService documentStorageService;

    public ContractService(
            CreditApplicationLookup lookup,
            ContractRepository contractRepository,
            CreditApplicationRepository creditApplicationRepository,
            ContractPdfGenerator pdfGenerator,
            DocumentStorageService documentStorageService
    ) {
        this.lookup = lookup;
        this.contractRepository = contractRepository;
        this.creditApplicationRepository = creditApplicationRepository;
        this.pdfGenerator = pdfGenerator;
        this.documentStorageService = documentStorageService;
    }

    @Transactional(readOnly = true)
    public ContractResponse getContract(String applicationReference) {
        CreditApplication app = lookup.requireByReference(applicationReference);
        Contract contract = requireContract(app);
        return ContractResponse.from(contract, app.getReference());
    }

    /**
     * Retourne les bytes PDF (MinIO si présent, sinon régénération à la volée).
     */
    @Transactional
    public byte[] getContractPdf(String applicationReference) {
        CreditApplication app = lookup.requireByReferenceWithDetails(applicationReference);
        Contract contract = ensureContract(app);
        if (contract.hasPdfStorage()) {
            try {
                return documentStorageService.getObjectBytes(
                        contract.getPdfBucket(),
                        contract.getPdfObjectKey()
                );
            } catch (Exception ex) {
                log.warn("PDF MinIO indisponible pour {}, régénération locale", applicationReference, ex);
            }
        }
        byte[] pdf = pdfGenerator.generate(app, contract);
        storePdf(app, contract, pdf);
        return pdf;
    }

    /**
     * Crée le contrat + PDF (appelé par l'activity Temporal après acceptation manager).
     */
    @Transactional
    public Contract ensureContractWithPdf(String applicationReference) {
        CreditApplication app = lookup.requireByReferenceWithDetails(applicationReference);
        Contract contract = ensureContract(app);
        if (!contract.hasPdfStorage()) {
            byte[] pdf = pdfGenerator.generate(app, contract);
            storePdf(app, contract, pdf);
        }
        return contract;
    }

    private Contract ensureContract(CreditApplication app) {
        return contractRepository.findByCreditApplicationId(app.getId())
                .orElseGet(() -> {
                    if (app.getStatus() != CreditStatus.ACCEPTED
                            && app.getStatus() != CreditStatus.CONTRACTED
                            && app.getStatus() != CreditStatus.RELEASED) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Contrat disponible uniquement après acceptation manager (statut: "
                                        + app.getStatus() + ")"
                        );
                    }
                    Contract created = Contract.builder()
                            .creditApplication(app)
                            .reference("CTR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                            .amount(app.getAmount())
                            .durationMonths(app.getDurationMonths())
                            .interestRate(app.getInterestRate())
                            .status(ContractStatus.DRAFT)
                            .build();
                    app.setContract(created);
                    Contract saved = contractRepository.save(created);
                    creditApplicationRepository.save(app);
                    return saved;
                });
    }

    private void storePdf(CreditApplication app, Contract contract, byte[] pdf) {
        String fileName = "contrat-" + app.getReference() + ".pdf";
        String objectKey = documentStorageService.buildContractObjectKey(app.getId(), fileName);
        try {
            documentStorageService.putObject(objectKey, "application/pdf", pdf);
            contract.setPdfBucket(documentStorageService.bucket());
            contract.setPdfObjectKey(objectKey);
            contract.setPdfFileName(fileName);
            contract.setPdfSizeBytes((long) pdf.length);
            contractRepository.save(contract);
        } catch (Exception ex) {
            log.warn("Stockage MinIO du PDF contrat échoué (preview locale possible): {}", ex.getMessage());
            contract.setPdfFileName(fileName);
            contract.setPdfSizeBytes((long) pdf.length);
            contractRepository.save(contract);
        }
    }

    private Contract requireContract(CreditApplication app) {
        return contractRepository.findByCreditApplicationId(app.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aucun contrat pour la demande " + app.getReference()
                ));
    }
}
