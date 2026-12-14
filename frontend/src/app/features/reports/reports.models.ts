/** A row of `GET /api/reports/active-products`: active products by name, with their stock. */
export interface ActiveProductRow {
  productId: string;
  sku: string;
  name: string;
  category: string;
  price: number;
  stock: number;
}

/**
 * A row of `GET /api/reports/top-selling-products`: by units sold, inactive products included.
 * `revenue` is quantity × unit price, before the order discount.
 */
export interface TopSellingProductRow {
  /** From 1. */
  rank: number;
  productId: string;
  sku: string;
  name: string;
  active: boolean;
  unitsSold: number;
  orders: number;
  revenue: number;
}

/** A row of `GET /api/reports/top-customers`: by number of orders; `totalSpent` after discounts. */
export interface TopCustomerRow {
  /** From 1. */
  rank: number;
  customerId: string;
  email: string;
  fullName: string;
  orders: number;
  totalSpent: number;
}
