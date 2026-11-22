import {
  ChangeDetectionStrategy,
  Component,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { MediaService } from '../../core/media.service';

@Component({
  selector: 'app-picture-upload',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="rounded-xl border border-dashed border-line bg-bg p-3">
      <div class="flex items-start justify-between gap-3">
        <div class="min-w-0">
          <p class="text-sm font-semibold text-ink">{{ t('media.uploadPicture') }}</p>
          <p class="mt-1 text-[11px] text-muted">{{ t('media.uploadPictureHint') }}</p>
        </div>
        <label
          class="shrink-0 cursor-pointer rounded-full bg-primary px-3 py-1.5 text-xs font-semibold text-white hover:bg-primary-dark"
          [class.opacity-50]="uploading()"
        >
          {{ uploading() ? t('media.uploading') : (currentUrl() ? t('media.changePicture') : t('media.chooseFile')) }}
          <input
            type="file"
            class="sr-only"
            accept="image/jpeg,image/png,image/webp,image/gif"
            [disabled]="uploading()"
            (change)="onFileSelected($event)"
          />
        </label>
      </div>

      @if (currentUrl()) {
        <div class="mt-3 flex items-center gap-3 rounded-lg border border-line bg-surface p-2">
          <div class="h-14 w-20 shrink-0 overflow-hidden rounded-md border border-line bg-paper">
            @if (previewFailedFor() === currentUrl()) {
              <div class="flex h-full w-full items-center justify-center px-1 text-center text-[10px] text-muted">
                {{ t('media.previewUnavailable') }}
              </div>
            } @else {
              <img
                [src]="currentUrl()"
                alt=""
                class="h-full w-full object-cover"
                (error)="previewFailedFor.set(currentUrl())"
              />
            }
          </div>
          <div class="min-w-0">
            <p class="text-[11px] font-medium text-ink">{{ t('media.currentPicture') }}</p>
            @if (removable()) {
              <button
                type="button"
                class="mt-1 text-[11px] font-semibold text-red-600 hover:underline disabled:opacity-50"
                [disabled]="uploading()"
                (click)="remove()"
              >
                {{ t('media.removePicture') }}
              </button>
            }
          </div>
        </div>
      }

      @if (fileName()) {
        <p class="mt-2 truncate text-[11px] text-muted">{{ fileName() }}</p>
      }
      @if (error()) {
        <p class="mt-2 text-xs text-red-600">{{ error() }}</p>
      }
    </div>
  `,
})
export class PictureUpload {
  private mediaService = inject(MediaService);
  private langService = inject(LangService);
  private toast = inject(ToastService);

  readonly currentUrl = input<string | null>('');
  readonly removable = input(true);

  readonly uploaded = output<string>();
  readonly removed = output<void>();

  readonly uploading = signal(false);
  readonly error = signal('');
  readonly fileName = signal('');
  readonly previewFailedFor = signal<string | null>(null);

  t(key: string): string {
    return this.langService.t(key);
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;

    this.uploading.set(true);
    this.error.set('');
    this.fileName.set(file.name);

    this.mediaService.uploadPicture(file).subscribe({
      next: (response) => {
        this.uploading.set(false);
        this.toast.success(this.t('toast.pictureUploaded'));
        this.uploaded.emit(response.url);
      },
      error: (err: { error?: { message?: string } }) => {
        this.uploading.set(false);
        this.error.set(err?.error?.message ?? this.t('media.uploadError'));
        this.toast.error(this.t('toast.pictureFailed'));
      },
    });
  }

  remove(): void {
    this.fileName.set('');
    this.error.set('');
    this.previewFailedFor.set(null);
    this.removed.emit();
  }
}
