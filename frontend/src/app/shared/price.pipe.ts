import { formatNumber } from '@angular/common';
import { inject, LOCALE_ID, Pipe, PipeTransform } from '@angular/core';

/**
 * A price with two decimals and the currency sign: `$ 1,234.50`. The catalog has a single
 * currency (`docs/requirements.md`), so the sign is fixed.
 */
@Pipe({ name: 'price' })
export class PricePipe implements PipeTransform {
  private readonly locale = inject(LOCALE_ID);

  transform(amount: number): string {
    return `$ ${formatNumber(amount, this.locale, '1.2-2')}`;
  }
}
