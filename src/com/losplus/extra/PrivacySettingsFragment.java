/*
 * SPDX-FileCopyrightText: 2026 LOS+ Community Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.losplus.extra;

import android.app.settings.SettingsEnums;
import android.content.ContentResolver;
import android.os.Bundle;
import android.provider.Settings;

import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

public class PrivacySettingsFragment extends SettingsPreferenceFragment
        implements Preference.OnPreferenceChangeListener {

    private static final String KEY_FAKE_LOCATION_PRESET = "fake_location_preset";

    private ListPreference mFakeLocationPreset;

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.plus_privacy);

        mFakeLocationPreset = findPreference(KEY_FAKE_LOCATION_PRESET);
        if (mFakeLocationPreset != null) {
            mFakeLocationPreset.setValue(readCurrentLocationPreset());
            mFakeLocationPreset.setOnPreferenceChangeListener(this);
        }
    }

    private String readCurrentLocationPreset() {
        ContentResolver cr = getContentResolver();
        String lat = Settings.Secure.getString(cr, Settings.Secure.FAKE_LOCATION_LAT);
        String lng = Settings.Secure.getString(cr, Settings.Secure.FAKE_LOCATION_LNG);
        if (lat == null || lng == null) return "0.0,0.0";
        return lat.trim() + "," + lng.trim();
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (preference == mFakeLocationPreset && newValue instanceof String) {
            String coords = (String) newValue;
            String[] parts = coords.split(",");
            if (parts.length == 2) {
                ContentResolver cr = getContentResolver();
                Settings.Secure.putString(cr, Settings.Secure.FAKE_LOCATION_LAT, parts[0].trim());
                Settings.Secure.putString(cr, Settings.Secure.FAKE_LOCATION_LNG, parts[1].trim());
            }
            return true;
        }
        return false;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }
}
