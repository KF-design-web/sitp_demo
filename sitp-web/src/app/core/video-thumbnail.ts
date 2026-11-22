
const YOUTUBE_ID = /(?:youtube\.com\/(?:watch\?v=|embed\/|shorts\/)|youtu\.be\/)([\w-]{11})/;

export function youtubeVideoId(url: string | null | undefined): string | null {
  if (!url) {
    return null;
  }
  const match = url.match(YOUTUBE_ID);
  return match ? match[1] : null;
}

export function youtubeThumbnailUrl(url: string | null | undefined): string {
  const id = youtubeVideoId(url);
  return id ? `https://img.youtube.com/vi/${id}/hqdefault.jpg` : '';
}
