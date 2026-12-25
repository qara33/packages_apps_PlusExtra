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
import android.os.UserHandle;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreferenceCompat;

import com.android.internal.util.losplus.HideDeveloperStatusUtils;
import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Per-app picker to hide ADB and Developer Options status from selected user apps.
 * Stores package names in {@link Settings.Secure#HIDE_DEVELOPER_STATUS}. Zero background service.
 */
public class HideDevStatusFragment extends SettingsPreferenceFragment {

    private final HideDeveloperStatusUtils mUtils = new HideDeveloperStatusUtils();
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
            activity.setTitle(R.string.hide_developer_status_title);
        }
        Context prefContext = getPrefContext();
        PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(prefContext);
        screen.setTitle(R.string.hide_developer_status_title);
        setPreferenceScreen(screen);

        Preference loading = new Preference(prefContext);
        loading.setTitle("Loading apps…");
        loading.setEnabled(false);
        screen.addPreference(loading);

        final Context appContext = prefContext.getApplicationContext();
        final int userId = UserHandle.myUserId();
        mExecutor = Executors.newSingleThreadExecutor();
        mExecutor.execute(() -> {
            List<AppEntry> entries = loadApps(appContext);
            mMainHandler.post(() -> bindApps(screen, appContext, userId, entries));
        });
    }

    private List<AppEntry> loadApps(Context appContext) {
        PackageManager pm = appContext.getPackageManager();
        Set<String> hidden = HideDeveloperStatusUtils.getApps(appContext);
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
            entries.add(new AppEntry(ai.packageName, label, icon, hidden.contains(ai.packageName)));
        }
        entries.sort(Comparator
                .comparing((AppEntry e) -> !e.checked)
                .thenComparing(e -> e.label, String.CASE_INSENSITIVE_ORDER));
        return entries;
    }

    private void bindApps(PreferenceScreen screen, Context appContext, int userId,
            List<AppEntry> entries) {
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
                if (Boolean.TRUE.equals(newValue)) {
                    mUtils.addApp(appContext, entry.packageName, userId);
                } else {
                    mUtils.removeApp(appContext, entry.packageName, userId);
                }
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
