/*
 * SPDX-FileCopyrightText: 2026 LOS+ Community Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.losplus.extra;

import android.app.settings.SettingsEnums;
import android.hardware.display.ColorDisplayManager;
import android.os.Bundle;
import android.os.SystemProperties;
import android.provider.Settings;
import android.view.CrossWindowBlurListeners;

import androidx.preference.Preference;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

import java.util.Locale;

public class InterfaceSettingsFragment extends SettingsPreferenceFragment
        implements Preference.OnPreferenceChangeListener {

    private static final String KEY_WINDOW_BLUR_ENABLED = "window_blur_enabled";
    private static final String KEY_AX_BLUR_ENABLED = "ax_blur_enabled";
    private static final String KEY_SYSTEM_BLUR_RADIUS = "system_blur_radius";
    private static final String KEY_SYSTEM_BLUR_RADIUS_PCT = "system_blur_radius_pct";
    private static final String KEY_QS_PANEL_STYLE = "qs_panel_style";
    private static final String KEY_QS_TILE_SHAPE = "qs_tile_shape";
    private static final String KEY_QS_TILE_ICON_SHAPE = "qs_tile_icon_shape";
    private static final String KEY_QS_TILE_LABEL_HIDE = "qs_tile_label_hide";
    private static final String KEY_DISPLAY_ENGINE_MODE = "display_engine_mode";
    private static final String PROP_DISPLAY_ENGINE_ENABLED =
            "persist.display.reality.engine.enabled";

    private SwitchPreferenceCompat mWindowBlurEnabled;
    private SwitchPreferenceCompat mAxBlurEnabled;
    private Preference mSystemBlurRadius;
    private Preference mQsPanelStyle;
    private Preference mQsTileShape;
    private Preference mQsTileIconShape;
    private Preference mQsTileLabelHide;

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.plus_interface);

        final boolean blurSupported = CrossWindowBlurListeners.CROSS_WINDOW_BLUR_SUPPORTED;
        mWindowBlurEnabled = findPreference(KEY_WINDOW_BLUR_ENABLED);
        if (mWindowBlurEnabled != null) {
            if (!blurSupported) {
                mWindowBlurEnabled.setVisible(false);
            } else {
                boolean blurDisabled = Settings.Global.getInt(
                        getContentResolver(),
                        Settings.Global.DISABLE_WINDOW_BLURS,
                        0) == 1;
                mWindowBlurEnabled.setChecked(!blurDisabled);
                mWindowBlurEnabled.setOnPreferenceChangeListener(this);
            }
        }

        mSystemBlurRadius = findPreference(KEY_SYSTEM_BLUR_RADIUS);
        if (mSystemBlurRadius != null) {
            if (!blurSupported) {
                mSystemBlurRadius.setVisible(false);
            } else {
                mSystemBlurRadius.setOnPreferenceChangeListener(this);
            }
        }

        mAxBlurEnabled = findPreference(KEY_AX_BLUR_ENABLED);
        if (mAxBlurEnabled != null && !blurSupported) {
            mAxBlurEnabled.setVisible(false);
        }

        mQsPanelStyle = findPreference(KEY_QS_PANEL_STYLE);
        mQsTileShape = findPreference(KEY_QS_TILE_SHAPE);
        mQsTileIconShape = findPreference(KEY_QS_TILE_ICON_SHAPE);
        mQsTileLabelHide = findPreference(KEY_QS_TILE_LABEL_HIDE);
        if (mQsPanelStyle != null) {
            mQsPanelStyle.setOnPreferenceChangeListener(this);
            int currentStyle = Settings.System.getIntForUser(
                    getContentResolver(),
                    KEY_QS_PANEL_STYLE,
                    0,
                    android.os.UserHandle.USER_CURRENT);
            updateQsPreferenceStates(currentStyle);
        }

        Preference displayEnginePref = findPreference(KEY_DISPLAY_ENGINE_MODE);
        if (displayEnginePref != null) {
            boolean supported = getContext() != null
                    && ColorDisplayManager.isColorTransformAccelerated(getContext())
                    && isDisplayEngineHardwareSupported();
            displayEnginePref.setVisible(supported);
        }
    }

    private static boolean isDisplayEngineHardwareSupported() {
        String prop = SystemProperties.get(PROP_DISPLAY_ENGINE_ENABLED, "");
        if (!prop.isEmpty()) {
            return "true".equalsIgnoreCase(prop) || "1".equals(prop);
        }
        String hw = (SystemProperties.get("ro.hardware", "")
                + " " + SystemProperties.get("ro.board.platform", "")
                + " " + SystemProperties.get("ro.boot.hardware", "")).toLowerCase(Locale.ROOT);
        for (String token : hw.split("[\\s,._-]+")) {
            if (token.startsWith("mt") || token.equals("mediatek")) {
                return false;
            }
        }
        return true;
    }

    private void updateQsPreferenceStates(int style) {
        final boolean isClassic = style == 1;
        if (mQsTileShape != null) {
            mQsTileShape.setEnabled(!isClassic);
        }
        if (mQsTileIconShape != null) {
            mQsTileIconShape.setEnabled(isClassic);
        }
        if (mQsTileLabelHide != null) {
            mQsTileLabelHide.setEnabled(isClassic);
        }
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        if (preference == mQsPanelStyle && newValue instanceof String) {
            try {
                updateQsPreferenceStates(Integer.parseInt((String) newValue));
            } catch (NumberFormatException ignored) {
                return false;
            }
            return true;
        }
        if (preference == mWindowBlurEnabled) {
            boolean enabled = (Boolean) newValue;
            Settings.Global.putInt(
                    getContentResolver(),
                    Settings.Global.DISABLE_WINDOW_BLURS,
                    enabled ? 0 : 1);
            return true;
        }
        if (preference == mSystemBlurRadius && newValue instanceof Integer) {
            int radius = (Integer) newValue;
            float pct = Math.min(100f, Math.max(0f, (radius * 100f) / 150f));
            Settings.Secure.putFloatForUser(
                    getContentResolver(),
                    KEY_SYSTEM_BLUR_RADIUS_PCT,
                    pct,
                    android.os.UserHandle.USER_CURRENT);
            return true;
        }
        return false;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }
}
