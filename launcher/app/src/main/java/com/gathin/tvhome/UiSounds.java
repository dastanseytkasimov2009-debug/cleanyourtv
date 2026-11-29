package com.gathin.tvhome;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

/** Plays the startup sound at 110% and UI clicks at 90% volume. */
final class UiSounds {
    static final String PREF_KEY = "ui_sounds";

    private static SoundPool pool;
    private static int startupSound;
    private static int clickSound;
    private static boolean startupPending;
    private static boolean startupLoaded;
    private static boolean clickLoaded;

    private UiSounds() {}

    static synchronized void init(Context context) {
        if (pool != null) return;
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        pool = new SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(attributes)
                .build();
        pool.setOnLoadCompleteListener((soundPool, sampleId, status) -> {
            synchronized (UiSounds.class) {
                if (status != 0) return;
                if (sampleId == startupSound) {
                    startupLoaded = true;
                    if (startupPending) {
                        startupPending = false;
                        playStartupSound();
                    }
                } else if (sampleId == clickSound) {
                    clickLoaded = true;
                }
            }
        });
        startupSound = pool.load(context.getApplicationContext(), R.raw.startup, 1);
        clickSound = pool.load(context.getApplicationContext(), R.raw.ui_click_2, 1);
    }

    static synchronized void playStartup(Context context) {
        if (!enabled(context)) return;
        init(context);
        if (!startupLoaded) {
            startupPending = true;
            return;
        }
        playStartupSound();
    }

    static synchronized void playClick(Context context) {
        if (!enabled(context)) return;
        init(context);
        if (clickLoaded) pool.play(clickSound, 0.9f, 0.9f, 1, 0, 1.0f);
    }

    private static boolean enabled(Context context) {
        return context.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE)
                .getBoolean(PREF_KEY, true);
    }

    private static void playStartupSound() {
        if (pool != null && startupSound != 0) pool.play(startupSound, 1.1f, 1.1f, 1, 0, 1.0f);
    }
}
