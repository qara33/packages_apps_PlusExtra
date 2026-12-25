/*
 * SPDX-FileCopyrightText: 2026 LOS+ Community Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.losplus.extra;

import android.app.settings.SettingsEnums;
import android.os.Bundle;
import android.os.UserHandle;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

import org.json.JSONArray;

import java.util.LinkedHashSet;
import java.util.Set;

public class DynamicBarEventsFragment extends SettingsPreferenceFragment
        implements Preference.OnPreferenceChangeListener {

    private static final String[] EVENT_TYPES = {
            "media",
            "call",
            "notification",
            "app_switch",
            "clipboard",
            "charging",
            "bluetooth",
            "hotspot",
            "vpn",
            "ringer",
            "alarm",
            "timer",
            "stopwatch",
            "torch",
            "biometric_unlock",
            "audio_recording",
            "sports",
            "promoted_ongoing",
    };

    private static final String KEY_PREFIX = "ax_dynamic_bar_event_";

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.plus_dynamic_bar_events);

        Set<String> disabled = readDisabledEventTypes();
        for (String type : EVENT_TYPES) {
            SwitchPreferenceCompat pref = findPreference(KEY_PREFIX + type);
            if (pref != null) {
                pref.setChecked(!disabled.contains(type));
                pref.setOnPreferenceChangeListener(this);
            }
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        String key = preference.getKey();
        if (key == null || !key.startsWith(KEY_PREFIX)) {
            return false;
        }
        String type = key.substring(KEY_PREFIX.length());
        boolean enabled = (Boolean) newValue;
        Set<String> disabled = readDisabledEventTypes();
        if (enabled) {
            disabled.remove(type);
        } else {
            disabled.add(type);
        }
        writeDisabledEventTypes(disabled);
        return true;
    }

    private Set<String> readDisabledEventTypes() {
        Set<String> result = new LinkedHashSet<>();
        String json = Settings.Secure.getStringForUser(
                getContentResolver(),
                Settings.Secure.AX_DYNAMIC_BAR_EVENTS,
                UserHandle.USER_CURRENT);
        if (json == null || json.isEmpty()) {
            return result;
        }
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                String type = arr.optString(i, null);
                if (type != null && !type.isEmpty()) {
                    result.add(type);
                }
            }
        } catch (Exception ignored) {
            // Treat malformed JSON as empty.
        }
        return result;
    }

    private void writeDisabledEventTypes(Set<String> disabled) {
        JSONArray arr = new JSONArray();
        for (String type : disabled) {
            arr.put(type);
        }
        Settings.Secure.putStringForUser(
                getContentResolver(),
                Settings.Secure.AX_DYNAMIC_BAR_EVENTS,
                arr.toString(),
                UserHandle.USER_CURRENT);
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }
}
