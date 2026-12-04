import { NgTemplateOutlet } from '@angular/common';
import { Component, input, output } from '@angular/core';
import { ColumnDef, TableAction } from '../../utils/table.types';
import { EmptyState } from '../empty-state/empty-state';

@Component({
  selector: 'app-data-table',
  standalone: true,
  imports: [NgTemplateOutlet, EmptyState],
  templateUrl: './data-table.html',
  styleUrl: './data-table.css',
})
export class DataTable<T extends object = Record<string, unknown>> {
  readonly columns = input.required<ColumnDef<T>[]>();
  readonly data = input.required<T[]>();
  readonly actions = input<TableAction<T>[]>([]);
  readonly emptyMessage = input('Aucune donnée disponible.');
  readonly trackByKey = input<string>('id');

  readonly rowAction = output<{ action: string; row: T }>();

  resolve(row: T, key: keyof T | string): unknown {
    return (row as Record<string, unknown>)[String(key)];
  }
}
