import { youtubeVideoId } from './video-thumbnail';

export type VideoEmbedKind = 'youtube' | 'vimeo' | 'direct' | 'none';

export interface VideoEmbed {
  kind: VideoEmbedKind;
  src: string;
  youtubeId: string | null;
  externalUrl: string;
}

export function parseVideoEmbed(url: string | null | undefined): VideoEmbed {
  const value = (url ?? '').trim();
  if (!value) {
    return { kind: 'none', src: '', youtubeId: null, externalUrl: '' };
  }

  const youtubeId = youtubeVideoId(value);
  if (youtubeId) {
    return {
      kind: 'youtube',
      src: `https://www.youtube.com/embed/${youtubeId}?rel=0&modestbranding=1&playsinline=1&enablejsapi=1`,
      youtubeId,
      externalUrl: `https://www.youtube.com/watch?v=${youtubeId}`,
    };
  }

  const vimeo = value.match(/vimeo\.com\/(\d+)/);
  if (vimeo) {
    return {
      kind: 'vimeo',
      src: `https://player.vimeo.com/video/${vimeo[1]}?playsinline=1`,
      youtubeId: null,
      externalUrl: value,
    };
  }

  if (/^https?:\/\//i.test(value)) {
    return { kind: 'direct', src: value, youtubeId: null, externalUrl: value };
  }

  return { kind: 'none', src: '', youtubeId: null, externalUrl: '' };
}
