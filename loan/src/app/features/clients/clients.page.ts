import { Component, inject, signal } from '@angular/core';
import { Client, clientFullName } from '../../core/models/client.model';
import { DataTable } from '../../shared/components/data-table/data-table';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { Panel } from '../../shared/components/panel/panel';
import { ColumnDef } from '../../shared/utils/table.types';
import { ClientService } from '../../services/client.service';

@Component({
  selector: 'app-clients-page',
  standalone: true,
  imports: [PageHeader, Panel, DataTable],
  templateUrl: './clients.page.html',
  styleUrl: './clients.page.css',
})
export class ClientsPage {
  private readonly clientService = inject(ClientService);

  readonly rows = signal<Client[]>([]);

  readonly columns: ColumnDef<Client>[] = [
    {
      key: 'lastName',
      header: 'NOM',
      cell: (row) => clientFullName(row),
    },
    { key: 'email', header: 'EMAIL', cell: (row) => row.email ?? '—' },
    { key: 'phone', header: 'TÉLÉPHONE', cell: (row) => row.phone ?? '—' },
    { key: 'cin', header: 'CIN', cell: (row) => row.cin ?? '—' },
    { key: 'status', header: 'STATUT' },
  ];

  constructor() {
    this.clientService.getAll().subscribe((data) => this.rows.set(data));
  }
}
