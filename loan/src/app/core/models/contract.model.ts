export interface Contract {
  id: string;
  creditApplicationId: string;
  reference: string;
  signedAt?: string;
  amount: number;
}
