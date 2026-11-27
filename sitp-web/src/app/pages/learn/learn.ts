import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CourseService } from '../../courses/courses.service';
import { ChapterSummary, CourseDetail } from '../../courses/courses.models';
import { parseVideoEmbed } from '../../core/video-embed';
import { LangService } from '../../core/lang.service';
import { ToastService } from '../../core/toast.service';
import { NotesService } from '../../notes/notes.service';
import { ChapterNote } from '../../notes/notes.models';
import { CrumbLabelService } from '../../core/crumb-label.service';
import { Button } from '../../ui/button/button';
import { ErrorSlip } from '../../ui/error-slip/error-slip';
import { InfinityLoader } from '../../ui/infinity-loader/infinity-loader';

interface YouTubePlayerHandle {
  destroy(): void;
  getCurrentTime(): number;
  seekTo(seconds: number, allowSeekAhead: boolean): void;
}

interface YouTubeApi {
  Player: new (element: Element, options: unknown) => YouTubePlayerHandle;
}

declare global {
  interface Window {
    YT?: YouTubeApi;
    onYouTubeIframeAPIReady?: () => void;
  }
}

@Component({
  selector: 'app-learn-page',
  imports: [RouterLink, Button, ErrorSlip, InfinityLoader],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="mx-auto max-w-6xl px-4 py-8">
      @if (loading()) {
        <app-infinity-loader />
      } @else if (forbidden()) {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <h1 class="text-lg font-semibold text-ink">{{ t('learn.locked-title') }}</h1>
          <p class="mt-2 text-sm text-muted">{{ t('learn.locked-text') }}</p>
          <div class="mt-6">
            <a
              [routerLink]="['/courses', courseId()]"
              class="inline-flex items-center rounded-xl bg-primary px-5 py-3 text-sm font-semibold text-white hover:bg-primary-dark"
            >
              {{ t('learn.open-course') }}
            </a>
          </div>
        </div>
      } @else if (error()) {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <h1 class="text-lg font-semibold text-ink">{{ t('learn.error-title') }}</h1>
          <div class="mt-4">
            <app-error-slip [message]="t('error.unreachable')" />
          </div>
          <div class="mt-4">
            <app-button variant="secondary" (click)="retry()">{{ t('learn.retry') }}</app-button>
          </div>
        </div>
      } @else if (course(); as c) {
        @if (chapter(); as ch) {
          <a [routerLink]="['/courses', c.id]" class="text-sm font-medium text-muted hover:text-ink hover:underline">
            ← {{ t('learn.back-to-course') }}
          </a>

          <div class="mt-4 grid gap-6 lg:grid-cols-[minmax(0,1fr)_340px]">
            <div class="min-w-0">
              <div class="relative aspect-video overflow-hidden rounded-2xl bg-black shadow-card">
                @if (embed().kind === 'youtube') {
                  <div #ytHost class="h-full w-full"></div>
                } @else if (embed().kind === 'vimeo') {
                  <iframe
                    class="h-full w-full"
                    [src]="playerSrc()"
                    [title]="tText(ch.title)"
                    allow="autoplay; fullscreen; picture-in-picture"
                    allowfullscreen
                  ></iframe>
                } @else if (embed().kind === 'direct') {
                  <video
                    #videoEl
                    class="h-full w-full"
                    controls
                    playsinline
                    [src]="embed().src"
                    (timeupdate)="onTimeUpdate($event)"
                    (loadeddata)="playerLoaded.set(true)"
                    (error)="videoFailed.set(true)"
                  ></video>
                } @else {
                  <div class="flex h-full flex-col items-center justify-center gap-3 p-6 text-center">
                    <svg viewBox="0 0 24 24" class="h-12 w-12 text-white/40" fill="currentColor" aria-hidden="true">
                      <path d="M8 5v14l11-7z" />
                    </svg>
                    <p class="max-w-md text-sm text-white/70">
                      {{ ch.videoUrl ? t('learn.unplayable') : t('learn.no-video') }}
                    </p>
                  </div>
                }

                @if (videoFailed()) {
                  <div class="absolute inset-0 flex flex-col items-center justify-center gap-3 bg-black/85 p-6 text-center">
                    <p class="text-base font-semibold text-white">{{ t('learn.video-error-title') }}</p>
                    <p class="max-w-md text-sm text-white/70">{{ t('learn.video-error-text') }}</p>
                    @if (embed().externalUrl) {
                      <a
                        [href]="embed().externalUrl"
                        target="_blank"
                        rel="noopener"
                        class="inline-flex items-center rounded-xl bg-white px-4 py-2 text-sm font-semibold text-ink hover:bg-white/90"
                      >
                        {{ t('learn.open-external') }}
                      </a>
                    }
                  </div>
                }
              </div>

              @if (embed().kind !== 'none' && !videoFailed()) {
                <p class="mt-2 text-xs text-muted">{{ t('learn.video-hint') }}</p>
              }

              <h1 class="mt-5 text-[28px] font-bold text-ink">{{ tText(ch.title) }}</h1>
              @if (ch.description) {
                <p class="mt-2 whitespace-pre-line text-sm text-muted">{{ tText(ch.description) }}</p>
              }

              <h2 class="mt-8 text-lg font-semibold text-ink">{{ t('learn.episodes') }}</h2>
              <ol class="mt-3 space-y-2">
                @for (episode of c.chapters; track episode.id) {
                  <li>
                    <a
                      [routerLink]="['/learn', c.id, episode.id]"
                      class="flex items-center gap-3 rounded-xl border p-3 transition"
                      [class]="episode.id === ch.id
                        ? 'border-primary bg-primary-soft'
                        : 'border-line bg-surface hover:border-primary'"
                    >
                      <span class="w-7 shrink-0 text-center text-sm font-bold text-primary">{{ episode.position }}</span>
                      <span class="min-w-0 flex-1 truncate text-sm font-medium text-ink">{{ tText(episode.title) }}</span>
                      @if (episode.id === ch.id) {
                        <span class="shrink-0 text-[11px] font-semibold uppercase tracking-wide text-primary">
                          {{ t('learn.now-playing') }}
                        </span>
                      }
                    </a>
                  </li>
                }
              </ol>
            </div>

            <aside class="rounded-2xl border border-line bg-surface p-4 shadow-card lg:sticky lg:top-4 lg:self-start">
              <button
                type="button"
                class="flex w-full items-center justify-between gap-3 text-left"
                [attr.aria-expanded]="notesOpen()"
                (click)="toggleNotes()"
              >
                <h2 class="text-lg font-semibold text-ink">{{ t('learn.notes') }}</h2>
                <span class="flex items-center gap-2">
                  <span class="rounded-full bg-bg px-2 py-0.5 text-xs font-semibold text-muted">{{ notes().length }}</span>
                  <span class="text-xs text-muted transition-transform" [class.rotate-180]="notesOpen()">▾</span>
                </span>
              </button>

              @if (notesOpen()) {
                <p class="mt-1 text-xs text-muted">{{ t('learn.notes-hint') }}</p>

                <textarea
                  rows="3"
                  maxlength="2000"
                  class="mt-3 w-full rounded-xl border border-line bg-bg px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                  [placeholder]="t('learn.note-placeholder')"
                  [value]="noteText()"
                  (input)="onNoteInput($event)"
                ></textarea>
                @if (noteError()) {
                  <div class="mt-2">
                    <app-error-slip [message]="noteError()" />
                  </div>
                }
                @if (notesError()) {
                  <p class="mt-2 text-xs text-muted">{{ notesError() }}</p>
                }
                <div class="mt-2 flex items-center justify-between gap-3">
                  <span class="text-[11px] text-muted">{{ t('learn.note-timestamp-hint') }}</span>
                  <app-button
                    type="button"
                    [loading]="savingNote()"
                    [loadingLabel]="t('learn.note-saving')"
                    (click)="saveNote()"
                  >
                    {{ t('learn.note-save') }}
                  </app-button>
                </div>

                <div class="mt-5 space-y-3">
                  @if (notes().length === 0) {
                    <p class="text-sm text-muted">{{ t('learn.notes-empty') }}</p>
                  }
                  @for (note of notes(); track note.id) {
                    <div class="rounded-xl border border-line bg-bg p-3">
                      @if (editingId() === note.id) {
                        <textarea
                          rows="3"
                          maxlength="2000"
                          class="w-full rounded-xl border border-line bg-surface px-3 py-2 text-sm text-ink focus:outline-none focus:ring-2 focus:ring-primary"
                          [value]="editText()"
                          (input)="onEditInput($event)"
                        ></textarea>
                        <div class="mt-2 flex gap-2">
                          <app-button type="button" [loading]="savingNote()" (click)="saveEdit(note)">
                            {{ t('learn.note-save') }}
                          </app-button>
                          <app-button type="button" variant="secondary" (click)="cancelEdit()">
                            {{ t('learn.note-cancel') }}
                          </app-button>
                        </div>
                      } @else {
                        <div class="flex items-center justify-between gap-2">
                          <button
                            type="button"
                            class="rounded-full bg-primary-soft px-2 py-0.5 text-[11px] font-semibold text-primary hover:underline"
                            (click)="jumpTo(note.timestampSeconds)"
                          >
                            {{ timestamp(note.timestampSeconds) }}
                          </button>
                          <div class="flex gap-2 text-[11px] font-medium">
                            <button type="button" class="text-muted hover:text-ink" (click)="startEdit(note)">
                              {{ t('learn.note-edit') }}
                            </button>
                            <button type="button" class="text-muted hover:text-red-600" (click)="deleteNote(note)">
                              {{ t('learn.note-delete') }}
                            </button>
                          </div>
                        </div>
                        <p class="mt-1 whitespace-pre-line text-sm text-ink">{{ note.body }}</p>
                      }
                    </div>
                  }
                </div>
              }
            </aside>
          </div>
        } @else {
          <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
            <h1 class="text-lg font-semibold text-ink">{{ t('learn.not-found-title') }}</h1>
            <p class="mt-2 text-sm text-muted">{{ t('learn.not-found-text') }}</p>
            <div class="mt-6">
              <a
                [routerLink]="['/courses', c.id]"
                class="inline-flex items-center rounded-xl bg-primary px-5 py-3 text-sm font-semibold text-white hover:bg-primary-dark"
              >
                {{ t('learn.back-to-course') }}
              </a>
            </div>
          </div>
        }
      } @else {
        <div class="mx-auto mt-8 max-w-md rounded-xl border border-line bg-surface p-8 text-center shadow-card">
          <h1 class="text-lg font-semibold text-ink">{{ t('learn.not-found-title') }}</h1>
          <p class="mt-2 text-sm text-muted">{{ t('learn.not-found-text') }}</p>
          <div class="mt-6">
            <a
              routerLink="/my-learning"
              class="inline-flex items-center rounded-xl bg-primary px-5 py-3 text-sm font-semibold text-white hover:bg-primary-dark"
            >
              {{ t('learn.cta') }}
            </a>
          </div>
        </div>
      }
    </section>
  `,
})
export class LearnPage implements OnInit, OnDestroy {
  private courseService = inject(CourseService);
  private notesService = inject(NotesService);
  private langService = inject(LangService);
  private toast = inject(ToastService);
  private sanitizer = inject(DomSanitizer);
  private route = inject(ActivatedRoute);
  private crumbLabels = inject(CrumbLabelService);

  readonly ytHost = viewChild<ElementRef<HTMLDivElement>>('ytHost');
  readonly videoEl = viewChild<ElementRef<HTMLVideoElement>>('videoEl');

  readonly courseId = signal(0);
  readonly chapterId = signal(0);
  readonly course = signal<CourseDetail | null>(null);
  readonly chapter = computed<ChapterSummary | null>(() =>
    this.course()?.chapters.find((episode) => episode.id === this.chapterId()) ?? null,
  );
  readonly embed = computed(() => parseVideoEmbed(this.chapter()?.videoUrl));
  readonly playerSrc = computed<SafeResourceUrl | null>(() => {
    const embed = this.embed();
    return embed.kind === 'vimeo' && embed.src
      ? this.sanitizer.bypassSecurityTrustResourceUrl(embed.src)
      : null;
  });

  readonly loading = signal(true);
  readonly forbidden = signal(false);
  readonly notFound = signal(false);
  readonly error = signal(false);

  readonly videoFailed = signal(false);
  readonly playerLoaded = signal(false);
  readonly currentTime = signal(0);

  readonly notes = signal<ChapterNote[]>([]);
  readonly notesOpen = signal(false);
  readonly notesError = signal('');
  readonly noteText = signal('');
  readonly noteError = signal('');
  readonly savingNote = signal(false);
  readonly editingId = signal<number | null>(null);
  readonly editText = signal('');

  private ytPlayer: YouTubePlayerHandle | null = null;
  private ytApiPromise: Promise<YouTubeApi> | null = null;
  private mountTimer: number | undefined;
  private requestedCourseId = 0;

  ngOnInit(): void {
    this.route.paramMap.subscribe((params) => {
      const courseId = Number(params.get('courseId'));
      const chapterId = Number(params.get('chapterId'));
      if (!Number.isInteger(courseId) || !Number.isInteger(chapterId)) {
        this.loading.set(false);
        this.notFound.set(true);
        return;
      }

      this.requestedCourseId = courseId;
      this.courseId.set(courseId);
      this.chapterId.set(chapterId);

      if (this.course()?.id === courseId) {
        this.openChapter();
      } else {
        this.loadCourse(courseId);
      }
    });
  }

  ngOnDestroy(): void {
    this.destroyYouTube();
    if (this.mountTimer !== undefined) {
      window.clearTimeout(this.mountTimer);
    }
  }

  t(key: string): string {
    return this.langService.t(key);
  }

  tText(en: string | null | undefined): string {
    return this.langService.tText(en ?? '');
  }

  retry(): void {
    this.loadCourse(this.requestedCourseId);
  }

  onTimeUpdate(event: Event): void {
    const video = event.target as HTMLVideoElement;
    this.currentTime.set(Number.isFinite(video.currentTime) ? video.currentTime : 0);
  }

  toggleNotes(): void {
    this.notesOpen.update((open) => !open);
  }

  onNoteInput(event: Event): void {
    this.noteText.set((event.target as HTMLTextAreaElement).value);
  }

  onEditInput(event: Event): void {
    this.editText.set((event.target as HTMLTextAreaElement).value);
  }

  saveNote(): void {
    const chapter = this.chapter();
    const body = this.noteText().trim();
    if (!chapter) {
      return;
    }
    if (!body) {
      this.noteError.set(this.t('learn.note-required'));
      return;
    }

    this.noteError.set('');
    this.savingNote.set(true);
    this.notesService.create(chapter.id, body, this.captureTimestamp()).subscribe({
      next: (note) => {
        this.notes.update((list) => [...list, note].sort((a, b) => this.sortNotes(a, b)));
        this.noteText.set('');
        this.savingNote.set(false);
        this.toast.success(this.t('learn.note-saved'));
      },
      error: (err) => {
        this.savingNote.set(false);
        this.noteError.set(this.langService.tApiError(err?.error?.message));
      },
    });
  }

  startEdit(note: ChapterNote): void {
    this.editingId.set(note.id);
    this.editText.set(note.body);
    this.noteError.set('');
  }

  cancelEdit(): void {
    this.editingId.set(null);
    this.editText.set('');
    this.noteError.set('');
  }

  saveEdit(note: ChapterNote): void {
    const body = this.editText().trim();
    if (!body) {
      this.noteError.set(this.t('learn.note-required'));
      return;
    }

    this.noteError.set('');
    this.savingNote.set(true);
    this.notesService.update(note.id, body, note.timestampSeconds).subscribe({
      next: (updated) => {
        this.notes.update((list) =>
          list.map((entry) => (entry.id === updated.id ? updated : entry)),
        );
        this.editingId.set(null);
        this.editText.set('');
        this.savingNote.set(false);
        this.toast.success(this.t('learn.note-saved'));
      },
      error: (err) => {
        this.savingNote.set(false);
        this.noteError.set(this.langService.tApiError(err?.error?.message));
      },
    });
  }

  deleteNote(note: ChapterNote): void {
    this.noteError.set('');
    this.notesService.delete(note.id).subscribe({
      next: () => {
        this.notes.update((list) => list.filter((entry) => entry.id !== note.id));
        if (this.editingId() === note.id) {
          this.cancelEdit();
        }
      },
      error: (err) => this.noteError.set(this.langService.tApiError(err?.error?.message)),
    });
  }

  jumpTo(seconds: number | null): void {
    if (seconds === null) {
      return;
    }
    if (this.embed().kind === 'youtube') {
      this.ytPlayer?.seekTo(seconds, true);
      return;
    }
    const video = this.videoEl()?.nativeElement;
    if (video) {
      video.currentTime = seconds;
      void video.play().catch(() => undefined);
    }
  }

  timestamp(seconds: number | null): string {
    if (seconds === null) {
      return this.t('learn.note-no-timestamp');
    }
    const total = Math.max(0, Math.floor(seconds));
    const hours = Math.floor(total / 3600);
    const minutes = Math.floor((total % 3600) / 60);
    const rest = total % 60;
    if (hours > 0) {
      return `${hours}:${String(minutes).padStart(2, '0')}:${String(rest).padStart(2, '0')}`;
    }
    return `${minutes}:${String(rest).padStart(2, '0')}`;
  }

  private loadCourse(courseId: number): void {
    this.loading.set(true);
    this.error.set(false);
    this.forbidden.set(false);
    this.notFound.set(false);
    this.course.set(null);

    this.courseService.getById(courseId).subscribe({
      next: (course) => {
        if (this.requestedCourseId !== courseId) {
          return;
        }
        this.course.set(course);
        this.crumbLabels.set('/learn/' + courseId, course.title);
        this.loading.set(false);
        this.openChapter();
      },
      error: (err) => {
        if (this.requestedCourseId !== courseId) {
          return;
        }
        this.loading.set(false);
        if (err?.status === 403) {
          this.forbidden.set(true);
        } else if (err?.status === 404) {
          this.notFound.set(true);
        } else {
          this.error.set(true);
        }
      },
    });
  }

  private openChapter(): void {
    this.destroyYouTube();
    this.videoFailed.set(false);
    this.playerLoaded.set(false);
    this.currentTime.set(0);
    this.notes.set([]);
    this.notesOpen.set(false);
    this.notesError.set('');
    this.noteText.set('');
    this.noteError.set('');
    this.editingId.set(null);
    this.editText.set('');

    const chapter = this.chapter();
    if (!chapter) {
      this.notFound.set(true);
      return;
    }
    this.notFound.set(false);
    this.crumbLabels.set('/learn/' + this.courseId() + '/' + chapter.id, chapter.title);
    this.loadNotes(chapter.id);

    if (this.embed().kind === 'youtube') {
      this.mountTimer = window.setTimeout(() => this.mountYouTube(), 0);
    }
  }

  private loadNotes(chapterId: number): void {
    this.notesService.list(chapterId).subscribe({
      next: (notes) => this.notes.set(notes),
      error: () => this.notesError.set(this.t('learn.notes-unavailable')),
    });
  }

  private captureTimestamp(): number | null {
    if (this.embed().kind === 'youtube') {
      const seconds = this.ytPlayer?.getCurrentTime();
      return typeof seconds === 'number' && Number.isFinite(seconds)
        ? Math.max(0, Math.floor(seconds))
        : 0;
    }
    if (this.embed().kind === 'direct') {
      return Math.max(0, Math.floor(this.currentTime()));
    }
    return 0;
  }

  private sortNotes(a: ChapterNote, b: ChapterNote): number {
    return (a.timestampSeconds ?? 0) - (b.timestampSeconds ?? 0) || a.id - b.id;
  }

  private mountYouTube(): void {
    const embed = this.embed();
    const host = this.ytHost()?.nativeElement;
    if (embed.kind !== 'youtube' || !embed.youtubeId || !host) {
      return;
    }

    this.loadYouTubeApi()
      .then((api) => {
        if (!host.isConnected || this.embed().youtubeId !== embed.youtubeId) {
          return;
        }
        this.destroyYouTube();
        this.ytPlayer = new api.Player(host, {
          videoId: embed.youtubeId,
          playerVars: {
            rel: 0,
            modestbranding: 1,
            playsinline: 1,
          },
          events: {
            onReady: () => this.playerLoaded.set(true),
            onError: () => this.videoFailed.set(true),
          },
        });
      })
      .catch(() => this.videoFailed.set(true));
  }

  private loadYouTubeApi(): Promise<YouTubeApi> {
    if (window.YT?.Player) {
      return Promise.resolve(window.YT);
    }
    if (this.ytApiPromise) {
      return this.ytApiPromise;
    }

    this.ytApiPromise = new Promise<YouTubeApi>((resolve, reject) => {
      const finish = () => {
        if (window.YT?.Player) {
          resolve(window.YT);
        } else {
          reject(new Error('YouTube API unavailable'));
        }
      };

      const previous = window.onYouTubeIframeAPIReady;
      window.onYouTubeIframeAPIReady = () => {
        previous?.();
        finish();
      };

      if (!document.getElementById('youtube-iframe-api')) {
        const script = document.createElement('script');
        script.id = 'youtube-iframe-api';
        script.src = 'https://www.youtube.com/iframe_api';
        script.async = true;
        script.onerror = () => reject(new Error('YouTube API failed to load'));
        document.head.appendChild(script);
      }

      window.setTimeout(finish, 10000);
    });

    return this.ytApiPromise;
  }

  private destroyYouTube(): void {
    if (this.mountTimer !== undefined) {
      window.clearTimeout(this.mountTimer);
      this.mountTimer = undefined;
    }
    if (this.ytPlayer) {
      try {
        this.ytPlayer.destroy();
      } catch {
        this.ytPlayer = null;
      }
      this.ytPlayer = null;
    }
  }
}
