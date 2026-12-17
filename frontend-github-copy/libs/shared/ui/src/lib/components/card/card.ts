import {
  ChangeDetectionStrategy,
  Component,
  input,
} from '@angular/core';

export type CardVariant = 'surface' | 'outlined' | 'elevated';

export type CardPadding = 'none' | 'sm' | 'md' | 'lg';

@Component({
  selector: 'ec-card',
  standalone: true,
  templateUrl: './card.html',
  styleUrl: './card.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CardComponent {
  readonly variant = input<CardVariant>('surface');

  readonly padding = input<CardPadding>('md');
}