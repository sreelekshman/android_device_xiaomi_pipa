/*
 * Copyright (C) 2026 nullpointer1101
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.pipacontrols.performance.cpuscheduler;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.preference.PreferenceManager;

import org.lineageos.pipacontrols.utils.FileUtils;

public final class CoreMigrationUtils {

    private static final String TAG = "CoreMigration";

    public static final String PREF_KEY = "core_migration_key";

    public static final String PRESET_CONSERVATIVE = "conservative";
    public static final String PRESET_DEFAULT      = "default";
    public static final String PRESET_AGGRESSIVE   = "aggressive";

    private static final String PATH_UPMIGRATE_612        = "/proc/sys/walt/sched_upmigrate";
    private static final String PATH_DOWNMIGRATE_612      = "/proc/sys/walt/sched_downmigrate";
    private static final String PATH_GROUP_UPMIGRATE_612  = "/proc/sys/walt/sched_group_upmigrate";
    private static final String PATH_GROUP_DOWNMIGRATE_612= "/proc/sys/walt/sched_group_downmigrate";

    private static final String PATH_UPMIGRATE_419        = "/proc/sys/kernel/sched_upmigrate";
    private static final String PATH_DOWNMIGRATE_419      = "/proc/sys/kernel/sched_downmigrate";
    private static final String PATH_GROUP_UPMIGRATE_419  = "/proc/sys/kernel/sched_group_upmigrate";
    private static final String PATH_GROUP_DOWNMIGRATE_419= "/proc/sys/kernel/sched_group_downmigrate";

    private CoreMigrationUtils() {}

    private static String resolveUpmigratePath() {
        return FileUtils.firstExistingPath(PATH_UPMIGRATE_612, PATH_UPMIGRATE_419);
    }

    private static String resolveDownmigratePath() {
        return FileUtils.firstExistingPath(PATH_DOWNMIGRATE_612, PATH_DOWNMIGRATE_419);
    }

    private static String resolveGroupUpmigratePath() {
        return FileUtils.firstExistingPath(PATH_GROUP_UPMIGRATE_612, PATH_GROUP_UPMIGRATE_419);
    }

    private static String resolveGroupDownmigratePath() {
        return FileUtils.firstExistingPath(PATH_GROUP_DOWNMIGRATE_612, PATH_GROUP_DOWNMIGRATE_419);
    }

    public static boolean isSupported() {
        return resolveUpmigratePath() != null && resolveDownmigratePath() != null;
    }

    // Kernel enforces down < up at write time, so retry down-first if raising up is rejected (e.g. conservative -> aggressive)
    private static void writeThresholdPair(String upPath, String upVal,
                                           String downPath, String downVal) {
        if (upPath == null || downPath == null) return;
        if (FileUtils.writeLine(upPath, upVal)) {
            FileUtils.writeLine(downPath, downVal);
        } else {
            FileUtils.writeLine(downPath, downVal);
            FileUtils.writeLine(upPath, upVal);
        }
    }

    public static void apply(String preset) {
        String upPath = resolveUpmigratePath();
        String downPath = resolveDownmigratePath();
        String gUpPath = resolveGroupUpmigratePath();
        String gDownPath = resolveGroupDownmigratePath();

        switch (preset) {
            case PRESET_CONSERVATIVE:
                writeThresholdPair(upPath,  "98 98", downPath,  "90 90");
                writeThresholdPair(gUpPath, "120",   gDownPath, "100");
                break;
            case PRESET_AGGRESSIVE:
                writeThresholdPair(upPath,  "85 85", downPath,  "75 75");
                writeThresholdPair(gUpPath, "80",    gDownPath, "65");
                break;
            default: // default
                writeThresholdPair(upPath,  "95 95", downPath,  "85 85");
                writeThresholdPair(gUpPath, "100",   gDownPath, "85");
                break;
        }
        Log.i(TAG, "Core migration preset applied: " + preset);
    }

    public static void restore(Context context) {
        if (!isSupported()) return;
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        apply(prefs.getString(PREF_KEY, PRESET_DEFAULT));
    }
}
