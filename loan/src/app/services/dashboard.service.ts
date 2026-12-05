import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { DashboardStats, DashboardSummary } from '../core/models/dashboard.model';
import { CreditStatus } from '../core/models/enums';
import { CreditService } from './credit.service';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly creditService = inject(CreditService);

  getSummary(): Observable<DashboardSummary> {
    return this.creditService.getAll().pipe(
      map((applications) => ({
        stats: this.computeStats(applications.map((a) => a.status)),
        recentApplications: applications.slice(0, 5),
        allApplications: applications,
      }))
    );
  }

  getStats(): Observable<DashboardStats> {
    return this.getSummary().pipe(map((s) => s.stats));
  }

  private computeStats(statuses: CreditStatus[]): DashboardStats {
    const pending = new Set([
      CreditStatus.PENDING_KYC,
      CreditStatus.SUBMITTED,
      CreditStatus.PENDING,
      CreditStatus.AWAITING_DECISION,
    ]);
    const review = new Set([
      CreditStatus.UNDER_REVIEW,
      CreditStatus.PENDING_ADDITIONAL_INFORMATION,
      CreditStatus.ACCEPTED_KYC,
    ]);
    const accepted = new Set([
      CreditStatus.ACCEPTED,
      CreditStatus.CONTRACTED,
      CreditStatus.RELEASED,
    ]);
    const rejected = new Set([
      CreditStatus.REJECTED,
      CreditStatus.REJECTED_KYC,
      CreditStatus.CANCELLED,
    ]);

    return {
      total: statuses.length,
      pending: statuses.filter((s) => pending.has(s)).length,
      underReview: statuses.filter((s) => review.has(s)).length,
      accepted: statuses.filter((s) => accepted.has(s)).length,
      rejected: statuses.filter((s) => rejected.has(s)).length,
    };
  }
}
