package com.gnoemes.shikimori.utils.exoplayer;

import android.net.Uri;
import android.text.TextUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.MediaItem;
import androidx.media3.datasource.DataSource;
import androidx.media3.exoplayer.dash.DashMediaSource;
import androidx.media3.exoplayer.dash.DefaultDashChunkSource;
import androidx.media3.exoplayer.hls.HlsMediaSource;
import androidx.media3.exoplayer.source.ConcatenatingMediaSource2;
import androidx.media3.exoplayer.source.MergingMediaSource;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.source.ProgressiveMediaSource;
import androidx.media3.exoplayer.source.SingleSampleMediaSource;

import com.gnoemes.shikimori.entity.series.domain.VideoFormat;

import java.util.ArrayList;
import java.util.List;

public  class MediaSourceHelper {

    private DataSource.Factory factory;
    private VideoFormat format;
    private MediaSource videoSource;
    private MediaSource audioSource;
    private MediaSource subtitlesSource;
    private List<MediaSource> videoSources;

    public MediaSourceHelper(DataSource.Factory factory) {
        this.factory = factory;
        videoSources = new ArrayList<>();
    }

    public static MediaSourceHelper withFactory(DataSource.Factory factory) {
        return new MediaSourceHelper(factory);
    }

    public MediaSourceHelper withFormat(VideoFormat format) {
        this.format = format;
        return this;
    }

    public MediaSourceHelper withVideoUrls(@NonNull String... urls) {
        for (String url : urls) {
            if (!TextUtils.isEmpty(url)) {
                videoSources.add(getMediaSourceFactory()
                        .createMediaSource(MediaItem.fromUri(Uri.parse(url))));
            }
        }

        ConcatenatingMediaSource2.Builder builder = new ConcatenatingMediaSource2.Builder();
        videoSources.forEach(builder::add);
        videoSource = builder.build();
        return this;
    }

    public MediaSourceHelper withVideoUrl(@NonNull String url) {
        if (!TextUtils.isEmpty(url)) {
            videoSource = getMediaSourceFactory()
                    .createMediaSource(MediaItem.fromUri(Uri.parse(url)));
        }
        return this;
    }

    public MediaSourceHelper withAudioUrl(@Nullable String url) {
        if (TextUtils.isEmpty(url)) return this;

        audioSource = new ProgressiveMediaSource.Factory(factory)
                .createMediaSource(MediaItem.fromUri(Uri.parse(url)));
        return this;
    }

    public MediaSourceHelper withSubtitles(@Nullable String url, Format format) {
        if (url == null) return this;

        MediaItem.SubtitleConfiguration subtitleConfig =
                new MediaItem.SubtitleConfiguration.Builder(Uri.parse(url))
                        .setMimeType(format.sampleMimeType)
                        .build();
        subtitlesSource = new SingleSampleMediaSource.Factory(factory)
                .createMediaSource(subtitleConfig, C.TIME_UNSET);
        return this;
    }

    public MediaSource get() {
        List<MediaSource> sources = new ArrayList<>();
        sources.add(videoSource);
        if (audioSource != null) sources.add(audioSource);
        if (subtitlesSource != null) sources.add(subtitlesSource);

        if (sources.size() == 1) return videoSource;
        else return new MergingMediaSource(sources.toArray(new MediaSource[sources.size()]));
    }

    private MediaSource.Factory getMediaSourceFactory() {
        switch (format) {
            case MP4:
                return new ProgressiveMediaSource.Factory(factory);
            case HLS:
                return new HlsMediaSource.Factory(factory);
            case DASH:
                return new DashMediaSource.Factory(new DefaultDashChunkSource.Factory(factory), factory);
            default:
                throw new IllegalArgumentException(format.getType() + " format not implemented");
        }
    }
}
