package com.infigram.features;

import android.content.Context;

import androidx.annotation.NonNull;

/**
 * Central hook entry points called by minimal 1-line bridges in TMessagesProj.
 */
public final class InfigramHooks {

    private InfigramHooks() {
    }

    public static void onApplicationCreate(@NonNull Context appContext) {
        InfigramConfig.init(appContext);
    }
}
