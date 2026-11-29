package com.gathin.tvhome;

import android.content.Context;
import android.media.AudioManager;
import android.media.ToneGenerator;

/** Lightweight remote-friendly interface sounds. Uses short synthesized tones, no audio assets. */
final class UiSounds {
    static final String PREF_KEY = "ui_sounds";
    static final int FOCUS = 0;
    static final int LAUNCH = 1;
    private static ToneGenerator generator;

    private UiSounds() {}

    static void play(Context context, int type) {
        if (!context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE)
                .getBoolean(PREF_KEY, true)) return;
        try {
            if (generator == null) generator = new ToneGenerator(AudioManager.STREAM_SYSTEM, 35);
            generator.startTone(type == LAUNCH ? ToneGenerator.TONE_PROP_ACK
                    : ToneGenerator.TONE_PROP_BEEP, type == LAUNCH ? 90 : 35);
        } catch (RuntimeException ignored) {
            // Some TV firmware does not expose a system tone generator.
        }
    }
}
