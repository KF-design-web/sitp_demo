import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  effect,
  inject,
  input,
  signal,
} from '@angular/core';
import { formatXaf } from '../../courses/format-xaf';

@Component({
  selector: 'app-count-up',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `{{ display() }}`,
})
export class CountUp {
  readonly value = input.required<number>();
  readonly format = input<'number' | 'currency'>('number');
  readonly locale = input('en-GB');

  private readonly shown = signal(0);
  private current = 0;
  private frame: number | null = null;
  private readonly destroyRef = inject(DestroyRef);

  constructor() {
    effect(() => {
      this.animateTo(Number(this.value() ?? 0));
    });
    this.destroyRef.onDestroy(() => this.cancel());
  }

  protected display(): string {
    const value = this.shown();
    if (this.format() === 'currency') {
      return formatXaf(Math.round(value));
    }
    return Math.round(value).toLocaleString(this.locale());
  }

  private animateTo(target: number): void {
    this.cancel();

    const reduced =
      typeof window !== 'undefined'
      && window.matchMedia('(prefers-reduced-motion: reduce)').matches;

    if (reduced || target === this.current) {
      this.current = target;
      this.shown.set(target);
      return;
    }

    const from = this.current;
    const delta = target - from;
    const startedAt = performance.now();
    const duration = 650;

    const step = (now: number) => {
      const progress = Math.min(1, (now - startedAt) / duration);
      const eased = 1 - Math.pow(1 - progress, 3);
      const next = from + delta * eased;
      this.current = next;
      this.shown.set(next);
      if (progress < 1) {
        this.frame = requestAnimationFrame(step);
      } else {
        this.current = target;
        this.shown.set(target);
        this.frame = null;
      }
    };

    this.frame = requestAnimationFrame(step);
  }

  private cancel(): void {
    if (this.frame !== null) {
      cancelAnimationFrame(this.frame);
      this.frame = null;
    }
  }
}
