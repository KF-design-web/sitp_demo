import { parseVideoEmbed } from './video-embed';

describe('R6 video links', () => {
  it('turns a pasted YouTube link into an embedded player and a canonical external link', () => {
    const watch = parseVideoEmbed('https://www.youtube.com/watch?v=dQw4w9WgXcQ');
    expect(watch.kind).toBe('youtube');
    expect(watch.youtubeId).toBe('dQw4w9WgXcQ');
    expect(watch.src).toContain('https://www.youtube.com/embed/dQw4w9WgXcQ');
    expect(watch.externalUrl).toBe('https://www.youtube.com/watch?v=dQw4w9WgXcQ');

    expect(parseVideoEmbed('https://youtu.be/dQw4w9WgXcQ').youtubeId).toBe('dQw4w9WgXcQ');
    expect(parseVideoEmbed('https://www.youtube.com/shorts/dQw4w9WgXcQ').youtubeId).toBe(
      'dQw4w9WgXcQ',
    );
  });

  it('keeps Vimeo and direct video links playable', () => {
    const vimeo = parseVideoEmbed('https://vimeo.com/123456789');
    expect(vimeo.kind).toBe('vimeo');
    expect(vimeo.src).toBe('https://player.vimeo.com/video/123456789?playsinline=1');

    const direct = parseVideoEmbed('https://cdn.example.com/lesson.mp4');
    expect(direct.kind).toBe('direct');
    expect(direct.src).toBe('https://cdn.example.com/lesson.mp4');
  });

  it('refuses to pretend a garbage or empty link is playable', () => {
    expect(parseVideoEmbed('not a link').kind).toBe('none');
    expect(parseVideoEmbed('javascript:alert(1)').kind).toBe('none');
    expect(parseVideoEmbed('<iframe src="https://www.youtube.com/embed/x"></iframe>').kind).toBe(
      'none',
    );
    expect(parseVideoEmbed('').kind).toBe('none');
    expect(parseVideoEmbed(null).kind).toBe('none');
  });
});
