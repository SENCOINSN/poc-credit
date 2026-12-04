import { DocumentType } from './enums';

/** Aligné sur DocumentResponse (backend). */
export interface Document {
  id: string;
  creditApplicationId: string;
  type: DocumentType;
  status?: string;
  fileName: string;
  mimeType?: string;
  sizeBytes?: number;
  checksumSha256?: string;
  uploadedAt: string;
  validatedAt?: string | null;
}

export interface DocumentUploadSlot {
  type: DocumentType;
  label: string;
  file: File | null;
  hint: string;
  required: boolean;
}
