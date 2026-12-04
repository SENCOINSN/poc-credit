export enum CreditStatus {
  DRAFT = 'DRAFT',
  PENDING_KYC = 'PENDING_KYC',
  SUBMITTED = 'SUBMITTED',
  PENDING = 'PENDING',
  UNDER_REVIEW = 'UNDER_REVIEW',
  PENDING_ADDITIONAL_INFORMATION = 'PENDING_ADDITIONAL_INFORMATION',
  AWAITING_DECISION = 'AWAITING_DECISION',
  ACCEPTED = 'ACCEPTED',
  REJECTED = 'REJECTED',
  CONTRACTED = 'CONTRACTED',
  RELEASED = 'RELEASED',
  CANCELLED = 'CANCELLED',
  ACCEPTED_KYC = 'ACCEPTED_KYC',
  REJECTED_KYC = 'REJECTED_KYC',
}

export enum CreditType {
  IMMOBILIER = 'IMMOBILIER',
  CONSOMMATION = 'CONSOMMATION',
  AUTOMOBILE = 'AUTOMOBILE',
  PROFESSIONNEL = 'PROFESSIONNEL',
}

export enum DocumentType {
  CIN = 'CIN',
  PASSPORT = 'PASSPORT',
  JUSTIFICATIF_DOMICILE = 'JUSTIFICATIF_DOMICILE',
  BULLETIN_SALAIRE = 'BULLETIN_SALAIRE',
  RELEVE_BANCAIRE = 'RELEVE_BANCAIRE',
  AVIS_IMPOSITION = 'AVIS_IMPOSITION',
  TITRE_PROPRIETE = 'TITRE_PROPRIETE',
  DEVIS = 'DEVIS',
  AUTRE = 'AUTRE',
}

export enum ClientStatus {
  ACTIF = 'ACTIF',
  INACTIF = 'INACTIF',
}

/** Labels UI pour les statuts */
export type UiCreditStatus = 'En attente' | 'En étude' | 'Acceptée' | 'Refusée';

export const CREDIT_STATUS_LABELS: Record<CreditStatus, UiCreditStatus | string> = {
  [CreditStatus.DRAFT]: 'Brouillon',
  [CreditStatus.PENDING_KYC]: 'En attente KYC',
  [CreditStatus.SUBMITTED]: 'En attente',
  [CreditStatus.PENDING]: 'En attente',
  [CreditStatus.UNDER_REVIEW]: 'En étude',
  [CreditStatus.PENDING_ADDITIONAL_INFORMATION]: 'Info. complémentaires',
  [CreditStatus.AWAITING_DECISION]: 'Décision manager',
  [CreditStatus.ACCEPTED]: 'Acceptée',
  [CreditStatus.REJECTED]: 'Refusée',
  [CreditStatus.CONTRACTED]: 'Contracté',
  [CreditStatus.RELEASED]: 'Débloqué',
  [CreditStatus.CANCELLED]: 'Annulé',
  [CreditStatus.ACCEPTED_KYC]: 'KYC validé',
  [CreditStatus.REJECTED_KYC]: 'KYC refusé',
};

export const CREDIT_TYPE_LABELS: Record<CreditType, string> = {
  [CreditType.IMMOBILIER]: 'Immobilier',
  [CreditType.CONSOMMATION]: 'Consommation',
  [CreditType.AUTOMOBILE]: 'Automobile',
  [CreditType.PROFESSIONNEL]: 'Professionnel',
};

export const DOCUMENT_TYPE_LABELS: Record<DocumentType, string> = {
  [DocumentType.CIN]: 'Carte d’identité (CIN)',
  [DocumentType.PASSPORT]: 'Passeport',
  [DocumentType.JUSTIFICATIF_DOMICILE]: 'Justificatif de domicile',
  [DocumentType.BULLETIN_SALAIRE]: 'Bulletin de salaire',
  [DocumentType.RELEVE_BANCAIRE]: 'Relevé bancaire',
  [DocumentType.AVIS_IMPOSITION]: 'Avis d’imposition',
  [DocumentType.TITRE_PROPRIETE]: 'Titre de propriété',
  [DocumentType.DEVIS]: 'Devis',
  [DocumentType.AUTRE]: 'Autre document',
};

/** Aligné sur DocumentType.isRequired() backend. */
export const REQUIRED_DOCUMENT_TYPES: DocumentType[] = [
  DocumentType.CIN,
  DocumentType.JUSTIFICATIF_DOMICILE,
  DocumentType.BULLETIN_SALAIRE,
];

/** Types proposés à la saisie d’une demande. */
export const APPLICATION_DOCUMENT_TYPES: DocumentType[] = [
  DocumentType.CIN,
  DocumentType.PASSPORT,
  DocumentType.JUSTIFICATIF_DOMICILE,
  DocumentType.BULLETIN_SALAIRE,
  DocumentType.RELEVE_BANCAIRE,
  DocumentType.AUTRE,
];
