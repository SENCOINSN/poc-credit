import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/** Autorise si l'utilisateur a au moins un des rôles listés. */
export function requireAnyRole(...roles: string[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (auth.hasAnyRole(...roles)) {
      return true;
    }
    return router.createUrlTree([auth.isClientOnly() ? '/credits' : '/home']);
  };
}

/** Réservé au client : formulaire de saisie de demande. */
export const clientCreateGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.canCreateApplication()) {
    return true;
  }
  return router.createUrlTree(['/credits']);
};

/** Réservé aux profils internes (pas CLIENT pur). */
export const staffGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.isStaff()) {
    return true;
  }
  return router.createUrlTree(['/credits']);
};
