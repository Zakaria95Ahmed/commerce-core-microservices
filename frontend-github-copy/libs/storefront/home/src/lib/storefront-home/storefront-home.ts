import {
  ChangeDetectionStrategy,
  Component,
} from '@angular/core';

import { RouterLink } from '@angular/router';

import { CardComponent } from '@frontend/ui';

@Component({
  selector: 'storefront-home',
  standalone: true,
  imports: [
    RouterLink,
    CardComponent,
  ],
  templateUrl: './storefront-home.html',
  styleUrl: './storefront-home.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StorefrontHomeComponent {
  readonly categories = [
    { id: 'electronics', label: 'الإلكترونيات', icon: '💻' },
    { id: 'home', label: 'المنزل والمطبخ', icon: '🏠' },
    { id: 'audio', label: 'الصوتيات', icon: '🎧' },
    { id: 'fashion', label: 'الأزياء', icon: '👕' },
  ];
}