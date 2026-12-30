/*
 * SPDX-FileCopyrightText: 2026 LOS+ Community Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.losplus.extra;

import android.app.Activity;
import android.app.settings.SettingsEnums;
import android.content.Intent;
import android.hardware.display.ColorDisplayManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.Log;
import android.view.CrossWindowBlurListeners;
import android.widget.Toast;

import androidx.preference.Preference;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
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
    private static final String KEY_DEPTH_SUBJECT_PICKER = "depth_wallpaper_subject_picker";
    private static final String KEY_DEPTH_SUBJECT_URI = "depth_wallpaper_subject_image_uri";
    private static final int REQUEST_PICK_DEPTH_SUBJECT = 1042;
    private static final String DEPTH_SUBJECT_DIR = "LineagePlus";
    private static final String DEPTH_SUBJECT_FILE = "depth_wallpaper_subject";
    private static final String SYSTEMUI_PACKAGE = "com.android.systemui";
    private static final String TAG = "InterfaceSettingsFragment";
    private static final String PROP_DISPLAY_ENGINE_ENABLED =
            "persist.display.reality.engine.enabled";

    private SwitchPreferenceCompat mWindowBlurEnabled;
    private SwitchPreferenceCompat mAxBlurEnabled;
    private Preference mSystemBlurRadius;
    private Preference mDepthSubjectPicker;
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

        mDepthSubjectPicker = findPreference(KEY_DEPTH_SUBJECT_PICKER);
        if (mDepthSubjectPicker != null) {
            updateDepthSubjectSummary();
            mDepthSubjectPicker.setOnPreferenceClickListener(pref -> {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("image/*");
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                        | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                startActivityForResult(intent, REQUEST_PICK_DEPTH_SUBJECT);
                return true;
            });
        }
    }

    private void updateDepthSubjectSummary() {
        if (mDepthSubjectPicker == null) {
            return;
        }
        String uriStr = Settings.System.getStringForUser(
                getContentResolver(),
                KEY_DEPTH_SUBJECT_URI,
                android.os.UserHandle.USER_CURRENT);
        // Older builds persisted a SAF content URI that SystemUI has no grant for.
        if (uriStr != null && uriStr.startsWith("content://") && getContext() != null) {
            try {
                getContext().grantUriPermission(SYSTEMUI_PACKAGE, Uri.parse(uriStr),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (SecurityException ignored) {
            }
        }
        mDepthSubjectPicker.setSummary(
                uriStr != null && !uriStr.isEmpty()
                        ? R.string.depth_wallpaper_subject_selected
                        : R.string.depth_wallpaper_subject_summary);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_PICK_DEPTH_SUBJECT
                || resultCode != Activity.RESULT_OK
                || data == null
                || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignored) {
            // Provider may not offer persistable grants.
        }
        // Persist a stable path readable by SystemUI instead of a SAF URI that
        // only this process has a persistable grant for.
        String subjectPath = copyDepthSubject(uri);
        if (subjectPath == null) {
            Toast.makeText(requireContext(), R.string.depth_wallpaper_subject_error,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        Settings.System.putStringForUser(
                getContentResolver(),
                KEY_DEPTH_SUBJECT_URI,
                subjectPath,
                android.os.UserHandle.USER_CURRENT);
        updateDepthSubjectSummary();
    }

    private String copyDepthSubject(Uri uri) {
        File dir = new File(Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_PICTURES), DEPTH_SUBJECT_DIR);
        if (!dir.exists() && !dir.mkdirs()) {
            Log.e(TAG, "Unable to create depth wallpaper subject directory: " + dir);
            return null;
        }
        File dest = new File(dir, DEPTH_SUBJECT_FILE);
        try (InputStream in = getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(dest)) {
            if (in == null) {
                return null;
            }
            byte[] buffer = new byte[8192];
            int count;
            while ((count = in.read(buffer)) > 0) {
                out.write(buffer, 0, count);
            }
            return dest.getAbsolutePath();
        } catch (IOException | SecurityException e) {
            Log.e(TAG, "Unable to copy depth wallpaper subject", e);
            return null;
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
