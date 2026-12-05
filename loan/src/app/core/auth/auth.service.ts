import { Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../../../environments/environment';
import { AppRoles, STAFF_ROLES } from './roles';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = new Keycloak({
    url: environment.keycloak.url,
    realm: environment.keycloak.realm,
    clientId: environment.keycloak.clientId,
  });

  private ready = false;

  async init(): Promise<boolean> {
    const authenticated = await this.keycloak.init({
      onLoad: 'login-required',
      checkLoginIframe: false,
      pkceMethod: 'S256',
      silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
    });
    this.ready = true;
    return authenticated;
  }

  isReady(): boolean {
    return this.ready;
  }

  isAuthenticated(): boolean {
    return !!this.keycloak.authenticated;
  }

  login(): Promise<void> {
    return this.keycloak.login();
  }

  logout(): Promise<void> {
    return this.keycloak.logout({
      redirectUri: window.location.origin,
    });
  }

  async getToken(): Promise<string | undefined> {
    if (!this.keycloak.authenticated) {
      return undefined;
    }
    try {
      await this.keycloak.updateToken(30);
    } catch {
      await this.keycloak.login();
      return undefined;
    }
    return this.keycloak.token;
  }

  getUsername(): string {
    const profile = this.keycloak.tokenParsed as
      | { preferred_username?: string; name?: string; email?: string }
      | undefined;
    return (
      profile?.name ||
      profile?.preferred_username ||
      profile?.email ||
      'Utilisateur'
    );
  }

  getEmail(): string | undefined {
    const profile = this.keycloak.tokenParsed as { email?: string } | undefined;
    return profile?.email;
  }

  /**
   * Rôles realm + resource_access (loan-frontend / loan-cli).
   */
  getRoles(): string[] {
    const parsed = this.keycloak.tokenParsed as
      | {
          realm_access?: { roles?: string[] };
          resource_access?: Record<string, { roles?: string[] }>;
        }
      | undefined;

    const roles = new Set<string>();
    for (const role of parsed?.realm_access?.roles ?? []) {
      roles.add(normalizeRole(role));
    }

    const resourceAccess = parsed?.resource_access ?? {};
    for (const clientId of [
      environment.keycloak.clientId,
      'loan-cli',
      'loan-frontend',
    ]) {
      for (const role of resourceAccess[clientId]?.roles ?? []) {
        roles.add(normalizeRole(role));
      }
    }

    return [...roles];
  }

  hasRole(role: string): boolean {
    return this.getRoles().includes(normalizeRole(role));
  }

  hasAnyRole(...roles: string[]): boolean {
    return roles.some((role) => this.hasRole(role));
  }

  /** Profil staff : KYC / ADVISOR / MANAGER / ADMIN. */
  isStaff(): boolean {
    return this.hasAnyRole(...STAFF_ROLES);
  }

  /** Client pur (sans rôle staff). */
  isClientOnly(): boolean {
    return this.hasRole(AppRoles.CLIENT) && !this.isStaff();
  }

// only admin

  isAdmin():boolean{
    return this.hasRole(AppRoles.ADMIN);
  }

  /** Seul le client peut créer une demande (menu saisie). */
  canCreateApplication(): boolean {
    return this.isClientOnly();
  }

  getPrimaryProfileLabel(): string {
    if (this.hasRole(AppRoles.ADMIN)) {
      return 'Admin';
    }
    if (this.hasRole(AppRoles.MANAGER)) {
      return 'Manager';
    }
    if (this.hasRole(AppRoles.ADVISOR)) {
      return 'Advisor';
    }
    if (this.hasRole(AppRoles.KYC)) {
      return 'KYC';
    }
    if (this.hasRole(AppRoles.CLIENT)) {
      return 'Client';
    }
    return 'Utilisateur';
  }

  get instance(): Keycloak {
    return this.keycloak;
  }
}

function normalizeRole(role: string): string {
  return role.startsWith('ROLE_') ? role.slice(5) : role;
}
