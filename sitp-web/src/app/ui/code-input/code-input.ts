import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  afterNextRender,
  forwardRef,
  input,
  signal,
  viewChildren,
} from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';

const LENGTH = 6;

@Component({
  selector: 'app-code-input',
  providers: [
    {
      provide: NG_VALUE_ACCESSOR,
      useExisting: forwardRef(() => CodeInput),
      multi: true,
    },
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="flex flex-col gap-1">
      <span class="text-sm font-medium text-ink">{{ label() }}</span>

      <div class="flex gap-2" role="group" [attr.aria-label]="label()">
        @for (digit of digits(); track $index; let i = $index) {
          <input
            #box
            type="text"
            inputmode="numeric"
            autocomplete="one-time-code"
            maxlength="1"
            [value]="digit"
            [disabled]="disabled()"
            [attr.aria-label]="label() + ' — digit ' + (i + 1) + ' of 6'"
            [attr.aria-invalid]="error() && touched() ? true : null"
            (input)="onInput(i, $event)"
            (keydown)="onKeydown(i, $event)"
            (paste)="onPaste($event)"
            (focus)="onFocus($event)"
            (blur)="onBlur()"
            class="h-11 w-10 rounded-xl border bg-surface text-center text-base font-semibold text-ink
                   outline-none transition focus:border-primary focus:ring-2 focus:ring-primary/30
                   disabled:cursor-not-allowed disabled:opacity-60 sm:h-12 sm:w-11 sm:text-lg"
            [class]="error() && touched() ? 'border-error' : 'border-line'"
          />
        }
      </div>

      @if (error() && touched()) {
        <p class="text-sm text-error">{{ error() }}</p>
      } @else if (hint()) {
        <p class="text-sm text-muted">{{ hint() }}</p>
      }
    </div>
  `,
})
export class CodeInput implements ControlValueAccessor {
  readonly label = input('Verification code');
  readonly hint = input('');
  readonly error = input('');

  readonly digits = signal<string[]>(Array.from({ length: LENGTH }, () => ''));
  readonly disabled = signal(false);
  readonly touched = signal(false);

  private readonly boxes = viewChildren<ElementRef<HTMLInputElement>>('box');

  private onChange: (value: string) => void = () => {};
  private onTouched: () => void = () => {};

  constructor() {
    afterNextRender(() => this.focusAt(0));
  }

  writeValue(value: string | null): void {
    const chars = (value ?? '').replace(/\D/g, '').slice(0, LENGTH).split('');
    this.digits.set(Array.from({ length: LENGTH }, (_, i) => chars[i] ?? ''));
  }

  registerOnChange(fn: (value: string) => void): void {
    this.onChange = fn;
  }

  registerOnTouched(fn: () => void): void {
    this.onTouched = fn;
  }

  setDisabledState(isDisabled: boolean): void {
    this.disabled.set(isDisabled);
  }

  onInput(index: number, event: Event): void {
    const raw = (event.target as HTMLInputElement).value.replace(/\D/g, '');
    if (!raw) {
      this.setDigit(index, '');
      return;
    }

    const next = this.digits().slice();
    let cursor = index;
    for (const char of raw.slice(0, LENGTH - index)) {
      next[cursor++] = char;
    }
    this.digits.set(next);
    this.emit();
    this.focusAt(Math.min(cursor, LENGTH - 1));
  }

  onKeydown(index: number, event: KeyboardEvent): void {
    if (event.key === 'Backspace') {
      event.preventDefault();
      if (this.digits()[index]) {
        this.setDigit(index, '');
      } else if (index > 0) {
        this.setDigit(index - 1, '');
        this.focusAt(index - 1);
      }
      return;
    }
    if (event.key === 'ArrowLeft' && index > 0) {
      event.preventDefault();
      this.focusAt(index - 1);
    }
    if (event.key === 'ArrowRight' && index < LENGTH - 1) {
      event.preventDefault();
      this.focusAt(index + 1);
    }
  }

  onPaste(event: ClipboardEvent): void {
    event.preventDefault();
    const chars = (event.clipboardData?.getData('text') ?? '')
      .replace(/\D/g, '')
      .slice(0, LENGTH)
      .split('');
    if (chars.length === 0) {
      return;
    }
    this.digits.set(Array.from({ length: LENGTH }, (_, i) => chars[i] ?? ''));
    this.emit();
    this.focusAt(Math.min(chars.length, LENGTH - 1));
  }

  onFocus(event: FocusEvent): void {
    (event.target as HTMLInputElement).select();
  }

  onBlur(): void {
    this.touched.set(true);
    this.onTouched();
  }

  private setDigit(index: number, value: string): void {
    const next = this.digits().slice();
    next[index] = value;
    this.digits.set(next);
    this.emit();
    if (value) {
      this.focusAt(Math.min(index + 1, LENGTH - 1));
    }
  }

  private emit(): void {
    this.onChange(this.digits().join(''));
  }

  private focusAt(index: number): void {
    queueMicrotask(() => {
      const box = this.boxes()[index]?.nativeElement;
      box?.focus();
      box?.select();
    });
  }
}
