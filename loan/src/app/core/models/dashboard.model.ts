import { CreditApplication } from './credit-application.model';

export interface DashboardStats {
  total: number;
  pending: number;
  accepted: number;
  rejected: number;
  underReview?: number;
}

export interface DashboardSummary {
  stats: DashboardStats;
  recentApplications: CreditApplication[];
  allApplications: CreditApplication[];
}
