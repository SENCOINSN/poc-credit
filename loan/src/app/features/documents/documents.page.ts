import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CreditApplication } from '../../core/models/credit-application.model';
import { Document } from '../../core/models/document.model';
import { DataTable } from '../../shared/components/data-table/data-table';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { Panel } from '../../shared/components/panel/panel';
import { ColumnDef } from '../../shared/utils/table.types';
import { CreditService } from '../../services/credit.service';
import { DocumentService } from '../../services/document.service';

@Component({
  selector: 'app-documents-page',
  standalone: true,
  imports: [FormsModule, PageHeader, Panel, DataTable],
  templateUrl: './documents.page.html',
  styleUrl: './documents.page.css',
})
export class DocumentsPage {
  private readonly creditService = inject(CreditService);
  private readonly documentService = inject(DocumentService);

  readonly credits = signal<CreditApplication[]>([]);
  readonly selectedReference = signal('');
  readonly rows = signal<Document[]>([]);
  readonly error = signal('');

  readonly columns: ColumnDef<Document>[] = [
    {
      key: 'type',
      header: 'TYPE',
      cell: (row) => this.documentService.typeLabel(row.type),
    },
    { key: 'fileName', header: 'FICHIER' },
    {
      key: 'uploadedAt',
      header: 'DATE',
      cell: (row) => this.creditService.formatDate(row.uploadedAt),
    },
  ];

  constructor() {
    this.creditService.getAll().subscribe({
      next: (list) => this.credits.set(list),
      error: (err) =>
        this.error.set(err?.error?.message || 'Impossible de charger les dossiers'),
    });
  }

  onReferenceChange(reference: string): void {
    this.selectedReference.set(reference);
    this.rows.set([]);
    this.error.set('');
    if (!reference) {
      return;
    }
    this.documentService.getByCreditReference(reference).subscribe({
      next: (docs) => this.rows.set(docs),
      error: (err) =>
        this.error.set(err?.error?.message || 'Impossible de charger les documents'),
    });
  }
}
