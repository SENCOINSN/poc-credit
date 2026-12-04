import { Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import {
  CreditApplication,
  CreditApplicationFilter,
} from '../../core/models/credit-application.model';
import { CreditStatus, CreditType } from '../../core/models/enums';
import { DashboardStats } from '../../core/models/dashboard.model';
import { DataTable } from '../../shared/components/data-table/data-table';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { Panel } from '../../shared/components/panel/panel';
import { StatCard } from '../../shared/components/stat-card/stat-card';
import { CurrencyDhPipe } from '../../shared/pipes/currency-dh.pipe';
import { ColumnDef, TableAction } from '../../shared/utils/table.types';
import { CreditService } from '../../services/credit.service';
import { DashboardService } from '../../services/dashboard.service';

@Component({
  selector: 'app-credits-page',
  standalone: true,
  imports: [FormsModule, RouterLink, PageHeader, Panel, StatCard, DataTable],
  templateUrl: './credits.page.html',
  styleUrl: './credits.page.css',
})
export class CreditsPage {
  private readonly creditService = inject(CreditService);
  private readonly dashboard = inject(DashboardService);
  private readonly router = inject(Router);
  private readonly currency = inject(CurrencyDhPipe);
  private readonly auth = inject(AuthService);

  readonly CreditStatus = CreditStatus;
  readonly CreditType = CreditType;

  readonly isClient = this.auth.isClientOnly();
  readonly canCreate = this.auth.canCreateApplication();

  readonly pageTitle = computed(() =>
    this.isClient ? 'Mes demandes de crédit' : 'Suivi des demandes de crédit'
  );
  readonly pageSubtitle = computed(() =>
    this.isClient
      ? 'Consultez vos dossiers et déposez une nouvelle demande.'
      : 'Consultez et gérez les demandes selon votre profil.'
  );
  readonly listTitle = computed(() =>
    this.isClient ? 'Mes dossiers' : 'Liste des dossiers'
  );

  readonly filter: CreditApplicationFilter = {
    search: '',
    status: '',
    creditType: '',
  };

  readonly stats = signal<DashboardStats>({
    total: 0,
    pending: 0,
    accepted: 0,
    rejected: 0,
    underReview: 0,
  });
  readonly rows = signal<CreditApplication[]>([]);

  readonly columns: ColumnDef<CreditApplication>[] = [
    { key: 'reference', header: 'N° DOSSIER' },
    { key: 'clientName', header: 'CLIENT' },
    {
      key: 'creditType',
      header: 'TYPE',
      cell: (row) => this.creditService.typeLabel(row.creditType),
    },
    {
      key: 'amount',
      header: 'MONTANT (DH)',
      cell: (row) => this.currency.transform(row.amount, false),
    },
    {
      key: 'createdAt',
      header: 'DATE',
      cell: (row) => this.creditService.formatDate(row.createdAt),
    },
    {
      key: 'status',
      header: 'STATUT',
      cell: (row) => this.creditService.statusLabel(row.status),
    },
  ];

  readonly actions: TableAction<CreditApplication>[] = [
    {
      label: 'Voir',
      cssClass: 'btn btn-light',
      onClick: (row) => this.router.navigate(['/credits', row.reference]),
    },
  ];

  constructor() {
    this.dashboard.getStats().subscribe((s) => this.stats.set(s));
    this.reload();
  }

  reload(): void {
    this.creditService.getAll(this.filter).subscribe((data) => this.rows.set(data));
  }
}
