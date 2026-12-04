import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { LoanApi } from '../core/api/loan-api';
import {
  CreateCreditApplicationRequest,
  CreditApplication,
  CreditApplicationFilter,
} from '../core/models/credit-application.model';
import { CreditStatus, CREDIT_STATUS_LABELS, CREDIT_TYPE_LABELS } from '../core/models/enums';

@Injectable({ providedIn: 'root' })
export class CreditService {
  private readonly http = inject(HttpClient);

  /** Liste filtrée côté serveur selon le profil JWT. */
  getAll(filter?: CreditApplicationFilter): Observable<CreditApplication[]> {
    return this.http
      .get<CreditApplication[]>(LoanApi.list)
      .pipe(map((rows) => this.applyFilter(this.normalizeList(rows), filter)));
  }

  getMine(filter?: CreditApplicationFilter): Observable<CreditApplication[]> {
    return this.http
      .get<CreditApplication[]>(LoanApi.mine)
      .pipe(map((rows) => this.applyFilter(this.normalizeList(rows), filter)));
  }

  getByReference(reference: string): Observable<CreditApplication> {
    return this.http
      .get<CreditApplication>(LoanApi.byReference(reference))
      .pipe(map((row) => this.normalize(row)));
  }

  /** @deprecated préférer getByReference */
  getById(idOrReference: string): Observable<CreditApplication | undefined> {
    return this.getByReference(idOrReference);
  }

  /** Soumet : PENDING_KYC + démarre le workflow Temporal. */
  create(payload: CreateCreditApplicationRequest): Observable<CreditApplication> {
    return this.http
      .post<CreditApplication>(LoanApi.create, payload)
      .pipe(map((row) => this.normalize(row)));
  }

  /** Brouillon : DRAFT, sans workflow. */
  createDraft(payload: CreateCreditApplicationRequest): Observable<CreditApplication> {
    return this.http
      .post<CreditApplication>(LoanApi.createDraft, payload)
      .pipe(map((row) => this.normalize(row)));
  }

  /** Soumet un brouillon existant. */
  submitDraft(
    reference: string,
    payload?: CreateCreditApplicationRequest
  ): Observable<CreditApplication> {
    return this.http
      .post<CreditApplication>(LoanApi.submitDraft(reference), payload ?? {})
      .pipe(map((row) => this.normalize(row)));
  }

  private normalizeList(rows: CreditApplication[]): CreditApplication[] {
    return (rows ?? []).map((row) => this.normalize(row));
  }

  private normalize(row: CreditApplication): CreditApplication {
    return {
      ...row,
      id: String(row.id ?? ''),
      reference: row.reference,
      clientId: row.clientId != null ? String(row.clientId) : '',
      clientName: row.clientName ?? row.clientEmail ?? '',
      createdAt: row.createdAt ?? '',
    };
  }

  private applyFilter(
    rows: CreditApplication[],
    filter?: CreditApplicationFilter
  ): CreditApplication[] {
    if (!filter) {
      return rows;
    }
    const search = filter.search?.toLowerCase().trim() ?? '';
    return rows.filter((row) => {
      const matchSearch =
        !search ||
        row.clientName?.toLowerCase().includes(search) ||
        row.reference?.toLowerCase().includes(search) ||
        row.clientEmail?.toLowerCase().includes(search);
      const matchStatus = !filter.status || row.status === filter.status;
      const matchType = !filter.creditType || row.creditType === filter.creditType;
      return matchSearch && matchStatus && matchType;
    });
  }

  statusLabel(status: CreditStatus): string {
    return CREDIT_STATUS_LABELS[status] ?? status;
  }

  typeLabel(type: CreditApplication['creditType']): string {
    return CREDIT_TYPE_LABELS[type] ?? type;
  }

  formatDate(iso: string | null | undefined): string {
    if (!iso) {
      return '—';
    }
    const d = new Date(iso);
    if (Number.isNaN(d.getTime())) {
      return iso;
    }
    return d.toLocaleDateString('fr-FR');
  }
}
