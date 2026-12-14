/** `ProductResult` from the backend. */
export interface Product {
  id: string;
  sku: string;
  name: string;
  description: string | null;
  category: string;
  /** Two decimals in the backend; JSON turns it into a plain number. */
  price: number;
  active: boolean;
  /** ISO-8601 instant. */
  createdAt: string;
}

/** Body of `POST /api/products` (`ProductRequest` in the backend). */
export interface CreateProductRequest {
  sku: string;
  name: string;
  description: string | null;
  category: string;
  price: number;
  initialStock: number;
}

/** Body of `PUT /api/products/{id}`: the SKU and the stock do not change here. */
export type UpdateProductRequest = Omit<CreateProductRequest, 'sku' | 'initialStock'>;

export const PRODUCT_SORTS = ['NAME', 'PRICE_ASC', 'PRICE_DESC', 'NEWEST'] as const;
export type ProductSort = (typeof PRODUCT_SORTS)[number];

export const PRODUCT_STATUSES = ['ACTIVE', 'INACTIVE', 'ANY'] as const;
export type ProductStatus = (typeof PRODUCT_STATUSES)[number];

const SORT_LABELS: Readonly<Record<ProductSort, string>> = {
  NAME: 'Nombre',
  PRICE_ASC: 'Precio: de menor a mayor',
  PRICE_DESC: 'Precio: de mayor a menor',
  NEWEST: 'Más recientes',
};

const STATUS_LABELS: Readonly<Record<ProductStatus, string>> = {
  ACTIVE: 'Activos',
  INACTIVE: 'Inactivos',
  ANY: 'Todos',
};

export function sortLabel(sort: ProductSort): string {
  return SORT_LABELS[sort];
}

export function statusLabel(status: ProductStatus): string {
  return STATUS_LABELS[status];
}

/** Limits of the backend request DTOs, repeated so the forms warn before sending. */
export const PRODUCT_LIMITS = {
  skuMaxLength: 40,
  nameMaxLength: 150,
  descriptionMaxLength: 2000,
  categoryMaxLength: 60,
  initialStockMax: 1_000_000,
} as const;

/** Like `Sku` in the backend, which also turns it to upper case: 2 to 40 letters, digits or hyphens. */
export const SKU_PATTERN = /^[A-Za-z0-9][A-Za-z0-9-]{1,39}$/;
