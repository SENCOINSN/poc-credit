import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { EMPTY, Subject, catchError, debounceTime, finalize, switchMap } from 'rxjs';
import { CurrencyDhPipe } from '../../shared/pipes/currency-dh.pipe';
import { PageHeader } from '../../shared/components/page-header/page-header';
import { Panel } from '../../shared/components/panel/panel';
import { LoanSimulationService, LoanSimulationScenario } from '../../services/loan-simulation.service';

@Component({
  selector: 'app-credit-simulator-page',
  standalone: true,
  imports: [FormsModule, PageHeader, Panel, CurrencyDhPipe],
  templateUrl: './credit-simulator.page.html',
  styleUrl: './credit-simulator.page.css',
})
export class CreditSimulatorPage {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly simulationService = inject(LoanSimulationService);
  private readonly simulationRequests = new Subject<void>();

  readonly amount = signal(this.queryNumber('amount') ?? 150000);
  readonly annualRate = signal(this.queryNumber('interestRate', true) ?? 4.5);
  readonly durationToAdd = signal(72);
  readonly durations = signal(this.initialDurations());
  readonly error = signal('');
  readonly loading = signal(false);
  readonly results = signal<LoanSimulationScenario[]>([]);

  constructor() {
    this.simulationRequests
      .pipe(
        debounceTime(250),
        switchMap(() => {
          if (!Number.isFinite(this.amount()) || this.amount() <= 0
              || !Number.isFinite(this.annualRate()) || this.annualRate() < 0
              || !this.durations().length) {
            this.results.set([]);
            this.loading.set(false);
            return EMPTY;
          }
          this.loading.set(true);
          this.error.set('');
          return this.simulationService.simulate({
            amount: this.amount(),
            annualInterestRate: this.annualRate(),
            durationsMonths: this.durations(),
          }).pipe(
            catchError((err) => {
              this.results.set([]);
              this.error.set(err?.error?.message || err?.error?.detail || 'La simulation est momentanément indisponible.');
              return EMPTY;
            }),
            finalize(() => this.loading.set(false))
          );
        }),
        takeUntilDestroyed()
      )
      .subscribe((response) => this.results.set(response.scenarios));
    this.requestSimulation();
  }

  addDuration(): void {
    this.error.set('');
    if (!Number.isInteger(this.durationToAdd()) || this.durationToAdd() < 1 || this.durationToAdd() > 360) {
      this.error.set('La durée doit être comprise entre 1 et 360 mois.');
      return;
    }
    if (this.durations().includes(this.durationToAdd())) {
      this.error.set('Cette durée est déjà présente dans la comparaison.');
      return;
    }
    this.durations.update((items) => [...items, this.durationToAdd()]);
    this.requestSimulation();
  }

  removeDuration(months: number): void {
    if (this.durations().length <= 1) return;
    this.durations.update((items) => items.filter((item) => item !== months));
    this.requestSimulation();
  }

  requestSimulation(): void {
    this.simulationRequests.next();
  }

  useScenario(months: number): void {
    void this.router.navigate(['/credits/new'], {
      queryParams: {
        amount: this.amount(),
        durationMonths: months,
        interestRate: this.annualRate(),
      },
    });
  }

  private queryNumber(name: string, allowZero = false): number | null {
    const raw = this.route.snapshot.queryParamMap.get(name);
    if (raw === null) return null;
    const value = Number(raw);
    return Number.isFinite(value) && (allowZero ? value >= 0 : value > 0) ? value : null;
  }

  private initialDurations(): number[] {
    const requestedDuration = this.queryNumber('durationMonths');
    return [...new Set([24, 36, 48, 60, ...(requestedDuration ? [requestedDuration] : [])])];
  }
}
