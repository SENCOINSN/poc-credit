import { CreditStatus, CreditType } from './enums';

/** Aligné sur CreateCreditApplicationRequest (backend). */
export interface CreateCreditApplicationRequest {
  clientEmail: string;
  creditType: CreditType;
  amount: number;
  durationMonths: number;
  purpose: string;
  interestRate: number | null;
}

/** Aligné sur CreditApplicationSummaryResponse (backend). */
export interface CreditApplication {
  id: string;
  reference: string;
  clientId: string;
  clientName: string;
  clientEmail?: string;
  creditType: CreditType;
  amount: number;
  durationMonths?: number;
  interestRate?: number | null;
  monthlyPayment?: number | null;
  purpose?: string;
  status: CreditStatus;
  currentValidationLevel?: string | null;
  score?: number | null;
  scoringDecision?: string | null;
  workflowId?: string | null;
  submittedAt?: string | null;
  createdAt: string;
  documentsCount?: number;
}

export interface CreditApplicationFilter {
  search?: string;
  status?: CreditStatus | '';
  creditType?: CreditType | '';
}

/** Aligné sur WorkflowStatusResponse. */
export interface WorkflowStatus {
  applicationId: string;
  reference: string;
  workflowId: string | null;
  status: CreditStatus;
  currentValidationLevel: string | null;
  score: number | null;
  scoringDecision: string | null;
  rejectionReason: string | null;
}
