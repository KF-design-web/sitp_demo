import {
  AfterViewInit,
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  ViewChild,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { API_URL } from '../../core/api-url';
import { LangService } from '../../core/lang.service';

interface RecaptchaConfig {
  siteKey: string;
}

declare global {
  interface Window {
    grecaptcha?: {
      render: (element: HTMLElement, options: Record<string, unknown>) => number;
      reset: (widgetId?: number) => void;
    };
  }
}

let scriptPromise: Promise<void> | null = null;

function loadScript(): Promise<void> {
  if (!scriptPromise) {
    scriptPromise = new Promise<void>((resolve, reject) => {
      const script = document.createElement('script');
      script.src = 'https://www.google.com/recaptcha/api.js?render=explicit';
      script.async = true;
      script.defer = true;
      script.onload = () => resolve();
      script.onerror = () => {
        scriptPromise = null;
        script.remove();
        reject(new Error('reCAPTCHA could not load'));
      };
      document.head.appendChild(script);
    });
  }
  return scriptPromise;
}

@Component({
  selector: 'app-captcha-field',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="flex flex-col gap-1">
      <span class="text-sm font-medium text-ink">{{ t('login.captcha') }}</span>
      @if (loading() && !unavailable()) {
        <p class="text-sm text-muted">{{ t('login.captcha-loading') }}</p>
      }
      <div #host class="min-h-[78px]"></div>
      @if (unavailable()) {
        <p class="text-sm text-error">{{ t('register.captcha-unavailable') }}</p>
      }
      @if (invalid()) {
        <p class="text-sm text-error">{{ t('register.captcha-invalid') }}</p>
      }
    </div>
  `,
})
export class CaptchaField implements AfterViewInit {
  private http = inject(HttpClient);
  private langService = inject(LangService);

  invalid = input<boolean>(false);

  resolved = output<string>();

  readonly unavailable = signal(false);
  readonly loading = signal(true);

  @ViewChild('host', { static: true })
  private host!: ElementRef<HTMLDivElement>;

  private widgetId: number | null = null;

  ngAfterViewInit(): void {
    this.http.get<RecaptchaConfig>(`${API_URL}/auth/captcha-config`).subscribe({
      next: (config) => this.render(config.siteKey),
      error: () => {
        this.loading.set(false);
        this.unavailable.set(true);
      },
    });
  }

  private render(siteKey: string): void {
    if (!siteKey) {
      this.loading.set(false);
      this.unavailable.set(true);
      return;
    }
    loadScript()
      .then(() => this.draw(siteKey))
      .catch(() => {
        this.loading.set(false);
        this.unavailable.set(true);
      });
  }

  private draw(siteKey: string): void {
    let attempts = 0;
    const tick = (): void => {
      if (window.grecaptcha?.render) {
        this.widgetId = window.grecaptcha.render(this.host.nativeElement, {
          sitekey: siteKey,
          callback: (token: string) => this.resolved.emit(token),
          'expired-callback': () => this.resolved.emit(''),
          'error-callback': () => this.resolved.emit(''),
        });
        this.loading.set(false);
        return;
      }
      if (attempts++ < 100) {
        window.setTimeout(tick, 100);
      } else {
        this.loading.set(false);
        this.unavailable.set(true);
      }
    };
    tick();
  }

  refresh(): void {
    this.resolved.emit('');
    if (this.widgetId !== null && window.grecaptcha?.reset) {
      window.grecaptcha.reset(this.widgetId);
    }
  }

  t(key: string): string {
    return this.langService.t(key);
  }
}
