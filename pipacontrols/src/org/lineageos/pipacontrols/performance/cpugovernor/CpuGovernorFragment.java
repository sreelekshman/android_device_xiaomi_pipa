/*
 * Copyright (C) 2026 nullpointer1101
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.pipacontrols.performance.cpugovernor;

import android.os.Bundle;
import android.util.Log;

import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.settingslib.widget.SettingsBasePreferenceFragment;

import org.lineageos.pipacontrols.R;

import java.util.ArrayList;
import java.util.List;

public class CpuGovernorFragment extends SettingsBasePreferenceFragment
        implements Preference.OnPreferenceChangeListener {

    private static final String TAG = "CpuGovernor";

    private ListPreference mGovPref;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        addPreferencesFromResource(R.xml.cpu_governor);

        mGovPref = findPreference(CpuGovernorUtils.PREF_KEY);
        if (mGovPref == null) return;

        if (!CpuGovernorUtils.isSupported()) {
            mGovPref.setEnabled(false);
            mGovPref.setSummary(R.string.cpu_governor_not_supported);
            return;
        }

        CharSequence[] allEntries = mGovPref.getEntries();
        CharSequence[] allValues  = mGovPref.getEntryValues();
        List<CharSequence> filteredEntries = new ArrayList<>();
        List<CharSequence> filteredValues  = new ArrayList<>();
        for (int i = 0; i < allValues.length; i++) {
            String gov = allValues[i].toString();
            if (CpuGovernorUtils.hasGovernor(gov)) {
                filteredEntries.add(allEntries[i]);
                filteredValues.add(allValues[i]);
            }
        }
        if (!filteredValues.isEmpty()) {
            mGovPref.setEntries(filteredEntries.toArray(new CharSequence[0]));
            mGovPref.setEntryValues(filteredValues.toArray(new CharSequence[0]));
        }

        String defaultGov = CpuGovernorUtils.getDefaultGovernor();
        String current = mGovPref.getValue();
        if (current == null || !CpuGovernorUtils.hasGovernor(current)) {
            mGovPref.setValue(defaultGov);
            current = defaultGov;
        }

        mGovPref.setOnPreferenceChangeListener(this);
        updateSummary(current);
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        String governor = (String) newValue;
        new Thread(() -> CpuGovernorUtils.apply(governor), "cpu-gov-apply").start();
        updateSummary(governor);
        Log.i(TAG, "CPU governor changed to: " + governor);
        return true;
    }

    private void updateSummary(String governor) {
        if (mGovPref == null || governor == null) return;
        int idx = mGovPref.findIndexOfValue(governor);
        if (idx >= 0) mGovPref.setSummary(mGovPref.getEntries()[idx]);
    }
}
