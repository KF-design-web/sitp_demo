package com.example.sitp.course;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VideoLinkTest {

    @Test
    void blankLinksAreAllowed_becauseAnEpisodeMayHaveNoVideoYet() {
        assertThat(VideoLink.isSupported(null)).isTrue();
        assertThat(VideoLink.isSupported("")).isTrue();
        assertThat(VideoLink.isSupported("   ")).isTrue();
    }

    @Test
    void youtubeAndVimeoAndDirectLinksAreSupported() {
        assertThat(VideoLink.isSupported("https://www.youtube.com/watch?v=dQw4w9WgXcQ")).isTrue();
        assertThat(VideoLink.isSupported("https://youtu.be/dQw4w9WgXcQ")).isTrue();
        assertThat(VideoLink.isSupported("https://vimeo.com/123456789")).isTrue();
        assertThat(VideoLink.isSupported("https://cdn.example.com/lesson.mp4")).isTrue();
        assertThat(VideoLink.isSupported("http://example.com/video.webm")).isTrue();
    }

    @Test
    void garbageIsRefused() {
        assertThat(VideoLink.isSupported("not a link")).isFalse();
        assertThat(VideoLink.isSupported("www.youtube.com/watch?v=dQw4w9WgXcQ")).isFalse();
        assertThat(VideoLink.isSupported("javascript:alert(1)")).isFalse();
        assertThat(VideoLink.isSupported("ftp://example.com/video.mp4")).isFalse();
    }

    @Test
    void iframeHtmlIsRefused() {
        assertThat(VideoLink.isSupported("<iframe src=\"https://www.youtube.com/embed/x\"></iframe>")).isFalse();
        assertThat(VideoLink.isSupported("https://example.com/<script>")).isFalse();
    }
}
