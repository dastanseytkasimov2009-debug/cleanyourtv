package com.gathin.tvhome;

import android.content.Context;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

/** Soft synthesized interface chimes. No audio assets or system notification beeps. */
final class UiSounds {
    static final String PREF_KEY = "ui_sounds";
    static final int FOCUS = 0;
    static final int LAUNCH = 1;

    private static final int SAMPLE_RATE = 22050;
    private static AudioTrack focusTrack;
    private static AudioTrack launchTrack;

    private UiSounds() {}

    static synchronized void play(Context context, int type) {
        if (!context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE)
                .getBoolean(PREF_KEY, true)) return;
        try {
            AudioTrack track;
            if (type == LAUNCH) {
                if (launchTrack == null) launchTrack = createChime(145, 610f, 1120f, 0.17f);
                track = launchTrack;
            } else {
                if (focusTrack == null) focusTrack = createChime(68, 780f, 1080f, 0.105f);
                track = focusTrack;
            }
            // Do not stack clicks if the user moves rapidly across the grid.
            if (track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) return;
            track.setPlaybackHeadPosition(0);
            track.play();
        } catch (RuntimeException ignored) {
            // Some TV firmware does not provide a usable AudioTrack output.
        }
    }

    private static AudioTrack createChime(int durationMs, float startHz, float endHz, float volume) {
        int count = SAMPLE_RATE * durationMs / 1000;
        short[] pcm = new short[count];
        for (int i = 0; i < count; i++) {
            double t = i / (double) SAMPLE_RATE;
            double progress = i / (double) Math.max(1, count - 1);
            double frequency = startHz + (endHz - startHz) * progress;
            double attack = Math.min(1.0, t / 0.006);
            double decay = Math.exp(-4.2 * progress);
            double sample = Math.sin(2.0 * Math.PI * frequency * t) * attack * decay * volume;
            pcm[i] = (short) (sample * Short.MAX_VALUE);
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
