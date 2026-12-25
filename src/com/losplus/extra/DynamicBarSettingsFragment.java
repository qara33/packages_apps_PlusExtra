/*
 * SPDX-FileCopyrightText: 2026 LOS+ Community Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.losplus.extra;

import android.app.settings.SettingsEnums;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;

import androidx.preference.ListPreference;
import androidx.preference.Preference;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

public class DynamicBarSettingsFragment extends SettingsPreferenceFragment
        implements Preference.OnPreferenceChangeListener {

    private static final String KEY_DYNAMIC_BAR_CARD_STYLE = "ax_dynamic_bar_card_style";

    private ListPreference mDynamicBarCardStyle;

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.plus_dynamic_bar);

        mDynamicBarCardStyle = findPreference(KEY_DYNAMIC_BAR_CARD_STYLE);
        if (mDynamicBarCardStyle != null) {
            int cardStyle = Settings.Secure.getIntForUser(
                    getContentResolver(),
                    KEY_DYNAMIC_BAR_CARD_STYLE,
                    0,
                    UserHandle.USER_CURRENT);
            mDynamicBarCardStyle.setValue(String.valueOf(cardStyle));
            mDynamicBarCardStyle.setOnPreferenceChangeListener(this);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (preference == mDynamicBarCardStyle && newValue instanceof String) {
            final int cardStyle;
            try {
                cardStyle = Integer.parseInt((String) newValue);
            } catch (NumberFormatException ignored) {
                return false;
            }
            Settings.Secure.putIntForUser(
                    getContentResolver(),
                    KEY_DYNAMIC_BAR_CARD_STYLE,
                    cardStyle,
                    UserHandle.USER_CURRENT);
            return true;
        }
        return false;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }
}
