/*
 * SPDX-FileCopyrightText: 2026 TopexGuy / LOS+ Community Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.losplus.extra;

import android.app.Activity;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreferenceCompat;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Per-app picker for Sensor Block (blocks significant motion, accelerometer, and
 * linear acceleration for selected user apps when {@link Settings.Global#SENSOR_BLOCK}=1).
 * Uses pipe-delimited storage matching SystemSensorManager. Zero background service.
 */
public class SensorBlockFragment extends SettingsPreferenceFragment {

    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private ExecutorService mExecutor;

    private static final class AppEntry {
        final String packageName;
        final String label;
        final Drawable icon;
        final boolean checked;

        AppEntry(String packageName, String label, Drawable icon, boolean checked) {
            this.packageName = packageName;
            this.label = label;
            this.icon = icon;
            this.checked = checked;
        }
    }

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        Activity activity = getActivity();
        if (activity != null) {
            activity.setTitle(R.string.sensor_block_title);
        }
        Context prefContext = getPrefContext();
        PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(prefContext);
        screen.setTitle(R.string.sensor_block_title);
        setPreferenceScreen(screen);

        Preference loading = new Preference(prefContext);
        loading.setTitle("Loading apps…");
        loading.setEnabled(false);
        screen.addPreference(loading);

        final Context appContext = prefContext.getApplicationContext();
        mExecutor = Executors.newSingleThreadExecutor();
        mExecutor.execute(() -> {
            List<AppEntry> entries = loadApps(appContext);
            mMainHandler.post(() -> bindApps(screen, appContext, entries));
        });
    }

    private Set<String> loadBlocked(Context context) {
        Set<String> out = new HashSet<>();
        String raw = Settings.Global.getString(
                context.getContentResolver(), Settings.Global.SENSOR_BLOCKED_APP);
        if (raw == null || raw.isEmpty()) {
            return out;
        }
        for (String pkg : TextUtils.split(raw, "\\|")) {
            String trimmed = pkg.trim();
            if (!trimmed.isEmpty()) {
                out.add(trimmed);
            }
        }
        return out;
    }

    private void saveBlocked(Context context, Set<String> blocked) {
        Settings.Global.putString(
                context.getContentResolver(),
                Settings.Global.SENSOR_BLOCKED_APP,
                TextUtils.join("|", blocked));
    }

    private List<AppEntry> loadApps(Context appContext) {
        PackageManager pm = appContext.getPackageManager();
        Set<String> blocked = loadBlocked(appContext);
        List<AppEntry> entries = new ArrayList<>();
        for (ApplicationInfo ai : pm.getInstalledApplications(0)) {
            if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) {
                continue;
            }
            String label = ai.packageName;
            try {
                CharSequence cs = ai.loadLabel(pm);
                if (cs != null && cs.length() > 0) {
                    label = cs.toString();
                }
            } catch (RuntimeException ignored) {
                // Keep package name fallback.
            }
            Drawable icon = null;
            try {
                icon = ai.loadIcon(pm);
            } catch (RuntimeException ignored) {
                // Render without icon rather than failing the screen.
            }
            entries.add(new AppEntry(ai.packageName, label, icon, blocked.contains(ai.packageName)));
        }
        entries.sort(Comparator
                .comparing((AppEntry e) -> !e.checked)
                .thenComparing(e -> e.label, String.CASE_INSENSITIVE_ORDER));
        return entries;
    }

    private void bindApps(PreferenceScreen screen, Context appContext, List<AppEntry> entries) {
        if (!isAdded() || isDetached() || getActivity() == null) {
            return;
        }
        Context prefContext = getPrefContext();
        screen.removeAll();
        if (entries.isEmpty()) {
            Preference empty = new Preference(prefContext);
            empty.setTitle("No user apps found");
            empty.setEnabled(false);
            screen.addPreference(empty);
            return;
        }
        for (AppEntry entry : entries) {
            SwitchPreferenceCompat pref = new SwitchPreferenceCompat(prefContext);
            pref.setKey(entry.packageName);
            pref.setTitle(entry.label);
            pref.setSummary(entry.packageName);
            if (entry.icon != null) {
                pref.setIcon(entry.icon);
            }
            pref.setPersistent(false);
            pref.setChecked(entry.checked);
            pref.setOnPreferenceChangeListener((preference, newValue) -> {
                Set<String> current = loadBlocked(appContext);
                if (Boolean.TRUE.equals(newValue)) {
                    current.add(entry.packageName);
                } else {
                    current.remove(entry.packageName);
                }
                saveBlocked(appContext, current);
                return true;
            });
            screen.addPreference(pref);
        }
    }

    @Override
    public void onDestroy() {
        mMainHandler.removeCallbacksAndMessages(null);
        if (mExecutor != null) {
            mExecutor.shutdownNow();
            mExecutor = null;
        }
        super.onDestroy();
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }
}
