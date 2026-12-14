import { DecimalPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatRadioModule } from '@angular/material/radio';
import { problemMessage, toProblemDetail } from '../../core/api/problem-detail';
import { fieldError, showServerErrors, wholeNumber } from '../../shared/forms';
import { InventoryApi } from './inventory-api';
import {
  ADJUSTMENT_TYPES,
  adjustmentLabel,
  AdjustmentType,
  INVENTORY_LIMITS,
  StockItem,
  stockAfter,
} from './inventory.models';

/**
 * Adds or removes units of one product. It sends the adjustment itself, so a rejected one
 * stays open with its reason; it closes with the new stock, or with nothing if cancelled.
 */
@Component({
  selector: 'app-adjust-stock-dialog',
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    DecimalPipe,
    MatButtonModule,
    MatDialogModule,
    MatFormFieldModule,
    MatInputModule,
    MatRadioModule,
    ReactiveFormsModule,
  ],
  templateUrl: './adjust-stock-dialog.html',
  styleUrl: './inventory.scss',
})
export class AdjustStockDialog {
  private readonly api = inject(InventoryApi);
  private readonly dialogRef = inject<MatDialogRef<AdjustStockDialog, StockItem>>(MatDialogRef);
  private readonly destroyRef = inject(DestroyRef);
  protected readonly item = inject<StockItem>(MAT_DIALOG_DATA);

  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly form = this.fb.group(
    {
      // No default: adding and removing are both common, so the administrator picks one.
      type: this.fb.control<AdjustmentType | null>(null, Validators.required),
      quantity: [
        '',
        [
          Validators.required,
          wholeNumber,
          Validators.min(1),
          Validators.max(INVENTORY_LIMITS.quantityMax),
        ],
      ],
    },
    { validators: this.withinLimits() },
  );
  protected readonly submitting = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly types = ADJUSTMENT_TYPES;
  protected readonly adjustmentLabel = adjustmentLabel;
  protected readonly fieldError = fieldError;
  protected readonly limits = INVENTORY_LIMITS;

  /** The stock the adjustment would leave, or `null` while the form is not complete. */
  protected resultingStock(): number | null {
    const { type, quantity } = this.form.getRawValue();
    const units = Number(quantity);
    return type === null || quantity === '' || !Number.isSafeInteger(units)
      ? null
      : stockAfter(this.item.stock, type, units);
  }

  protected submit(): void {
    if (this.submitting()) {
      return;
    }
    const { type, quantity } = this.form.getRawValue();
    if (this.form.invalid || type === null) {
      this.form.markAllAsTouched();
      return;
    }
    this.setSubmitting(true);
    this.errorMessage.set(null);
    this.api
      .adjust(this.item.productId, { type, quantity: Number(quantity) })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (updated) => this.dialogRef.close(updated),
        error: (error: unknown) => this.showError(error, type),
      });
  }

  /**
   * The same limits as the API, against the stock shown. Another sale may change it in the
   * meantime, so the API still has the last word (422).
   */
  private withinLimits(): ValidatorFn {
    return (group) => {
      const type: unknown = group.get('type')?.value;
      const units = Number(group.get('quantity')?.value);
      if ((type !== 'INCREASE' && type !== 'DECREASE') || !Number.isSafeInteger(units)) {
        return null;
      }
      const result = stockAfter(this.item.stock, type, units);
      if (result < 0) {
        return { notEnoughStock: true };
      }
      return result > INVENTORY_LIMITS.stockMax ? { overStockMax: true } : null;
    };
  }

  private showError(error: unknown, type: AdjustmentType): void {
    const problem = toProblemDetail(error);
    if (problem.status === 422) {
      this.fail(
        type === 'DECREASE'
          ? 'No hay stock suficiente: puede haber cambiado por una venta. Cierra y vuelve a intentarlo.'
          : 'El stock superaría el máximo permitido.',
      );
    } else if (problem.status === 404) {
      this.fail('El producto ya no existe.');
    } else if (showServerErrors(this.form, problem.fieldErrors)) {
      this.fail(null);
    } else {
      this.fail(problemMessage(problem));
    }
  }

  private fail(message: string | null): void {
    this.errorMessage.set(message);
    this.setSubmitting(false);
  }

  /**
   * While the adjustment is on its way the dialog cannot close (Esc, backdrop or Cancel): the
   * server may apply it anyway, and a closed dialog would leave the list with the old stock.
   */
  private setSubmitting(submitting: boolean): void {
    this.submitting.set(submitting);
    this.dialogRef.disableClose = submitting;
  }
}
