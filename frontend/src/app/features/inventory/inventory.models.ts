/** `StockResult` from the backend: the stock of one product. */
export interface StockItem {
  productId: string;
  sku: string;
  name: string;
  active: boolean;
  stock: number;
}

export const ADJUSTMENT_TYPES = ['INCREASE', 'DECREASE'] as const;
export type AdjustmentType = (typeof ADJUSTMENT_TYPES)[number];

/** Body of `POST /api/inventory/{productId}/adjustments` (`AdjustStockRequest`). */
export interface AdjustStockRequest {
  type: AdjustmentType;
  quantity: number;
}

/** Limits of the backend (`docs/requirements.md`, «Inventario»). */
export const INVENTORY_LIMITS = {
  quantityMax: 1_000_000,
  stockMax: 1_000_000_000,
} as const;

const ADJUSTMENT_LABELS: Readonly<Record<AdjustmentType, string>> = {
  INCREASE: 'Sumar unidades',
  DECREASE: 'Restar unidades',
};

export function adjustmentLabel(type: AdjustmentType): string {
  return ADJUSTMENT_LABELS[type];
}

/** The stock after an adjustment, to preview it before sending. */
export function stockAfter(stock: number, type: AdjustmentType, quantity: number): number {
  return type === 'INCREASE' ? stock + quantity : stock - quantity;
}
