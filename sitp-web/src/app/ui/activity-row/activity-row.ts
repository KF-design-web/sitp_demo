import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import {
  BookOpen,
  Check,
  Circle,
  CreditCard,
  FolderPlus,
  KeyRound,
  LogIn,
  LogOut,
  LucideAngularModule,
  MailCheck,
  Pencil,
  Plus,
  Ticket,
  Trash2,
  UserPlus,
  X,
} from 'lucide-angular';
import { ActivityRow } from '../../admin/admin.models';
import { LangService } from '../../core/lang.service';

@Component({
  selector: 'app-activity-row',
  imports: [LucideAngularModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="flex items-start gap-3 px-4 py-3">
      <span
        class="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-primary-soft text-primary"
        aria-hidden="true"
      >
        <lucide-icon [img]="icon()" [size]="15" />
      </span>
      <div class="min-w-0 flex-1">
        <div class="flex flex-wrap items-baseline gap-x-2 gap-y-1">
          <span class="text-sm font-semibold text-ink">{{ label() }}</span>
          @if (row().targetLabel) {
            <span class="truncate text-sm text-muted">{{ row().targetLabel }}</span>
          }
          @if (row().source === 'EARLIER') {
            <span class="rounded-full bg-paper px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-muted">
              {{ t('activity.earlier') }}
            </span>
          }
        </div>
        @if (row().detail) {
          <p class="mt-0.5 text-xs text-muted">{{ row().detail }}</p>
        }
        <p class="mt-1 text-[11px] text-muted">
          <span [class.italic]="!row().actorName">{{ actor() }}</span>
          @if (row().actorRole) {
            <span> · {{ role() }}</span>
          }
          <span> · {{ when() }}</span>
        </p>
      </div>
    </div>
  `,
})
export class ActivityRowView {
  readonly row = input.required<ActivityRow>();

  private readonly lang = inject(LangService);

  protected readonly label = computed(() => {
    const key = `activity.action.${this.row().action}`;
    const translated = this.lang.t(key);
    return translated === key ? this.row().action.replaceAll('_', ' ') : translated;
  });

  protected readonly actor = computed(
    () => this.row().actorName ?? this.lang.t('activity.actor-unknown')
  );

  protected readonly role = computed(() => {
    const role = this.row().actorRole;
    if (!role) {
      return '';
    }
    const key = `role.${role}`;
    const translated = this.lang.t(key);
    return translated === key ? role : translated;
  });

  protected readonly when = computed(() =>
    new Date(this.row().createdAt).toLocaleString(
      this.lang.lang() === 'fr' ? 'fr-FR' : 'en-GB',
      { dateStyle: 'medium', timeStyle: 'short' }
    )
  );

  protected readonly icon = computed(() => {
    switch (this.row().action) {
      case 'COURSE_APPROVED':
      case 'PAYMENT_APPROVED':
        return Check;
      case 'COURSE_REJECTED':
      case 'PAYMENT_REJECTED':
        return X;
      case 'COURSE_CREATED':
      case 'COURSE_UPDATED':
      case 'COURSE_SUBMITTED':
        return BookOpen;
      case 'COURSE_DELETED':
      case 'CHAPTER_DELETED':
      case 'QUIZ_DELETED':
      case 'CODING_EXERCISE_DELETED':
      case 'EXAM_DELETED':
      case 'CATEGORY_DELETED':
        return Trash2;
      case 'CHAPTER_CREATED':
      case 'CODE_MINTED':
        return Plus;
      case 'CHAPTER_UPDATED':
      case 'QUIZ_UPDATED':
      case 'CODING_EXERCISE_UPDATED':
      case 'EXAM_UPDATED':
      case 'CATEGORY_RENAMED':
      case 'USER_PROFILE_UPDATED':
        return Pencil;
      case 'CATEGORY_CREATED':
      case 'COURSE_CATEGORISED':
        return FolderPlus;
      case 'CODE_REDEEMED':
      case 'CODE_REVOKED':
        return Ticket;
      case 'PAYMENT_SUBMITTED':
        return CreditCard;
      case 'USER_REGISTERED':
        return UserPlus;
      case 'USER_VERIFIED':
        return MailCheck;
      case 'USER_PASSWORD_RESET':
        return KeyRound;
      case 'LOGIN':
        return LogIn;
      case 'LOGOUT':
        return LogOut;
      default:
        return Circle;
    }
  });

  protected t(key: string): string {
    return this.lang.t(key);
  }
}
