/** `OrderResult` from the backend. Amounts have two decimals; JSON turns them into numbers. */
export interface Order {
  id: string;
  customer: OrderCustomer;
  /** ISO-8601 instant. */
  placedAt: string;
  origin: OrderOrigin;
  lines: OrderLine[];
  discounts: AppliedDiscount[];
  subtotal: number;
  /** The sum of the discounts, from 0 to 100. */
  discountPercentage: number;
  discountAmount: number;
  total: number;
}

export interface OrderCustomer {
  id: string;
  email: string;
  fullName: string;
}

/** `sku` and `name` are the product's when the order was placed, like the price. */
export interface OrderLine {
  productId: string;
  sku: string;
  name: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
}

export interface AppliedDiscount {
  rule: DiscountRule;
  percentage: number;
}

export type OrderOrigin = 'MANUAL' | 'RANDOM';
export type DiscountRule = 'PROMOTION_PERIOD' | 'RANDOM_ORDER' | 'FREQUENT_CUSTOMER';

/** Body of `POST /api/orders`. */
export interface PlaceOrderRequest {
  lines: { productId: string; quantity: number }[];
}

/** An active product as the order page needs it: the public search gives the rest too. */
export interface OrderableProduct {
  id: string;
  sku: string;
  name: string;
  price: number;
}

/** Limits of the backend (`docs/requirements.md`, «Órdenes»). */
export const ORDER_LIMITS = {
  maxLines: 50,
  maxQuantity: 1000,
} as const;

const ORIGIN_LABELS: Readonly<Record<OrderOrigin, string>> = {
  MANUAL: 'Manual',
  RANDOM: 'Aleatoria',
};

const DISCOUNT_LABELS: Readonly<Record<DiscountRule, string>> = {
  PROMOTION_PERIOD: 'Temporada de descuentos',
  RANDOM_ORDER: 'Orden aleatoria',
  FREQUENT_CUSTOMER: 'Cliente frecuente',
};

export function originLabel(origin: OrderOrigin): string {
  return ORIGIN_LABELS[origin];
}

export function discountLabel(rule: DiscountRule): string {
  return DISCOUNT_LABELS[rule];
}
