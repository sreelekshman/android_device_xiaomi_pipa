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

import org.lineageos.pipacontrols.performance.cpugovernor.CpuGovernorUtils;
import org.lineageos.pipacontrols.utils.FileUtils;

public final class CpuRampSpeedUtils {

    private static final String TAG = "CpuRampSpeed";

    public static final String PREF_KEY = "cpu_ramp_speed_key";

    public static final String PRESET_BATTERY    = "battery";
    public static final String PRESET_DEFAULT    = "default";
    public static final String PRESET_RESPONSIVE = "responsive";

    private static final String CPU_BASE    = "/sys/devices/system/cpu/";
    private static final String POLICY_BASE = "/sys/devices/system/cpu/cpufreq/";
    private static final String[] POLICIES  = { "policy0", "policy4", "policy7" };
    private static final String[] CPUS      = { "cpu0", "cpu4", "cpu7" };

    private CpuRampSpeedUtils() {}

    private static String resolveClusterDir(int clusterIdx) {
        String policy = POLICIES[clusterIdx];
        String cpu    = CPUS[clusterIdx];
        return FileUtils.firstExistingPath(
                POLICY_BASE + policy + "/walt",
                POLICY_BASE + policy + "/schedutil",
                CPU_BASE + cpu + "/cpufreq/schedutil");
    }

    // Supported when WALT or schedutil tunable directories exist or either governor is available
    public static boolean isSupported() {
        return resolveClusterDir(0) != null
                || CpuGovernorUtils.hasGovernor(CpuGovernorUtils.GOV_WALT)
                || CpuGovernorUtils.hasGovernor(CpuGovernorUtils.GOV_SCHEDUTIL);
    }

    public static void apply(String preset) {
        switch (preset) {
            case PRESET_BATTERY:
                writeCluster(0, 1075200, 95, 0);
                writeCluster(1, 1401600, 95, 0);
                writeCluster(2, 1401600, 95, 0);
                break;
            case PRESET_RESPONSIVE:
                writeCluster(0, 1401600, 70, 5000);
                writeCluster(1, 1766400, 70, 5000);
                writeCluster(2, 1862400, 70, 5000);
                break;
            default:
                writeCluster(0, 1248000, 90, 0);
                writeCluster(1, 1574400, 90, 0);
                writeCluster(2, 1632000, 90, 0);
                break;
        }
        Log.i(TAG, "CPU ramp speed preset applied: " + preset);
    }

    public static void restore(Context context) {
        if (!isSupported()) return;
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        apply(prefs.getString(PREF_KEY, PRESET_DEFAULT));
    }

    private static void writeCluster(int clusterIdx, int hispeedFreq,
                                     int hispeedLoad, int downRateLimit) {
        String dir = resolveClusterDir(clusterIdx);
        if (dir == null) {
            Log.w(TAG, "No active WALT/schedutil tunable directory for " + POLICIES[clusterIdx]);
            return;
        }
        FileUtils.writeLine(dir + "/hispeed_freq",       String.valueOf(hispeedFreq));
        FileUtils.writeLine(dir + "/hispeed_load",       String.valueOf(hispeedLoad));
        FileUtils.writeLine(dir + "/down_rate_limit_us", String.valueOf(downRateLimit));
    }
}
