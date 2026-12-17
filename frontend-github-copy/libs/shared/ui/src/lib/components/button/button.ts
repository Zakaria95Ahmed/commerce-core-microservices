import {
  ChangeDetectionStrategy,
  Component,
  input,
} from '@angular/core';

export type ButtonVariant =
  | 'primary'
  | 'secondary'
  | 'outline'
  | 'ghost'
  | 'danger';

export type ButtonSize = 'sm' | 'md' | 'lg';

export type ButtonType = 'button' | 'submit' | 'reset';

@Component({
  selector: 'ec-button',
  standalone: true,
  templateUrl: './button.html',
  styleUrl: './button.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ButtonComponent {
  readonly variant = input<ButtonVariant>('primary');

  readonly size = input<ButtonSize>('md');

  readonly type = input<ButtonType>('button');

  readonly disabled = input(false);

  readonly loading = input(false);

  readonly fullWidth = input(false);

  readonly ariaLabel = input<string | undefined>(undefined);
}