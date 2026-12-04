import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { LoanApi } from '../core/api/loan-api';
import { WorkflowStatus } from '../core/models/credit-application.model';

export interface WorkflowActionResponse {
  applicationId: string;
  workflowId: string;
  action: string;
  message: string;
}

export interface WorkflowDecisionRequest {
  decision: 'APPROVED' | 'REJECTED' | 'REQUEST_INFO' | string;
  comment?: string | null;
}

export interface AdvisorScoreRequest {
  monthlyIncome: number;
  monthlyDebt: number;
  employmentSeniorityMonths: number;
  age: number;
  existingClient: boolean;
  guarantor: boolean;
}

export interface AdvisorScoreResponse {
  reference: string;
  score: number;
  suggestedDecision: string;
  triggeredRules: string[];
  details: Record<string, number>;
}

@Injectable({ providedIn: 'root' })
export class LoanWorkflowService {
  private readonly http = inject(HttpClient);

  getStatus(reference: string): Observable<WorkflowStatus> {
    return this.http.get<WorkflowStatus>(LoanApi.status(reference));
  }

  calculateAdvisorScore(
    reference: string,
    body: AdvisorScoreRequest
  ): Observable<AdvisorScoreResponse> {
    return this.http.post<AdvisorScoreResponse>(LoanApi.advisorScore(reference), body);
  }

  completeDocuments(reference: string): Observable<WorkflowActionResponse> {
    return this.http.post<WorkflowActionResponse>(
      LoanApi.documentsCompleted(reference),
      {}
    );
  }

  submitKycDecision(
    reference: string,
    body: WorkflowDecisionRequest
  ): Observable<WorkflowActionResponse> {
    return this.http.post<WorkflowActionResponse>(LoanApi.kycDecision(reference), body);
  }

  submitAdvisorDecision(
    reference: string,
    body: WorkflowDecisionRequest
  ): Observable<WorkflowActionResponse> {
    return this.http.post<WorkflowActionResponse>(
      LoanApi.advisorDecision(reference),
      body
    );
  }

  submitManagerDecision(
    reference: string,
    body: WorkflowDecisionRequest
  ): Observable<WorkflowActionResponse> {
    return this.http.post<WorkflowActionResponse>(
      LoanApi.managerDecision(reference),
      body
    );
  }

  reject(
    reference: string,
    body?: WorkflowDecisionRequest
  ): Observable<WorkflowActionResponse> {
    return this.http.post<WorkflowActionResponse>(LoanApi.reject(reference), body ?? {
      decision: 'REJECTED',
    });
  }

  markContractSigned(reference: string): Observable<WorkflowActionResponse> {
    return this.http.post<WorkflowActionResponse>(
      LoanApi.contractSigned(reference),
      {}
    );
  }
}
