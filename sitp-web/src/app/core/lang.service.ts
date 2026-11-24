import { Injectable, signal } from '@angular/core';
import { contentFr, i18n, Lang, LANG_STORAGE_KEY } from './i18n';

@Injectable({ providedIn: 'root' })
export class LangService {

  private static readonly API_KEYS: Record<string, string> = {
    'Invalid or expired code.': 'error.400-code',
    'This code has already been used.': 'error.api.code-used',
    'This code was revoked.': 'error.api.code-revoked',
    'You already have access to this course.': 'error.api.already-held',
    'Access denied.': 'error.api.access-denied',
    'Course not found.': 'error.api.course-not-found',
    'Count must be between 1 and 500.': 'error.api.count-bounds',
    'Intern codes need a validity between 1 and 3650 days.': 'error.api.validity-bounds',
    'Not authenticated.': 'error.api.not-authenticated',
    'Unexpected server error.': 'error.api.unexpected',
    'Only outsiders submit payment proofs.': 'error.api.proof-outsiders-only',
    'This course is free for interns. It cannot be bought.': 'error.api.proof-intern-free',
    'A payment proof is already waiting verification for this course.': 'error.api.proof-already-pending',
    'This payment proof was already decided.': 'error.api.proof-already-decided',
    'Payment proof not found.': 'error.api.proof-not-found',
    'The receipt file is required.': 'error.api.receipt-required',
    'Receipt storage is unavailable.': 'error.api.receipt-storage',
    'Unknown payment method. Pick one from the payment-method list.': 'error.api.unknown-payment-method',
    'A transaction reference is required for this payment method.': 'error.api.reference-required',
    'Paste a full video link starting with http:// or https:// (YouTube, Vimeo or a direct video).': 'error.api.video-link',
    'Note not found.': 'error.api.note-not-found',
    'Episode not found.': 'error.api.chapter-not-found',
    'body: Note text is required.': 'error.api.note-required',
    'body: A note is at most 2000 characters.': 'error.api.note-too-long',
  };

  readonly lang = signal<Lang>(
    (localStorage.getItem(LANG_STORAGE_KEY) ?? 'en') === 'fr' ? 'fr' : 'en'
  );

  setLang(l: Lang): void {
    this.lang.set(l);
    localStorage.setItem(LANG_STORAGE_KEY, l);
    document.documentElement.lang = l;
  }

  t(key: string): string {
    const entry = i18n[key];
    if (!entry) {
      return key;
    }
    return entry[this.lang()] ?? entry['en'] ?? key;
  }

  tText(en: string): string {
    if (!en || this.lang() === 'en') {
      return en;
    }
    return contentFr[en] ?? en;
  }

  tApiError(msg: string | null | undefined): string {
    if (!msg) {
      return this.t('error.fallback');
    }
    if (msg.startsWith('Missing required parameter:')) {
      const param = msg.slice('Missing required parameter:'.length).trim().replace(/\.$/, '');
      return this.t('error.api.missing-param').replace('${param}', param);
    }
    const key = LangService.API_KEYS[msg];
    return key ? this.t(key) : msg;
  }
}
