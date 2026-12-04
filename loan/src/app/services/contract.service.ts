import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { LoanApi } from '../core/api/loan-api';

export interface ContractResponse {
  id: number;
  reference: string;
  applicationReference: string;
  amount: number;
  durationMonths: number;
  interestRate: number | null;
  status: string;
  signedAt: string | null;
  createdAt: string;
  pdfAvailable: boolean;
  pdfFileName: string;
}

@Injectable({ providedIn: 'root' })
export class ContractService {
  private readonly http = inject(HttpClient);

  get(reference: string): Observable<ContractResponse> {
    return this.http.get<ContractResponse>(LoanApi.contract(reference));
  }

  /** Blob PDF pour prévisualisation (inline). */
  getPdfBlob(reference: string): Observable<Blob> {
    return this.http.get(LoanApi.contractPdf(reference), {
      responseType: 'blob',
    });
  }
}
