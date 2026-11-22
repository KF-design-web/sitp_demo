import { ChangeDetectionStrategy, Component, inject, output, signal } from '@angular/core';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { MediaService } from '../../core/media.service';

@Component({
  selector: 'app-video-upload',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="rounded-xl border border-dashed border-line bg-bg p-3">
      <div class="flex items-start justify-between gap-3">
        <div class="min-w-0">
          <p class="text-sm font-semibold text-ink">{{ t('media.uploadVideo') }}</p>
          <p class="mt-1 text-[11px] text-muted">{{ t('media.uploadVideoHint') }}</p>
        </div>
        <label
          class="shrink-0 cursor-pointer rounded-full bg-primary px-3 py-1.5 text-xs font-semibold text-white hover:bg-primary-dark"
          [class.opacity-50]="uploading()"
        >
          {{ uploading() ? t('media.uploading') : t('media.chooseFile') }}
          <input
            type="file"
            class="sr-only"
            accept="video/mp4,video/webm,video/ogg,video/quicktime"
            [disabled]="uploading()"
            (change)="onFileSelected($event)"
          />
        </label>
      </div>
      @if (uploading()) {
        <p class="mt-2 text-[11px] text-muted">{{ t('media.uploadingVideo') }}</p>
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
export class VideoUpload {
  private mediaService = inject(MediaService);
  private langService = inject(LangService);
  private toast = inject(ToastService);

  readonly uploaded = output<string>();
  readonly uploading = signal(false);
  readonly error = signal('');
  readonly fileName = signal('');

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

    this.mediaService.uploadVideo(file).subscribe({
      next: (response) => {
        this.uploading.set(false);
        this.toast.success(this.t('toast.videoUploaded'));
        this.uploaded.emit(response.url);
      },
      error: (err: { error?: { message?: string } }) => {
        this.uploading.set(false);
        this.error.set(err?.error?.message ?? this.t('media.uploadVideoError'));
        this.toast.error(this.t('toast.videoFailed'));
      },
    });
  }
}
