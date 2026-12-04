import { TemplateRef } from '@angular/core';

export interface ColumnDef<T> {
  key: keyof T | string;
  header: string;
  /** Formatage custom (montant, date, etc.) */
  cell?: (row: T) => string;
  cssClass?: string;
  /** Rendu via template Angular (ex. status badge) */
  cellTemplate?: TemplateRef<{ $implicit: T }>;
}

export interface TableAction<T> {
  label: string;
  cssClass?: string;
  onClick: (row: T) => void;
}
