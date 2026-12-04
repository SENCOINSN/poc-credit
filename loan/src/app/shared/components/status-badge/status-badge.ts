import { Component, computed, input } from '@angular/core';
import { CreditStatus, CREDIT_STATUS_LABELS } from '../../../core/models/enums';

@Component({
  selector: 'app-status-badge',
  standalone: true,
  templateUrl: './status-badge.html',
  styleUrl: './status-badge.css',
})
export class StatusBadge {
  readonly status = input.required<CreditStatus | string>();

  readonly label = computed(() => {
    const s = this.status();
    if (Object.values(CreditStatus).includes(s as CreditStatus)) {
      return CREDIT_STATUS_LABELS[s as CreditStatus];
    }
    return String(s);
  });

  readonly cssClass = computed(() => {
    const s = this.status();
    const map: Record<string, string> = {
      [CreditStatus.SUBMITTED]: 'pending',
      [CreditStatus.PENDING]: 'pending',
      [CreditStatus.PENDING_KYC]: 'pending',
      [CreditStatus.AWAITING_DECISION]: 'pending',
      [CreditStatus.UNDER_REVIEW]: 'study',
      [CreditStatus.PENDING_ADDITIONAL_INFORMATION]: 'study',
      [CreditStatus.ACCEPTED_KYC]: 'study',
      [CreditStatus.ACCEPTED]: 'accepted',
      [CreditStatus.CONTRACTED]: 'accepted',
      [CreditStatus.RELEASED]: 'accepted',
      [CreditStatus.REJECTED]: 'refused',
      [CreditStatus.REJECTED_KYC]: 'refused',
      [CreditStatus.CANCELLED]: 'refused',
      [CreditStatus.DRAFT]: 'pending',
      'En attente': 'pending',
      'En étude': 'study',
      Acceptée: 'accepted',
      Refusée: 'refused',
    };
    return map[String(s)] ?? 'pending';
  });
}
