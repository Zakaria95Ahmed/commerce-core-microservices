import {
  ChangeDetectionStrategy,
  Component,
  inject,
} from '@angular/core';

import { RouterOutlet } from '@angular/router';

import { StorefrontShell } from '@frontend/storefront-shell';
import { CartStateService } from '@frontend/storefront-cart-state';

@Component({
  imports: [
    RouterOutlet,
    StorefrontShell,
  ],
  selector: 'storefront-root',
  templateUrl: './app.html',
  styleUrl: './app.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class App {
  readonly cartState = inject(CartStateService);
}