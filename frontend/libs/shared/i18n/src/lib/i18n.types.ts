export type SupportedLocale = 'ar' | 'en';
export type TextDirection = 'rtl' | 'ltr';

export type OrderStatus =
  | 'PLACED'
  | 'PROCESSING'
  | 'QUALITY_CHECK'
  | 'DISPATCHED'
  | 'DELIVERED'
  | 'CANCELLED'
  | 'RETURNED';

export type PaymentStatus =
  | 'PENDING'
  | 'PAID'
  | 'FAILED'
  | 'REFUNDED'
  | 'COD_PENDING';

export type ProductFlagKey = 'BEST_DEAL' | 'AD_ONE' | 'FEATURED' | 'TRENDING';

export type ApiErrorCode =
  | 'PRODUCT_FLAG_LIMIT_REACHED'
  | 'MEDIA_IN_USE'
  | 'CATEGORY_NOT_EMPTY'
  | 'OUT_OF_STOCK'
  | 'INVALID_CREDENTIALS'
  | 'UNAUTHORIZED'
  | 'FORBIDDEN'
  | 'SESSION_EXPIRED'
  | 'NETWORK_ERROR'
  | 'VALIDATION_FAILED'
  | 'SKU_ALREADY_EXISTS'
  | 'SLUG_ALREADY_EXISTS'
  | 'PRODUCT_NOT_FOUND'
  | 'CATEGORY_NOT_FOUND'
  | 'PRODUCT_DELETED'
  | 'OPTIMISTIC_LOCK_CONFLICT'
  | 'CATEGORY_SLUG_ALREADY_EXISTS'
  | 'CATEGORY_DELETED'
  | 'BRAND_NOT_FOUND'
  | 'BRAND_SLUG_ALREADY_EXISTS'
  | 'BRAND_DELETED'
  | 'BRAND_NOT_EMPTY'
  | 'ORDER_NOT_FOUND'
  | 'ORDER_DELETED'
  | 'INVALID_ORDER_TRANSITION'
  | 'USERNAME_EXISTS'
  | 'EMAIL_EXISTS'
  | 'PASSWORD_MISMATCH'
  | 'ACCOUNT_LOCKED'
  | 'INVALID_PASSWORD'
  | 'ITEM_NOT_IN_TRASH'
  | 'INVALID_RESET_TOKEN'
  | 'RATE_LIMIT_EXCEEDED'
  | 'OVERRIDE_NOT_FOUND'
  | 'UNEXPECTED_ERROR';

export type Widen<T> = {
  readonly [K in keyof T]: T[K] extends string
    ? string
    : T[K] extends Record<string, unknown>
      ? Widen<T[K]>
      : T[K];
};

type DotPrefix<P extends string, K extends string> = P extends '' ? K : `${P}.${K}`;

export type NestedKeyOf<T, Prefix extends string = ''> = {
  [K in keyof T & string]: T[K] extends string
    ? DotPrefix<Prefix, K>
    : T[K] extends Record<string, unknown>
      ? NestedKeyOf<T[K], DotPrefix<Prefix, K>>
      : never;
}[keyof T & string];

export type TranslationParams = Record<string, string | number>;