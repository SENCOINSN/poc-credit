/**
 * Chemins relatifs à environment.apiUrl (= .../api/v1/loans).
 * Alignés sur LoanApiPath Java.
 */
export const LoanApi = {
  list: '',
  /** Soumission : PENDING_KYC + démarre workflow */
  create: '',
  /** Brouillon : DRAFT sans workflow */
  createDraft: '/draft',
  submitDraft: (reference: string) =>
    `/${encodeURIComponent(reference)}/submit`,
  mine: '/mine',
  simulate: '/simulate',
  byReference: (reference: string) => `/${encodeURIComponent(reference)}`,
  documents: (reference: string) =>
    `/${encodeURIComponent(reference)}/documents`,
  documentById: (reference: string, documentId: string | number) =>
    `/${encodeURIComponent(reference)}/documents/${documentId}`,
  documentDownload: (reference: string, documentId: string | number) =>
    `/${encodeURIComponent(reference)}/documents/${documentId}/download`,
  workflowStart: (reference: string) =>
    `/${encodeURIComponent(reference)}/workflow/start`,
  status: (reference: string) =>
    `/${encodeURIComponent(reference)}/status`,
  kycDecision: (reference: string) =>
    `/${encodeURIComponent(reference)}/kyc/decision`,
  documentsCompleted: (reference: string) =>
    `/${encodeURIComponent(reference)}/documents/completed`,
  advisorScore: (reference: string) =>
    `/${encodeURIComponent(reference)}/advisor/score`,
  advisorDecision: (reference: string) =>
    `/${encodeURIComponent(reference)}/advisor/decision`,
  managerDecision: (reference: string) =>
    `/${encodeURIComponent(reference)}/manager/decision`,
  reject: (reference: string) =>
    `/${encodeURIComponent(reference)}/reject`,
  contract: (reference: string) =>
    `/${encodeURIComponent(reference)}/contract`,
  contractPdf: (reference: string) =>
    `/${encodeURIComponent(reference)}/contract/pdf`,
  contractSigned: (reference: string) =>
    `/${encodeURIComponent(reference)}/contract/signed`,
} as const;
