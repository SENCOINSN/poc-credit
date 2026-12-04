import { Client } from '../core/models/client.model';
import { CreditApplication } from '../core/models/credit-application.model';
import { Document } from '../core/models/document.model';
import { ClientStatus, CreditStatus, CreditType, DocumentType } from '../core/models/enums';

export const MOCK_CREDITS: CreditApplication[] = [
  {
    id: '1',
    reference: 'CR-2026-001',
    clientId: 'c1',
    clientName: 'Ahmed Benali',
    creditType: CreditType.IMMOBILIER,
    amount: 500_000,
    status: CreditStatus.UNDER_REVIEW,
    createdAt: '2026-11-10',
  },
  {
    id: '2',
    reference: 'CR-2026-002',
    clientId: 'c2',
    clientName: 'Fatima Zahra',
    creditType: CreditType.CONSOMMATION,
    amount: 80_000,
    status: CreditStatus.ACCEPTED,
    createdAt: '2026-11-09',
  },
  {
    id: '3',
    reference: 'CR-2026-003',
    clientId: 'c3',
    clientName: 'Youssef Amrani',
    creditType: CreditType.AUTOMOBILE,
    amount: 150_000,
    status: CreditStatus.SUBMITTED,
    createdAt: '2026-11-08',
  },
  {
    id: '4',
    reference: 'CR-2026-004',
    clientId: 'c4',
    clientName: 'Salma Idrissi',
    creditType: CreditType.PROFESSIONNEL,
    amount: 300_000,
    status: CreditStatus.REJECTED,
    createdAt: '2026-11-07',
  },
];

export const MOCK_CLIENTS: Client[] = [
  {
    id: 'c1',
    firstName: 'Ahmed',
    lastName: 'Benali',
    email: 'ahmed.benali@email.com',
    phone: '0612345678',
    cin: 'AB123456',
    status: ClientStatus.ACTIF,
  },
  {
    id: 'c2',
    firstName: 'Fatima',
    lastName: 'Zahra',
    email: 'fatima.zahra@email.com',
    phone: '0623456789',
    cin: 'CD789012',
    status: ClientStatus.ACTIF,
  },
  {
    id: 'c3',
    firstName: 'Youssef',
    lastName: 'Amrani',
    email: 'youssef.amrani@email.com',
    status: ClientStatus.ACTIF,
  },
  {
    id: 'c4',
    firstName: 'Salma',
    lastName: 'Idrissi',
    status: ClientStatus.INACTIF,
  },
];

export const MOCK_DOCUMENTS: Document[] = [
  {
    id: 'd1',
    creditApplicationId: '1',
    type: DocumentType.CIN,
    fileName: 'cin-ahmed.pdf',
    uploadedAt: '2026-11-10',
  },
  {
    id: 'd2',
    creditApplicationId: '2',
    type: DocumentType.PASSPORT,
    fileName: 'passport-fatima.pdf',
    uploadedAt: '2026-11-09',
  },
];
