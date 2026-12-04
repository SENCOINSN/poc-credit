import { Injectable, Pipe, PipeTransform } from '@angular/core';

@Injectable({ providedIn: 'root' })
@Pipe({
  name: 'currencyDh',
  standalone: true,
})
export class CurrencyDhPipe implements PipeTransform {
  transform(value: number | null | undefined, withSuffix = true): string {
    if (value == null || Number.isNaN(value)) {
      return '—';
    }
    const formatted = new Intl.NumberFormat('fr-MA', {
      maximumFractionDigits: 0,
    }).format(value);
    return withSuffix ? `${formatted} DH` : formatted;
  }
}
