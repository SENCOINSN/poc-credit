import { Component, computed, inject, signal } from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Observable, catchError, of } from 'rxjs';
import { AppRoles } from '../../core/auth/roles';
import { AuthService } from '../../core/auth/auth.service';
import { CreditApplication } from '../../core/models/credit-application.model';
import { Document } from '../../core/models/document.model';
import { CreditStatus, DocumentType } from '../../core/models/enums';
import { EmptyState } from '../../shared/components/empty-state/empty-state';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { Panel } from '../../shared/components/panel/panel';
import { StatusBadge } from '../../shared/components/status-badge/status-badge';
import { CurrencyDhPipe } from '../../shared/pipes/currency-dh.pipe';
import { ContractService } from '../../services/contract.service';
import { CreditService } from '../../services/credit.service';
import { DocumentService } from '../../services/document.service';
import {
  AdvisorScoreResponse,
  LoanWorkflowService,
  WorkflowDecisionRequest,
} from '../../services/loan-workflow.service';

type Decision = WorkflowDecisionRequest['decision'];

@Component({
  selector: 'app-credit-detail-page',
  standalone: true,
  imports: [
    FormsModule,
    RouterLink,
    PageHeader,
    Panel,
    StatusBadge,
    EmptyState,
    CurrencyDhPipe,
  ],
  templateUrl: './credit-detail.page.html',
  styleUrl: './credit-detail.page.css',
})
export class CreditDetailPage {
  readonly creditService = inject(CreditService);
  readonly documentService = inject(DocumentService);
  private readonly contractService = inject(ContractService);
  private readonly workflow = inject(LoanWorkflowService);
  private readonly route = inject(ActivatedRoute);
  private readonly auth = inject(AuthService);
  private readonly sanitizer = inject(DomSanitizer);

  readonly reference = this.route.snapshot.paramMap.get('id') ?? '';
  readonly credit = signal<CreditApplication | undefined>(undefined);
  readonly documents = signal<Document[]>([]);
  readonly additionalDocumentTypes = Object.values(DocumentType);
  readonly additionalDocuments = signal<{ type: DocumentType; file: File | null }[]>([
    { type: DocumentType.AUTRE, file: null },
  ]);
  readonly hasAdditionalDocument = computed(() =>
    this.additionalDocuments().some((item) => !!item.file)
  );
  readonly loading = signal(true);
  readonly acting = signal(false);
  readonly scoring = signal(false);
  readonly error = signal('');
  readonly success = signal('');
  readonly scorePreview = signal<AdvisorScoreResponse | null>(null);
  readonly showContractModal = signal(false);
  readonly contractPdfUrl = signal<string | null>(null);
  readonly contractPdfSafeUrl = signal<SafeResourceUrl | null>(null);
  readonly loadingPdf = signal(false);
  comment = '';

  monthlyIncome: number | null = null;
  monthlyDebt: number | null = 0;
  employmentSeniorityMonths: number | null = 12;
  age: number | null = 35;
  existingClient = false;
  guarantor = false;

  readonly isClient = this.auth.isClientOnly();
  readonly isKyc = this.auth.hasRole(AppRoles.KYC);
  readonly isAdvisor = this.auth.hasRole(AppRoles.ADVISOR);
  readonly isManager = this.auth.hasRole(AppRoles.MANAGER);

  readonly showKycActions = computed(() => {
    const c = this.credit();
    if (!c || !this.isKyc) {
      return false;
    }
    const level = (c.currentValidationLevel || '').toUpperCase();
    return (
      level === 'KYC' ||
      c.status === CreditStatus.PENDING_KYC ||
      c.status === CreditStatus.SUBMITTED ||
      c.status === CreditStatus.UNDER_REVIEW ||
      c.status === CreditStatus.PENDING_ADDITIONAL_INFORMATION
    );
  });

  readonly showAdvisorActions = computed(() => {
    const c = this.credit();
    if (!c || !this.isAdvisor) {
      return false;
    }
    const level = (c.currentValidationLevel || '').toUpperCase();
    return level === 'ADVISOR' || c.status === CreditStatus.ACCEPTED_KYC;
  });

  readonly showManagerActions = computed(() => {
    const c = this.credit();
    if (!c || !this.isManager) {
      return false;
    }
    const level = (c.currentValidationLevel || '').toUpperCase();
    return level === 'MANAGER' || c.status === CreditStatus.AWAITING_DECISION;
  });

  readonly showClientDocsCompleted = computed(() => {
    const c = this.credit();
    return (
      !!c &&
      this.isClient &&
      c.status === CreditStatus.PENDING_ADDITIONAL_INFORMATION
    );
  });

  /** Contrat PDF disponible après acceptation manager. */
  readonly showContractActions = computed(() => {
    const c = this.credit();
    return !!c && c.status === CreditStatus.ACCEPTED;
  });

  readonly estimatedMonthlyPayment = computed(() => {
    const application = this.credit();
    if (!application || !application.durationMonths || application.durationMonths <= 0) {
      return null;
    }
    const amount = application.amount;
    const months = application.durationMonths;
    const annualRate = application.interestRate ?? 0;
    if (annualRate <= 0) {
      return Math.round((amount / months) * 100) / 100;
    }
    const monthlyRate = annualRate / 1200;
    const factor = Math.pow(1 + monthlyRate, months);
    return Math.round(((amount * monthlyRate * factor) / (factor - 1)) * 100) / 100;
  });

  /** Signature réservée au client (scelle le workflow → déblocage). */
  readonly canSignContract = computed(() => this.showContractActions() && this.isClient);

  readonly showDecisionPanel = computed(
    () =>
      this.showKycActions() ||
      this.showAdvisorActions() ||
      this.showManagerActions() ||
      this.showClientDocsCompleted() ||
      this.showContractActions()
  );

  constructor() {
    this.reload();
  }

  reload(): void {
    if (!this.reference) {
      this.loading.set(false);
      return;
    }
    this.loading.set(true);
    this.creditService.getByReference(this.reference).subscribe({
      next: (c) => {
        this.credit.set(c);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(err?.error?.message || 'Dossier introuvable');
        this.loading.set(false);
      },
    });

    this.documentService
      .getByCreditReference(this.reference)
      .pipe(catchError(() => of([])))
      .subscribe((docs) => this.documents.set(docs));
  }

  download(doc: Document): void {
    this.documentService.download(this.reference, doc.id).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = doc.fileName || 'document';
        a.click();
        URL.revokeObjectURL(url);
      },
      error: () => this.error.set('Téléchargement impossible'),
    });
  }

  calculateAdvisorScore(): void {
    this.error.set('');
    this.success.set('');
    if (this.monthlyIncome == null || this.monthlyIncome <= 0) {
      this.error.set('Revenu mensuel requis pour calculer le score.');
      return;
    }
    this.scoring.set(true);
    this.workflow
      .calculateAdvisorScore(this.reference, {
        monthlyIncome: this.monthlyIncome,
        monthlyDebt: this.monthlyDebt ?? 0,
        employmentSeniorityMonths: this.employmentSeniorityMonths ?? 0,
        age: this.age ?? 0,
        existingClient: this.existingClient,
        guarantor: this.guarantor,
      })
      .subscribe({
        next: (res) => {
          this.scorePreview.set(res);
          this.scoring.set(false);
          this.success.set(
            `Score calculé : ${res.score} (suggestion moteur : ${res.suggestedDecision})`
          );
          this.reload();
        },
        error: (err) => {
          this.scoring.set(false);
          this.error.set(
            err?.error?.message || err?.message || 'Échec du calcul de score'
          );
        },
      });
  }

  decideKyc(decision: Decision): void {
    this.runDecision(() =>
      this.workflow.submitKycDecision(this.reference, this.body(decision))
    );
  }

  decideAdvisor(decision: Decision): void {
    if (decision === 'REJECTED' && !this.comment?.trim()) {
      this.error.set('Motif de rejet obligatoire pour l’Advisor.');
      return;
    }
    this.runDecision(() =>
      this.workflow.submitAdvisorDecision(this.reference, this.body(decision))
    );
  }

  decideManager(decision: Decision): void {
    this.runDecision(() =>
      this.workflow.submitManagerDecision(this.reference, this.body(decision))
    );
  }

  rejectAtCurrentLevel(): void {
    if (this.showAdvisorActions() && !this.comment?.trim()) {
      this.error.set('Motif de rejet obligatoire pour l’Advisor.');
      return;
    }
    this.runDecision(() =>
      this.workflow.reject(this.reference, this.body('REJECTED'))
    );
  }

  completeDocuments(): void {
    this.error.set('');
    this.success.set('');
    const items = this.additionalDocuments()
      .filter((item): item is { type: DocumentType; file: File } => !!item.file)
      .map((item) => ({ type: item.type, file: item.file }));
    if (!items.length) {
      this.error.set('Ajoutez au moins un document avant de renvoyer le dossier.');
      return;
    }

    this.acting.set(true);
    this.documentService.uploadBatch(this.reference, items).subscribe({
      next: () => {
        this.workflow.completeDocuments(this.reference).subscribe({
          next: (res) => {
            this.acting.set(false);
            this.additionalDocuments.set([{ type: DocumentType.AUTRE, file: null }]);
            this.success.set(
              `${res.message || 'Complément transmis.'} Le dossier est renvoyé au service KYC et repassera en attente de validation KYC.`
            );
            this.reload();
          },
          error: (err) => {
            this.acting.set(false);
            this.error.set(err?.error?.message || err?.message || 'Impossible de transmettre le dossier au KYC');
            this.reload();
          },
        });
      },
      error: (err) => {
        this.acting.set(false);
        this.error.set(err?.error?.message || err?.message || 'Impossible d’uploader les documents complémentaires');
      },
    });
  }

  addAdditionalDocument(): void {
    this.additionalDocuments.update((items) => [...items, { type: DocumentType.AUTRE, file: null }]);
  }

  setAdditionalDocumentType(index: number, type: DocumentType): void {
    this.additionalDocuments.update((items) =>
      items.map((item, i) => (i === index ? { ...item, type } : item))
    );
  }

  removeAdditionalDocument(index: number): void {
    this.additionalDocuments.update((items) => items.filter((_, i) => i !== index));
  }

  setAdditionalDocumentFile(index: number, event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    if (file) {
      try {
        this.documentService.assertAllowedFile(file);
        this.error.set('');
      } catch (err) {
        this.error.set(err instanceof Error ? err.message : 'Format de fichier non autorisé');
        input.value = '';
        return;
      }
    }
    this.additionalDocuments.update((items) =>
      items.map((item, i) => (i === index ? { ...item, file } : item))
    );
  }

  openContractPreview(): void {
    this.error.set('');
    this.loadingPdf.set(true);
    this.revokePdfUrl();
    this.contractService.getPdfBlob(this.reference).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        this.contractPdfUrl.set(url);
        this.contractPdfSafeUrl.set(
          this.sanitizer.bypassSecurityTrustResourceUrl(url)
        );
        this.showContractModal.set(true);
        this.loadingPdf.set(false);
      },
      error: (err) => {
        this.loadingPdf.set(false);
        this.error.set(
          err?.error?.message ||
            err?.message ||
            'Impossible de charger le PDF du contrat'
        );
      },
    });
  }

  closeContractPreview(): void {
    this.showContractModal.set(false);
    this.revokePdfUrl();
  }

  /** Signe le contrat → signal Temporal → markContracted → déblocage fonds. */
  signContractFromPreview(): void {
    this.error.set('');
    this.success.set('');
    this.acting.set(true);
    this.workflow.markContractSigned(this.reference).subscribe({
      next: (res) => {
        this.acting.set(false);
        this.success.set(
          res.message ||
            'Contrat signé. Le déblocage des fonds est en cours.'
        );
        this.closeContractPreview();
        this.reload();
      },
      error: (err) => {
        this.acting.set(false);
        this.error.set(
          err?.error?.message ||
            err?.message ||
            'Impossible de signer le contrat'
        );
      },
    });
  }

  private revokePdfUrl(): void {
    const url = this.contractPdfUrl();
    if (url) {
      URL.revokeObjectURL(url);
      this.contractPdfUrl.set(null);
      this.contractPdfSafeUrl.set(null);
    }
  }

  private body(decision: Decision): WorkflowDecisionRequest {
    return {
      decision,
      comment: this.comment?.trim() || null,
    };
  }

  private runDecision(call: () => Observable<unknown>): void {
    this.error.set('');
    this.success.set('');
    this.acting.set(true);
    call().subscribe({
      next: (res) => {
        const msg =
          (res as { message?: string })?.message || 'Décision enregistrée';
        this.success.set(msg);
        this.acting.set(false);
        this.comment = '';
        this.reload();
      },
      error: (err) => {
        this.acting.set(false);
        this.error.set(
          err?.error?.message ||
            err?.message ||
            'Impossible d’enregistrer la décision'
        );
      },
    });
  }
}
