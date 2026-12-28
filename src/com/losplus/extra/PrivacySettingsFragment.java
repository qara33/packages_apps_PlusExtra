/*
 * SPDX-FileCopyrightText: 2026 LOS+ Community Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.losplus.extra;

import android.app.settings.SettingsEnums;
import android.content.ContentResolver;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;

import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;
import com.android.settings.security.applock.AppLockPreferenceController;

public class PrivacySettingsFragment extends SettingsPreferenceFragment
        implements Preference.OnPreferenceChangeListener {

    private static final String KEY_FAKE_LOCATION_PRESET = "fake_location_preset";
    private static final String KEY_APP_LOCK = "app_lock_settings_entry";

    private ListPreference mFakeLocationPreset;
    private Preference mAppLockPref;
    private AppLockPreferenceController mAppLockController;

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.plus_privacy);

        mAppLockPref = findPreference(KEY_APP_LOCK);
        if (mAppLockPref != null && getContext() != null) {
            mAppLockController = new AppLockPreferenceController(getContext(), KEY_APP_LOCK);
            mAppLockPref.setVisible(mAppLockController.isAvailable());
            if (mAppLockController.isAvailable()) {
                mAppLockPref.setSummary(mAppLockController.getSummary());
                mAppLockController.refreshSummaryAsync(mAppLockPref);
            }
        }

        mFakeLocationPreset = findPreference(KEY_FAKE_LOCATION_PRESET);
        if (mFakeLocationPreset != null) {
            mFakeLocationPreset.setValue(readCurrentLocationPreset());
            mFakeLocationPreset.setOnPreferenceChangeListener(this);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mAppLockPref != null && mAppLockController != null && mAppLockController.isAvailable()) {
            mAppLockController.refreshSummaryAsync(mAppLockPref);
        }
    }

    private String readCurrentLocationPreset() {
        ContentResolver cr = getContentResolver();
        String lat = Settings.Secure.getStringForUser(
                cr, Settings.Secure.FAKE_LOCATION_LAT, UserHandle.USER_CURRENT);
        String lng = Settings.Secure.getStringForUser(
                cr, Settings.Secure.FAKE_LOCATION_LNG, UserHandle.USER_CURRENT);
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
                Settings.Secure.putStringForUser(
                        cr, Settings.Secure.FAKE_LOCATION_LAT, parts[0].trim(),
                        UserHandle.USER_CURRENT);
                Settings.Secure.putStringForUser(
                        cr, Settings.Secure.FAKE_LOCATION_LNG, parts[1].trim(),
                        UserHandle.USER_CURRENT);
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
