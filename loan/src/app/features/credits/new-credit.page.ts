import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Observable, of, switchMap } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { CreateCreditApplicationRequest } from '../../core/models/credit-application.model';
import { DocumentUploadSlot } from '../../core/models/document.model';
import {
  APPLICATION_DOCUMENT_TYPES,
  CreditType,
  DOCUMENT_TYPE_LABELS,
  DocumentType,
  REQUIRED_DOCUMENT_TYPES,
} from '../../core/models/enums';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { Panel } from '../../shared/components/panel/panel';
import { CreditService } from '../../services/credit.service';
import { DocumentService } from '../../services/document.service';

@Component({
  selector: 'app-new-credit-page',
  standalone: true,
  imports: [FormsModule, RouterLink, PageHeader, Panel],
  templateUrl: './new-credit.page.html',
  styleUrl: './new-credit.page.css',
})
export class NewCreditPage {
  private readonly creditService = inject(CreditService);
  private readonly documentService = inject(DocumentService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  readonly CreditType = CreditType;
  readonly clientEmail = this.auth.getEmail() ?? '';

  creditType: CreditType | null = null;
  amount: number | null = this.numberQuery('amount');
  durationMonths: number | null = this.numberQuery('durationMonths');
  purpose = '';
  interestRate: number | null = this.numberQuery('interestRate', true);

  readonly documentSlots = signal<DocumentUploadSlot[]>(
    APPLICATION_DOCUMENT_TYPES.map((type) => ({
      type,
      label: DOCUMENT_TYPE_LABELS[type],
      file: null,
      hint: documentHint(type),
      required: REQUIRED_DOCUMENT_TYPES.includes(type),
    }))
  );

  readonly submitting = signal(false);
  readonly message = signal('');
  readonly error = signal('');

  onFileSelected(type: DocumentType, event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    this.error.set('');

    if (file) {
      try {
        this.documentService.assertAllowedFile(file);
      } catch (err) {
        this.error.set(err instanceof Error ? err.message : 'Fichier invalide');
        input.value = '';
        this.patchSlot(type, null);
        return;
      }
    }

    this.patchSlot(type, file);
  }

  clearFile(type: DocumentType): void {
    this.patchSlot(type, null);
  }

  /** Brouillon : DRAFT, pas de workflow, docs optionnels. */
  saveDraft(): void {
    this.persist('draft');
  }

  /** Soumission : PENDING_KYC + workflow, docs obligatoires. */
  submit(): void {
    this.persist('submit');
  }

  private persist(mode: 'draft' | 'submit'): void {
    this.message.set('');
    this.error.set('');

    if (!this.clientEmail) {
      this.error.set('Email client introuvable dans le token. Reconnectez-vous.');
      return;
    }
    if (!this.creditType || this.amount == null || this.amount <= 0) {
      this.error.set('Type de crédit et montant sont obligatoires.');
      return;
    }
    if (this.durationMonths == null || this.durationMonths <= 0) {
      this.error.set('La durée (en mois) est obligatoire.');
      return;
    }
    if (!this.purpose.trim()) {
      this.error.set('L’objet / motif de la demande est obligatoire.');
      return;
    }

    if (mode === 'submit') {
      const missingRequired = REQUIRED_DOCUMENT_TYPES.filter(
        (type) => !this.documentSlots().find((s) => s.type === type)?.file
      );
      if (missingRequired.length) {
        this.error.set(
          'Documents obligatoires manquants : ' +
            missingRequired.map((t) => DOCUMENT_TYPE_LABELS[t]).join(', ')
        );
        return;
      }
    }

    const payload: CreateCreditApplicationRequest = {
      clientEmail: this.clientEmail,
      creditType: this.creditType,
      amount: this.amount,
      durationMonths: this.durationMonths,
      purpose: this.purpose.trim(),
      interestRate: this.interestRate,
    };

    const filesToUpload = this.documentSlots()
      .filter((slot) => slot.file)
      .map((slot) => ({ type: slot.type, file: slot.file! }));

    this.submitting.set(true);

    const create$: Observable<{ reference: string }> =
      mode === 'draft'
        ? this.creditService.createDraft(payload)
        : this.creditService.create(payload);

    create$
      .pipe(
        switchMap((created) => {
          if (filesToUpload.length === 0) {
            return of({
              reference: created.reference,
              uploaded: 0,
              mode,
            });
          }
          return this.documentService
            .uploadBatch(created.reference, filesToUpload)
            .pipe(
              switchMap((docs) =>
                of({
                  reference: created.reference,
                  uploaded: docs.length,
                  mode,
                })
              )
            );
        })
      )
      .subscribe({
        next: ({ reference, uploaded, mode: m }) =>
          this.finishSuccess(reference, uploaded, m),
        error: (err) => {
          this.submitting.set(false);
          this.error.set(extractError(err));
        },
      });
  }

  private finishSuccess(
    reference: string,
    uploadedCount: number,
    mode: 'draft' | 'submit'
  ): void {
    this.submitting.set(false);
    const docsMsg =
      uploadedCount > 0 ? ` ${uploadedCount} document(s) joint(s).` : '';
    this.message.set(
      mode === 'draft'
        ? `Brouillon ${reference} enregistré.${docsMsg}`
        : `Demande ${reference} soumise (PENDING_KYC).${docsMsg}`
    );
    this.router.navigate(['/credits', reference]);
  }

  private patchSlot(type: DocumentType, file: File | null): void {
    this.documentSlots.update((slots) =>
      slots.map((slot) => (slot.type === type ? { ...slot, file } : slot))
    );
  }

  private numberQuery(name: string, allowZero = false): number | null {
    const raw = this.route.snapshot.queryParamMap.get(name);
    if (raw === null) return null;
    const value = Number(raw);
    return Number.isFinite(value) && (allowZero ? value >= 0 : value > 0) ? value : null;
  }
}

function extractError(err: unknown): string {
  const e = err as { error?: { message?: string; detail?: string }; message?: string };
  return (
    e?.error?.message ||
    e?.error?.detail ||
    e?.message ||
    'Impossible de créer la demande ou d’uploader les documents'
  );
}

function documentHint(type: DocumentType): string {
  switch (type) {
    case DocumentType.CIN:
      return 'Obligatoire pour soumission — recto/verso CIN';
    case DocumentType.PASSPORT:
      return 'Page d’identité du passeport';
    case DocumentType.JUSTIFICATIF_DOMICILE:
      return 'Obligatoire pour soumission — facture / quittance < 3 mois';
    case DocumentType.BULLETIN_SALAIRE:
      return 'Obligatoire pour soumission — derniers bulletins';
    case DocumentType.RELEVE_BANCAIRE:
      return 'Relevés des 3 derniers mois';
    default:
      return 'Tout autre justificatif utile';
  }
}
