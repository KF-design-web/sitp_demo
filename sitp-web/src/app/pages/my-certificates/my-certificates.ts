import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MyCertificate, PublicCertificateService } from '../../certificates/certificate.service';
import { LangService } from '../../core/lang.service';
import { Button } from '../../ui/button/button';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';

@Component({
  selector: 'app-my-certificates-page',
  imports: [RouterLink, Button, ErrorSlip, InfinityLoader],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto mt-8 max-w-4xl px-4">
      <header>
        <h1 class="text-[28px] font-bold text-ink">{{ t('myCerts.title') }}</h1>
        <p class="mt-1 text-sm text-muted">{{ t('myCerts.text') }}</p>
      </header>

      <div class="mt-4">
        <app-error-slip [message]="error()" />
      </div>

      @if (loading()) {
        <div class="mt-10">
          <app-infinity-loader [label]="t('myCerts.loading')" />
        </div>
      } @else if (certificates().length === 0) {
        <div class="mx-auto mt-10 max-w-xl rounded-xl border border-dashed border-line bg-surface p-10 text-center">
          <p class="text-base font-medium text-ink">{{ t('myCerts.emptyTitle') }}</p>
          <p class="mt-1 text-sm text-muted">{{ t('myCerts.emptyText') }}</p>
          <app-button variant="primary" compact routerLink="/my-learning" class="mt-4">
            {{ t('myCerts.emptyCta') }}
          </app-button>
        </div>
      } @else {
        <div class="mt-6 overflow-x-auto rounded-xl border border-line bg-surface">
          <table class="w-full min-w-[640px] text-left text-sm">
            <thead class="border-b border-line bg-bg text-xs uppercase tracking-wide text-muted">
              <tr>
                <th class="px-4 py-3">{{ t('myCerts.course') }}</th>
                <th class="px-4 py-3">{{ t('myCerts.serial') }}</th>
                <th class="px-4 py-3">{{ t('myCerts.issued') }}</th>
                <th class="px-4 py-3"></th>
              </tr>
            </thead>
            <tbody>
              @for (row of certificates(); track row.id) {
                <tr class="border-b border-line last:border-0">
                  <td class="px-4 py-3 font-medium text-ink">{{ row.courseTitle }}</td>
                  <td class="px-4 py-3 font-mono text-xs text-muted">{{ row.serial }}</td>
                  <td class="px-4 py-3 text-muted">{{ date(row.issuedAt) }}</td>
                  <td class="px-4 py-3 text-right">
                    <a
                      [routerLink]="['/verify', row.serial]"
                      class="text-xs font-semibold text-primary hover:underline"
                    >{{ t('myCerts.view') }}</a>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        <p class="mt-3 text-xs text-muted">{{ t('myCerts.hint') }}</p>
      }
    </section>
  `,
})
export class MyCertificatesPage implements OnInit {
  private service = inject(PublicCertificateService);
  private langService = inject(LangService);

  readonly certificates = signal<MyCertificate[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');

  ngOnInit(): void {
    this.service.mine().subscribe({
      next: (rows) => {
        this.certificates.set(rows);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(this.langService.tApiError(err?.error?.message));
      },
    });
  }

  t(key: string): string {
    return this.langService.t(key);
  }

  date(value: string): string {
    return new Date(value).toLocaleDateString();
  }
}
