import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CreditApplication } from '../../core/models/credit-application.model';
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
    });
  }
}
