/** A row of `GET /api/audit`, most recent first. */
export interface AuditRecord {
  id: string;
  /** ISO-8601 instant. */
  occurredAt: string;
  /** `null` when the system acted (the first administrator) or nobody was signed in. */
  actorId: string | null;
  actorEmail: string | null;
  action: AuditAction;
  targetType: AuditTargetType | null;
  targetId: string | null;
  /** Texts that depend on the action, such as `{ "quantity": "5" }`; empty if there are none. */
  details: Record<string, string>;
}

export const AUDIT_ACTIONS = [
  'USER_REGISTERED',
  'USER_CREATED',
  'USER_ENABLED',
  'USER_DISABLED',
  'LOGIN_SUCCEEDED',
  'LOGIN_FAILED',
  'PRODUCT_CREATED',
  'PRODUCT_UPDATED',
  'PRODUCT_ACTIVATED',
  'PRODUCT_DEACTIVATED',
  'STOCK_ADJUSTED',
  'ORDER_PLACED',
] as const;

export type AuditAction = (typeof AUDIT_ACTIONS)[number];
export type AuditTargetType = 'USER' | 'PRODUCT' | 'ORDER';

const ACTION_LABELS: Readonly<Record<AuditAction, string>> = {
  USER_REGISTERED: 'Registro de cliente',
  USER_CREATED: 'Usuario creado',
  USER_ENABLED: 'Usuario activado',
  USER_DISABLED: 'Usuario desactivado',
  LOGIN_SUCCEEDED: 'Inicio de sesión',
  LOGIN_FAILED: 'Inicio de sesión fallido',
  PRODUCT_CREATED: 'Producto creado',
  PRODUCT_UPDATED: 'Producto editado',
  PRODUCT_ACTIVATED: 'Producto activado',
  PRODUCT_DEACTIVATED: 'Producto desactivado',
  STOCK_ADJUSTED: 'Ajuste de stock',
  ORDER_PLACED: 'Orden creada',
};

export function actionLabel(action: AuditAction): string {
  return ACTION_LABELS[action];
}

const TARGET_PATHS: Readonly<Record<AuditTargetType, string>> = {
  USER: '/users',
  PRODUCT: '/products',
  ORDER: '/orders',
};

const TARGET_LABELS: Readonly<Record<AuditTargetType, string>> = {
  USER: 'Usuario',
  PRODUCT: 'Producto',
  ORDER: 'Orden',
};

/** Where the target of an entry is shown, or `null` if the entry has none. */
export function targetLink(record: AuditRecord): string[] | null {
  return record.targetType === null || record.targetId === null
    ? null
    : [TARGET_PATHS[record.targetType], record.targetId];
}

export function targetLabel(type: AuditTargetType): string {
  return TARGET_LABELS[type];
}

/** The details of an entry sorted by key, so every row lists them in the same order. */
export function detailsOf(record: AuditRecord): { key: string; value: string }[] {
  return Object.entries(record.details)
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([key, value]) => ({ key, value }));
}
