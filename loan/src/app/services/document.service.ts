import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, of } from 'rxjs';
import { map } from 'rxjs/operators';
import { LoanApi } from '../core/api/loan-api';
import { Document } from '../core/models/document.model';
import { DocumentType, DOCUMENT_TYPE_LABELS } from '../core/models/enums';

const ALLOWED_EXTENSIONS = new Set(['pdf', 'png', 'jpeg', 'jpg']);

export interface DocumentUploadItem {
  type: DocumentType;
  file: File;
}

@Injectable({ providedIn: 'root' })
export class DocumentService {
  private readonly http = inject(HttpClient);

  getByCreditReference(reference: string): Observable<Document[]> {
    return this.http
      .get<Document[]>(LoanApi.documents(reference))
      .pipe(map((rows) => (rows ?? []).map((d) => this.normalize(d))));
  }

  /**
   * Upload groupé : un seul appel multipart (files[] + types[] alignés).
   */
  uploadBatch(reference: string, items: DocumentUploadItem[]): Observable<Document[]> {
    if (!items.length) {
      return of([]);
    }
    for (const item of items) {
      this.assertAllowedFile(item.file);
    }

    const formData = new FormData();
    for (const item of items) {
      formData.append('files', item.file, item.file.name);
      formData.append('types', item.type);
    }

    return this.http
      .post<Document[]>(LoanApi.documents(reference), formData)
      .pipe(map((rows) => (rows ?? []).map((d) => this.normalize(d))));
  }

  download(reference: string, documentId: string | number): Observable<Blob> {
    return this.http.get(LoanApi.documentDownload(reference, documentId), {
      responseType: 'blob',
    });
  }

  delete(reference: string, documentId: string | number): Observable<void> {
    return this.http.delete<void>(LoanApi.documentById(reference, documentId));
  }

  typeLabel(type: DocumentType | string): string {
    return DOCUMENT_TYPE_LABELS[type as DocumentType] ?? String(type);
  }

  assertAllowedFile(file: File): void {
    const extension = file.name.includes('.')
      ? file.name.slice(file.name.lastIndexOf('.') + 1).toLowerCase()
      : '';
    if (!ALLOWED_EXTENSIONS.has(extension)) {
      throw new Error(
        `Type de fichier non autorisé (${file.name}). Formats: pdf, png, jpeg, jpg`
      );
    }
  }

  private normalize(row: Document): Document {
    return {
      ...row,
      id: String(row.id),
      creditApplicationId: String(row.creditApplicationId ?? ''),
    };
  }
}
