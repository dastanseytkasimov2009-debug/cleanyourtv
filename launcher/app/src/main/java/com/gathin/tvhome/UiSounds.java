package com.gathin.tvhome;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

/** Soft, layered TV-interface chimes synthesized locally. No copied Samsung audio assets. */
final class UiSounds {
    static final String PREF_KEY = "ui_sounds";
    static final int FOCUS = 0;
    static final int LAUNCH = 1;
    static final int SELECT = 2;
    static final int BACK = 3;

    private static final int SAMPLE_RATE = 22050;
    private static AudioTrack focusTrack;
    private static AudioTrack launchTrack;
    private static AudioTrack selectTrack;
    private static AudioTrack backTrack;

    private UiSounds() {}

    static synchronized void play(Context context, int type) {
        if (!context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE)
                .getBoolean(PREF_KEY, true)) return;
        try {
            AudioTrack track;
            switch (type) {
                case LAUNCH:
                    if (launchTrack == null) launchTrack = createChime(155, 590f, 1120f, 0.15f, true);
                    track = launchTrack;
                    break;
                case SELECT:
                    if (selectTrack == null) selectTrack = createChime(82, 920f, 1260f, 0.095f, true);
                    track = selectTrack;
                    break;
                case BACK:
                    if (backTrack == null) backTrack = createChime(90, 1040f, 690f, 0.085f, false);
                    track = backTrack;
                    break;
                default:
                    if (focusTrack == null) focusTrack = createChime(58, 760f, 990f, 0.075f, false);
                    track = focusTrack;
                    break;
            }
            // Avoid stacking sounds while the remote is moving quickly through the grid.
            if (track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) return;
            track.setPlaybackHeadPosition(0);
            track.play();
        } catch (RuntimeException ignored) {
            // Some TV firmware does not provide a usable AudioTrack output.
        }
    }

    private static AudioTrack createChime(int durationMs, float startHz, float endHz,
                                           float volume, boolean bright) {
        int count = SAMPLE_RATE * durationMs / 1000;
        short[] pcm = new short[count];
        for (int i = 0; i < count; i++) {
            double t = i / (double) SAMPLE_RATE;
            double progress = i / (double) Math.max(1, count - 1);
            double frequency = startHz + (endHz - startHz) * progress;
            double attack = Math.min(1.0, t / 0.004);
            double release = Math.pow(1.0 - progress, 1.7);
            double fundamental = Math.sin(2.0 * Math.PI * frequency * t);
            double shimmer = Math.sin(2.0 * Math.PI * frequency * 2.01 * t) * (bright ? 0.20 : 0.11);
            double sample = (fundamental + shimmer) * attack * release * volume;
            pcm[i] = (short) (Math.max(-1.0, Math.min(1.0, sample)) * Short.MAX_VALUE);
        }

        AudioTrack track = new AudioTrack(AudioManager.STREAM_MUSIC, SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
                pcm.length * 2, AudioTrack.MODE_STATIC);
        if (track.getState() != AudioTrack.STATE_INITIALIZED) {
            track.release();
            throw new IllegalStateException("AudioTrack initialization failed");
        }
        track.write(pcm, 0, pcm.length);
        track.setVolume(1.0f);
        return track;
    }
}
