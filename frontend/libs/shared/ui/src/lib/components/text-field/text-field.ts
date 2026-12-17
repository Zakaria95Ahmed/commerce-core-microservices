import {
  ChangeDetectionStrategy,
  Component,
  computed,
  forwardRef,
  input,
  signal,
} from '@angular/core';

import {
  ControlValueAccessor,
  NG_VALUE_ACCESSOR,
} from '@angular/forms';

export type TextFieldType =
  | 'text'
  | 'email'
  | 'password'
  | 'search'
  | 'tel'
  | 'url'
  | 'number';

export type TextFieldInputMode =
  | 'none'
  | 'text'
  | 'tel'
  | 'url'
  | 'email'
  | 'numeric'
  | 'decimal'
  | 'search';

@Component({
  selector: 'ec-text-field',
  standalone: true,
  templateUrl: './text-field.html',
  styleUrl: './text-field.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
  providers: [
    {
      provide: NG_VALUE_ACCESSOR,
      useExisting: forwardRef(() => TextFieldComponent),
      multi: true,
    },
  ],
})
export class TextFieldComponent implements ControlValueAccessor {
  readonly id = input.required<string>();

  readonly label = input.required<string>();

  readonly type = input<TextFieldType>('text');

  readonly inputMode = input<TextFieldInputMode | undefined>(undefined);

  readonly placeholder = input('');

  readonly autocomplete = input('off');

  readonly hint = input('');

  readonly errorMessage = input('');

  readonly required = input(false);

  readonly invalid = input(false);

  readonly disabled = input(false);

  readonly readOnly = input(false);

  readonly value = signal('');

  readonly formDisabled = signal(false);

  readonly describedBy = computed(() => {
    if (this.invalid() && this.errorMessage().trim()) {
      return `${this.id()}-error`;
    }

    if (this.hint().trim()) {
      return `${this.id()}-hint`;
    }

    return null;
  });

  private onChange: (value: string) => void = () => undefined;

  private onTouched: () => void = () => undefined;

  writeValue(value: unknown): void {
    this.value.set(value == null ? '' : String(value));
  }

  registerOnChange(fn: (value: string) => void): void {
    this.onChange = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onTouched = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    this.formDisabled.set(isDisabled);
  }

  handleInput(event: Event): void {
    const target = event.target as HTMLInputElement | null;

    if (!target) {
      return;
    }

    const newValue = target.value;

    this.value.set(newValue);
    this.onChange(newValue);
  }

  handleBlur(): void {
    this.onTouched();
  }
}