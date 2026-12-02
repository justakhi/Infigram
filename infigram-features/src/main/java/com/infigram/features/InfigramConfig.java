package com.infigram.features;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Isolated preferences store for Infigram-specific features and toggles.
 */
public final class InfigramConfig {

    private static final String PREFS_NAME = "infigram_config";

    @Nullable
    private static volatile SharedPreferences prefs;

    private InfigramConfig() {
    }

    public static void init(@NonNull Context context) {
        if (prefs == null) {
            synchronized (InfigramConfig.class) {
                if (prefs == null) {
                    prefs = context.getApplicationContext()
                            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                }
            }
        }
    }

    public static boolean getBoolean(@NonNull String key, boolean defaultValue) {
        SharedPreferences sp = prefs;
        return sp != null ? sp.getBoolean(key, defaultValue) : defaultValue;
    }

    public static void setBoolean(@NonNull String key, boolean value) {
        SharedPreferences sp = prefs;
        if (sp != null) {
            sp.edit().putBoolean(key, value).apply();
        }
    }
}
