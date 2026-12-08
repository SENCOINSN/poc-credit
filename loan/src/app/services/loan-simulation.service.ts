import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { LoanApi } from '../core/api/loan-api';

export interface LoanSimulationRequest {
  amount: number;
  annualInterestRate: number;
  durationsMonths: number[];
}

export interface LoanSimulationScenario {
  months: number;
  monthlyPayment: number;
  totalInterest: number;
  totalRepayment: number;
}

export interface LoanSimulationResponse {
  amount: number;
  annualInterestRate: number;
  scenarios: LoanSimulationScenario[];
}

@Injectable({ providedIn: 'root' })
export class LoanSimulationService {
  private readonly http = inject(HttpClient);

  simulate(request: LoanSimulationRequest): Observable<LoanSimulationResponse> {
    return this.http.post<LoanSimulationResponse>(LoanApi.simulate, request);
  }
}
