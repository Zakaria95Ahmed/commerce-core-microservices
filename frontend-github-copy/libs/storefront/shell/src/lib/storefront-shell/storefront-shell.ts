import {
  ChangeDetectionStrategy,
  Component,
  input,
} from '@angular/core';

import {
  RouterLink,
  RouterLinkActive,
} from '@angular/router';

@Component({
  selector: 'storefront-shell',
  standalone: true,
  imports: [
    RouterLink,
    RouterLinkActive,
  ],
  templateUrl: './storefront-shell.html',
  styleUrl: './storefront-shell.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StorefrontShell {
  readonly cartCount = input(0);
}