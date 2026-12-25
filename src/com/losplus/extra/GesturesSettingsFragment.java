/*
 * SPDX-FileCopyrightText: 2026 LOS+ Community Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.losplus.extra;

import android.app.settings.SettingsEnums;
import android.os.Bundle;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

public class GesturesSettingsFragment extends SettingsPreferenceFragment {

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.plus_gestures);
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }
}
