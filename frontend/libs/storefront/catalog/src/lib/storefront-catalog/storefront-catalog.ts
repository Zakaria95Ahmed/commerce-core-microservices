import {
  ChangeDetectionStrategy,
  Component,
  inject,
} from '@angular/core';

import {
  ButtonComponent,
  CardComponent,
} from '@frontend/ui';

import { CartStateService } from '@frontend/storefront-cart-state';

type ProductArt = 'tech' | 'home' | 'audio' | 'wear';

interface CatalogProduct {
  readonly id: string;
  readonly name: string;
  readonly category: string;
  readonly price: string;
  readonly oldPrice?: string;
  readonly badge?: string;
  readonly icon: string;
  readonly art: ProductArt;
}

@Component({
  selector: 'storefront-catalog',
  standalone: true,
  imports: [
    ButtonComponent,
    CardComponent,
  ],
  templateUrl: './storefront-catalog.html',
  styleUrl: './storefront-catalog.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StorefrontCatalogComponent {
  private readonly cartState = inject(CartStateService);

  readonly products: readonly CatalogProduct[] = [
    {
      id: 'product-1',
      name: 'ساعة ذكية متطورة',
      category: 'إلكترونيات',
      price: '1,249 ج.م.',
      oldPrice: '1,499 ج.م.',
      badge: 'الأكثر مبيعًا',
      icon: '⌚',
      art: 'tech',
    },
    {
      id: 'product-2',
      name: 'مصباح ديكوري عصري',
      category: 'المنزل والمطبخ',
      price: '549 ج.م.',
      oldPrice: '699 ج.م.',
      badge: 'خصم مميز',
      icon: '💡',
      art: 'home',
    },
    {
      id: 'product-3',
      name: 'سماعات لاسلكية',
      category: 'الصوتيات',
      price: '899 ج.م.',
      icon: '🎧',
      art: 'audio',
    },
    {
      id: 'product-4',
      name: 'حقيبة يومية أنيقة',
      category: 'الأزياء',
      price: '749 ج.م.',
      icon: '👜',
      art: 'wear',
    },
  ];

  addToCart(productId: string): void {
    this.cartState.addItem(productId);
  }
}