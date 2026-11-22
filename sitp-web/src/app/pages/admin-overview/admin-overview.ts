import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  LucideAngularModule,
  ClipboardList,
  CreditCard,
  Ticket,
  Users,
} from 'lucide-angular';
import { LangService } from '../../core/lang.service';

@Component({
  selector: 'app-admin-overview-page',
  imports: [RouterLink, LucideAngularModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl px-8 py-10 md:px-4">
      <p class="text-xs font-semibold uppercase tracking-wide text-accent-dark">
        {{ t('admin.eyebrow') }}
      </p>
      <h1 class="mt-2 text-[28px] font-bold text-ink">{{ t('admin.title') }}</h1>
      <p class="mt-2 max-w-2xl text-sm text-muted">{{ t('admin.text') }}</p>

      <div class="mt-8 grid gap-4 sm:grid-cols-2">
        @for (card of cards; track card.path) {
          <a
            [routerLink]="card.path"
            class="group rounded-xl border border-line bg-surface p-5 shadow-card transition-colors hover:border-primary focus:outline-none focus:ring-2 focus:ring-primary"
          >
            <span class="flex h-10 w-10 items-center justify-center rounded-lg bg-primary-soft text-primary">
              <lucide-icon [img]="card.icon" [size]="20" />
            </span>
            <h2 class="mt-4 text-base font-semibold text-ink group-hover:text-primary">
              {{ t(card.titleKey) }}
            </h2>
            <p class="mt-1 text-sm text-muted">{{ t(card.textKey) }}</p>
            <p class="mt-4 text-xs font-semibold text-accent-dark">{{ t('admin.open') }} →</p>
          </a>
        }
      </div>

      <p class="mt-8 rounded-lg border border-dashed border-line bg-surface p-4 text-xs text-muted">
        {{ t('admin.note') }}
      </p>
    </section>
  `,
})
export class AdminOverviewPage {
  private readonly lang = inject(LangService);

  protected t(key: string): string {
    return this.lang.t(key);
  }

  protected readonly cards = [
    {
      path: '/admin/courses/review',
      titleKey: 'admin.reviewTitle',
      textKey: 'admin.reviewText',
      icon: ClipboardList,
    },
    {
      path: '/admin/payments',
      titleKey: 'admin.paymentsTitle',
      textKey: 'admin.paymentsText',
      icon: CreditCard,
    },
    {
      path: '/admin/codes',
      titleKey: 'admin.codesTitle',
      textKey: 'admin.codesText',
      icon: Ticket,
    },
    {
      path: '/admin/users',
      titleKey: 'admin.usersTitle',
      textKey: 'admin.usersText',
      icon: Users,
    },
  ];

  protected readonly ClipboardList = ClipboardList;
  protected readonly CreditCard = CreditCard;
  protected readonly Ticket = Ticket;
  protected readonly Users = Users;
}
