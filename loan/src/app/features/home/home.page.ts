import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CreditApplication } from '../../core/models/credit-application.model';
import { CreditType, CREDIT_TYPE_LABELS } from '../../core/models/enums';
import { DashboardStats } from '../../core/models/dashboard.model';
import { DataTable } from '../../shared/components/data-table/data-table';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { Panel } from '../../shared/components/panel/panel';
import { StatCard } from '../../shared/components/stat-card/stat-card';
import { CurrencyDhPipe } from '../../shared/pipes/currency-dh.pipe';
import { ColumnDef } from '../../shared/utils/table.types';
import { CreditService } from '../../services/credit.service';
import { DashboardService } from '../../services/dashboard.service';

@Component({
  selector: 'app-home-page',
  standalone: true,
  imports: [RouterLink, PageHeader, Panel, StatCard, DataTable],
  templateUrl: './home.page.html',
  styleUrl: './home.page.css',
})
export class HomePage {
  private readonly dashboard = inject(DashboardService);
  private readonly creditService = inject(CreditService);
  private readonly currency = inject(CurrencyDhPipe);

  readonly stats = signal<DashboardStats>({
    total: 0,
    pending: 0,
    accepted: 0,
    rejected: 0,
  });
  readonly recent = signal<CreditApplication[]>([]);
  readonly statusChart = signal<{ label: string; value: number; color: string }[]>([]);
  readonly typeChart = signal<{ label: string; value: number; percent: number }[]>([]);
  readonly statusGradient = signal('conic-gradient(#e8edf4 0% 100%)');

  readonly columns: ColumnDef<CreditApplication>[] = [
    { key: 'reference', header: 'N° DOSSIER' },
    { key: 'clientName', header: 'CLIENT' },
    {
      key: 'creditType',
      header: 'TYPE CRÉDIT',
      cell: (row) => this.creditService.typeLabel(row.creditType),
    },
    {
      key: 'amount',
      header: 'MONTANT',
      cell: (row) => this.currency.transform(row.amount),
    },
    {
      key: 'status',
      header: 'STATUT',
      cell: (row) => this.creditService.statusLabel(row.status),
    },
  ];

  constructor() {
    this.dashboard.getSummary().subscribe((summary) => {
      this.stats.set(summary.stats);
      this.recent.set(summary.recentApplications);
      const stats = summary.stats;
      const reviewed = stats.underReview ?? 0;
      const waiting = Math.max(0, stats.total - stats.accepted - stats.rejected - reviewed);
      const statuses = [
        { label: 'Validées', value: stats.accepted, color: '#16845b' },
        { label: 'Refusées', value: stats.rejected, color: '#c94b55' },
        { label: 'En étude', value: reviewed, color: '#4778d0' },
        { label: 'En attente', value: waiting, color: '#e6a33c' },
      ];
      this.statusChart.set(statuses);
      let offset = 0;
      const slices = statuses.map((item) => {
        const start = offset;
        offset += stats.total ? (item.value / stats.total) * 100 : 0;
        return `${item.color} ${start}% ${offset}%`;
      });
      this.statusGradient.set(
        stats.total ? `conic-gradient(${slices.join(', ')})` : 'conic-gradient(#e8edf4 0% 100%)'
      );

      const counts = new Map<CreditType, number>();
      summary.allApplications.forEach((application) => {
        counts.set(application.creditType, (counts.get(application.creditType) ?? 0) + 1);
      });
      this.typeChart.set(Object.values(CreditType).map((type, index) => {
        const value = counts.get(type) ?? 0;
        return {
          label: CREDIT_TYPE_LABELS[type],
          value,
          percent: stats.total ? Math.round((value / stats.total) * 100) : 0,
        };
      }));
    });
  }
}
