import { Component, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router } from '@angular/router';
import { filter, map, startWith } from 'rxjs';
import { AuthService } from '../../auth/auth.service';

const TITLES: Record<string, string> = {
  '/home': 'Tableau de bord',
  '/credits': 'Suivi des crédits',
  '/credits/new': 'Nouvelle demande',
  '/clients': 'Gestion des clients',
  '/documents': 'Documents',
  '/reports': 'Rapports',
  '/settings': 'Paramètres',
};

@Component({
  selector: 'app-topbar',
  standalone: true,
  templateUrl: './topbar.html',
  styleUrl: './topbar.css',
})
export class Topbar {
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);

  readonly username = signal(this.auth.getUsername());
  readonly profileLabel = signal(this.auth.getPrimaryProfileLabel());

  readonly title = toSignal(
    this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd),
      map((e) => this.resolveTitle(e.urlAfterRedirects)),
      startWith(this.resolveTitle(this.router.url))
    ),
    { initialValue: 'BankManager' }
  );

  logout(): void {
    void this.auth.logout();
  }

  private resolveTitle(url: string): string {
    const path = url.split('?')[0];
    if (TITLES[path]) {
      return TITLES[path];
    }
    if (path.startsWith('/credits/') && path !== '/credits/new') {
      return 'Détail du dossier';
    }
    return 'BankManager';
  }
}
