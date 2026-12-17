import {
  computed,
  Injectable,
  signal,
} from '@angular/core';

export interface CartItem {
  readonly productId: string;
  readonly quantity: number;
}

@Injectable({
  providedIn: 'root',
})
export class CartStateService {
  private readonly cartItemsState = signal<readonly CartItem[]>([]);

  readonly items = this.cartItemsState.asReadonly();

  readonly itemCount = computed(() =>
    this.cartItemsState().reduce(
      (total, item) => total + item.quantity,
      0,
    ),
  );

  readonly distinctProductCount = computed(
    () => this.cartItemsState().length,
  );

  addItem(productId: string, quantity = 1): void {
    const normalizedId = productId.trim();

    if (!normalizedId || !Number.isFinite(quantity) || quantity <= 0) {
      return;
    }

    const normalizedQuantity = Math.trunc(quantity);

    if (normalizedQuantity <= 0) {
      return;
    }

    this.cartItemsState.update((items) => {
      const existingItem = items.find(
        (item) => item.productId === normalizedId,
      );

      if (!existingItem) {
        return [
          ...items,
          {
            productId: normalizedId,
            quantity: normalizedQuantity,
          },
        ];
      }

      return items.map((item) =>
        item.productId === normalizedId
          ? {
              ...item,
              quantity: item.quantity + normalizedQuantity,
            }
          : item,
      );
    });
  }

  setQuantity(productId: string, quantity: number): void {
    const normalizedId = productId.trim();

    if (!normalizedId || !Number.isFinite(quantity)) {
      return;
    }

    if (quantity <= 0) {
      this.removeItem(normalizedId);
      return;
    }

    const normalizedQuantity = Math.trunc(quantity);

    if (normalizedQuantity <= 0) {
      this.removeItem(normalizedId);
      return;
    }

    this.cartItemsState.update((items) =>
      items.map((item) =>
        item.productId === normalizedId
          ? {
              ...item,
              quantity: normalizedQuantity,
            }
          : item,
      ),
    );
  }

  removeItem(productId: string): void {
    this.cartItemsState.update((items) =>
      items.filter((item) => item.productId !== productId),
    );
  }

  clear(): void {
    this.cartItemsState.set([]);
  }
}