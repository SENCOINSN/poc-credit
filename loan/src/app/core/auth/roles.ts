/** Rôles métier Keycloak (alignés avec le backend). */
export const AppRoles = {
  CLIENT: 'CLIENT',
  KYC: 'KYC',
  ADVISOR: 'ADVISOR',
  MANAGER: 'MANAGER',
  ADMIN: 'ADMIN',
} as const;

export type AppRole = (typeof AppRoles)[keyof typeof AppRoles];

/** Profils internes (pas de saisie de demande). */
export const STAFF_ROLES: readonly AppRole[] = [
  AppRoles.KYC,
  AppRoles.ADVISOR,
  AppRoles.MANAGER,
  AppRoles.ADMIN,
];
