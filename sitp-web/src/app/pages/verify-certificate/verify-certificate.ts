import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import {
  PublicCertificate,
  PublicCertificateService,
} from '../../certificates/certificate.service';
import { LangService } from '../../core/lang.service';
import { BRAND } from '../../core/brand';
import { Button } from '../../ui/button/button';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';

@Component({
  selector: 'app-verify-certificate-page',
  imports: [RouterLink, Button, ErrorSlip, InfinityLoader],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-3xl px-4 py-8">
      @if (loading()) {
        <app-infinity-loader />
      } @else if (notFound()) {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <h1 class="text-lg font-semibold text-ink">{{ t('verify.notFoundTitle') }}</h1>
          <p class="mt-2 text-sm text-muted">{{ t('verify.notFoundText') }}</p>
          <div class="mt-6">
            <a
              routerLink="/"
              class="inline-flex items-center rounded-xl bg-primary px-5 py-3 text-sm font-semibold text-white hover:bg-primary-dark"
            >{{ t('verify.home') }}</a>
          </div>
        </div>
      } @else if (error()) {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <app-error-slip [message]="t('error.unreachable')" />
        </div>
      } @else if (certificate(); as c) {
        <div class="print-hidden mb-4 flex flex-wrap items-center justify-between gap-3">
          <span
            class="rounded-full px-3 py-1 text-xs font-semibold"
            [class]="c.valid ? 'bg-green-100 text-green-700' : 'bg-red-100 text-red-700'"
          >{{ c.valid ? t('verify.valid') : t('verify.invalid') }}</span>
          <app-button type="button" variant="secondary" compact (click)="print()">
            {{ t('verify.print') }}
          </app-button>
        </div>

        <article class="rounded-2xl border-2 border-primary/30 bg-surface px-8 py-10 text-center shadow-card sm:px-14">
          <div class="flex items-center justify-center gap-4">
            @if (showAppLogo(c)) {
              <img
                [src]="brand.logoPath"
                alt=""
                class="h-12 w-auto max-w-[180px] object-contain"
              />
            }
            @if (showCompanyLogo(c)) {
              <img
                [src]="c.logoUrl"
                alt=""
                class="h-12 w-auto max-w-[180px] object-contain"
              />
            }
          </div>
          <p class="mt-5 text-xs font-semibold uppercase tracking-[0.2em] text-muted">{{ c.institutionLine }}</p>
          <h1 class="mt-6 text-2xl font-bold text-ink sm:text-3xl">{{ c.certificateTitle }}</h1>

          <p class="mt-8 text-sm text-muted">{{ t('verify.awarded') }}</p>
          <p class="mt-2 border-b border-line pb-3 text-3xl font-bold text-primary">{{ c.holderName }}</p>

          <p class="mt-8 text-sm text-muted">{{ t('verify.completed') }}</p>
          <p class="mt-1 text-lg font-semibold text-ink">{{ c.courseTitle }}</p>

          <p class="mt-6 text-sm text-muted">{{ t('verify.issuedOn') }} {{ date(c.issuedAt) }}</p>

          <div class="mt-12 flex flex-col items-center">
            @if (c.signatureUrl) {
              <img
                [src]="c.signatureUrl"
                alt=""
                class="h-14 w-auto max-w-[220px] object-contain"
              />
            } @else {
              <span class="h-10 w-32 border-b border-line" aria-hidden="true"></span>
            }
            <p class="mt-2 text-base font-semibold text-ink">{{ c.signatoryName }}</p>
            <p class="text-xs text-muted">{{ c.signatoryTitle }}</p>
          </div>

          @if (c.footerNote) {
            <p class="mt-8 text-xs text-muted">{{ c.footerNote }}</p>
          }

          <p class="mt-8 border-t border-line pt-4 font-mono text-[11px] tracking-wide text-muted">
            {{ c.serial }}
          </p>
          <p class="mt-1 text-[11px] text-muted">{{ t('verify.hint') }}</p>
        </article>
      }
    </section>
  `,
  styles: [
    `
      @media print {
        :host {
          display: block;
        }
      }
    `,
  ],
})
export class VerifyCertificatePage implements OnInit {
  private route = inject(ActivatedRoute);
  private service = inject(PublicCertificateService);
  private langService = inject(LangService);

  protected readonly brand = BRAND;

  readonly certificate = signal<PublicCertificate | null>(null);
  readonly loading = signal(true);
  readonly notFound = signal(false);
  readonly error = signal(false);

  ngOnInit(): void {
    this.route.paramMap.subscribe((params) => {
      const serial = params.get('serial');
      if (!serial) {
        this.loading.set(false);
        this.notFound.set(true);
        return;
      }
      this.load(serial);
    });
  }

  t(key: string): string {
    return this.langService.t(key);
  }

  date(value: string): string {
    return new Date(value).toLocaleDateString();
  }

  showAppLogo(certificate: PublicCertificate): boolean {
    return certificate.logoMode !== 'COMPANY_ONLY' || !certificate.logoUrl;
  }

  showCompanyLogo(certificate: PublicCertificate): boolean {
    return !!certificate.logoUrl && certificate.logoMode !== 'APP_ONLY';
  }

  print(): void {
    window.print();
  }

  private load(serial: string): void {
    this.loading.set(true);
    this.notFound.set(false);
    this.error.set(false);
    this.service.get(serial).subscribe({
      next: (certificate) => {
        this.certificate.set(certificate);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        if (err?.status === 404) {
          this.notFound.set(true);
        } else {
          this.error.set(true);
        }
      },
    });
  }
}
