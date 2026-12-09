/*
 * Copyright (C) 2026 nullpointer1101
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.pipacontrols.touch;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.preference.PreferenceManager;

import org.lineageos.pipacontrols.utils.FileUtils;

public final class BigCoresTouchUtils {

    private static final String TAG = "BigCoresOnTouch";

    public static final String PREF_KEY = "big_cores_touch_key";

    private static final String PATH_612 = "/proc/sys/walt/input_boost/sched_boost_on_input";
    private static final String PATH_419 = "/sys/devices/system/cpu/cpu_boost/sched_boost_on_input";

    private BigCoresTouchUtils() {}

    private static String resolvePath() {
        return FileUtils.firstExistingPath(PATH_612, PATH_419);
    }

    public static boolean isSupported() {
        return resolvePath() != null;
    }

    public static void apply(boolean enabled) {
        String path = resolvePath();
        if (path == null) return;
        FileUtils.writeLine(path, enabled ? "1" : "0");
        Log.i(TAG, "Big cores on touch: " + enabled);
    }

    public static void restore(Context context) {
        if (!isSupported()) return;
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        apply(prefs.getBoolean(PREF_KEY, false));
    }
}
