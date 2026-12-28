/*
 * SPDX-FileCopyrightText: 2026 LOS+ Community Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.losplus.extra;

import android.app.settings.SettingsEnums;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;

import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

public class MiscSettingsFragment extends SettingsPreferenceFragment {

    private static final String KEY_GAMING_CATEGORY = "gaming_category";
    private static final String KEY_GAME_SETTINGS = "game_settings";

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.plus_misc);

        final PackageManager pm = getContext() != null ? getContext().getPackageManager() : null;
        if (pm == null) {
            return;
        }

        Preference gamePref = findPreference(KEY_GAME_SETTINGS);
        PreferenceCategory gamingCat = findPreference(KEY_GAMING_CATEGORY);
        boolean gameAvailable = isIntentResolvable(pm, gamePref != null ? gamePref.getIntent() : null);
        if (gamingCat != null) {
            gamingCat.setVisible(gameAvailable);
        }
    }

    private static boolean isIntentResolvable(PackageManager pm, Intent intent) {
        return intent != null && pm.resolveActivity(intent, 0) != null;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }
}
