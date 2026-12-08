package com.sid.gl;

public final class LoanApiPath {

    public static final String BASE = "/api/v1/loans";

    /** Liste des demandes (filtrée selon le profil connecté). */
    public static final String LIST = BASE;
    /** Soumission : crée la demande, démarre le workflow, status PENDING_KYC. */
    public static final String CREATE = BASE;
    /** Brouillon : crée sans démarrer le workflow (status DRAFT). */
    public static final String CREATE_DRAFT = BASE + "/draft";
    /** Soumet un brouillon existant (démarre le workflow → PENDING_KYC). */
    public static final String SUBMIT_DRAFT = BASE + "/{reference}/submit";
    public static final String MY_LIST = BASE + "/mine";
    public static final String BY_REFERENCE = BASE + "/{reference}";
    public static final String SIMULATE = BASE + "/simulate";

    public static final String CREATE_DRAFT_PATTERN = BASE + "/draft";
    public static final String SUBMIT_DRAFT_PATTERN = BASE + "/*/submit";

    public static final String START_WORKFLOW = BASE + "/{reference}/workflow/start";
    public static final String KYC_DECISION = BASE + "/{reference}/kyc/decision";
    public static final String DOCUMENTS_COMPLETED = BASE + "/{reference}/documents/completed";
    public static final String ADVISOR_SCORE = BASE + "/{reference}/advisor/score";
    public static final String ADVISOR_DECISION = BASE + "/{reference}/advisor/decision";
    public static final String MANAGER_DECISION = BASE + "/{reference}/manager/decision";
    public static final String REJECT = BASE + "/{reference}/reject";
    public static final String CONTRACT = BASE + "/{reference}/contract";
    public static final String CONTRACT_PDF = BASE + "/{reference}/contract/pdf";
    public static final String CONTRACT_SIGNED = BASE + "/{reference}/contract/signed";
    public static final String STATUS = BASE + "/{reference}/status";

    public static final String DOCUMENTS = BASE + "/{reference}/documents";
    public static final String DOCUMENT_BY_ID = BASE + "/{reference}/documents/{documentId}";
    public static final String DOCUMENT_DOWNLOAD = BASE + "/{reference}/documents/{documentId}/download";

    public static final String KYC_DECISION_PATTERN = BASE + "/*/kyc/decision";
    public static final String ADVISOR_SCORE_PATTERN = BASE + "/*/advisor/score";
    public static final String ADVISOR_DECISION_PATTERN = BASE + "/*/advisor/decision";
    public static final String MANAGER_DECISION_PATTERN = BASE + "/*/manager/decision";
    public static final String REJECT_PATTERN = BASE + "/*/reject";
    public static final String DOCUMENTS_COMPLETED_PATTERN = BASE + "/*/documents/completed";
    public static final String CONTRACT_PATTERN = BASE + "/*/contract";
    public static final String CONTRACT_PDF_PATTERN = BASE + "/*/contract/pdf";
    public static final String CONTRACT_SIGNED_PATTERN = BASE + "/*/contract/signed";
    public static final String STATUS_PATTERN = BASE + "/*/status";
    public static final String START_WORKFLOW_PATTERN = BASE + "/*/workflow/start";
    public static final String DOCUMENTS_PATTERN = BASE + "/*/documents";
    public static final String DOCUMENT_BY_ID_PATTERN = BASE + "/*/documents/*";
    public static final String DOCUMENT_DOWNLOAD_PATTERN = BASE + "/*/documents/*/download";
    public static final String BY_REFERENCE_PATTERN = BASE + "/*";

    private LoanApiPath() {
    }
}
