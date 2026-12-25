/*
 * SPDX-FileCopyrightText: 2026 LOS+ Community Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.losplus.extra;

import static android.net.NetworkPolicyManager.POLICY_REJECT_ALL;
import static android.net.NetworkPolicyManager.POLICY_REJECT_CELLULAR;
import static android.net.NetworkPolicyManager.POLICY_REJECT_VPN;
import static android.net.NetworkPolicyManager.POLICY_REJECT_WIFI;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.net.NetworkPolicyManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Centralized per-app network firewall backed directly by {@link NetworkPolicyManager}.
 * Zero VPN slot usage, zero background daemon. Also links to each app's runtime
 * permissions screen (mic, camera, location).
 */
public class AppFirewallFragment extends SettingsPreferenceFragment {

    private static final int[] POLICY_FLAGS = {
            POLICY_REJECT_ALL,
            POLICY_REJECT_WIFI,
            POLICY_REJECT_CELLULAR,
            POLICY_REJECT_VPN,
    };

    private static final String[] POLICY_LABELS = {
            "Block all network",
            "Block Wi-Fi",
            "Block mobile data",
            "Block VPN",
    };

    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private ExecutorService mExecutor;

    private static final class AppEntry {
        final String packageName;
        final String label;
        final int uid;
        final Drawable icon;
        int policy;

        AppEntry(String packageName, String label, int uid, Drawable icon, int policy) {
            this.packageName = packageName;
            this.label = label;
            this.uid = uid;
            this.icon = icon;
            this.policy = policy;
        }
    }

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        Activity activity = getActivity();
        if (activity != null) {
            activity.setTitle(R.string.app_firewall_title);
        }
        Context prefContext = getPrefContext();
        PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(prefContext);
        screen.setTitle(R.string.app_firewall_title);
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

    private List<AppEntry> loadApps(Context appContext) {
        PackageManager pm = appContext.getPackageManager();
        NetworkPolicyManager npm = NetworkPolicyManager.from(appContext);
        List<AppEntry> entries = new ArrayList<>();
        for (ApplicationInfo ai : pm.getInstalledApplications(0)) {
            if ((ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0) {
                continue;
            }
            if (pm.checkPermission(Manifest.permission.INTERNET, ai.packageName)
                    != PackageManager.PERMISSION_GRANTED) {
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
            int policy = 0;
            try {
                policy = npm.getUidPolicy(ai.uid);
            } catch (RuntimeException ignored) {
                // Leave as allowed if policy lookup fails.
            }
            entries.add(new AppEntry(ai.packageName, label, ai.uid, icon, policy));
        }
        entries.sort(Comparator
                .comparing((AppEntry e) -> (e.policy & anyRejectMask()) == 0)
                .thenComparing(e -> e.label, String.CASE_INSENSITIVE_ORDER));
        return entries;
    }

    private static int anyRejectMask() {
        return POLICY_REJECT_ALL | POLICY_REJECT_WIFI | POLICY_REJECT_CELLULAR | POLICY_REJECT_VPN;
    }

    private static String buildSummary(int policy) {
        if ((policy & POLICY_REJECT_ALL) != 0) {
            return "Blocked: All network";
        }
        List<String> blocked = new ArrayList<>();
        if ((policy & POLICY_REJECT_WIFI) != 0) blocked.add("Wi-Fi");
        if ((policy & POLICY_REJECT_CELLULAR) != 0) blocked.add("Mobile data");
        if ((policy & POLICY_REJECT_VPN) != 0) blocked.add("VPN");
        if (blocked.isEmpty()) {
            return "Allowed";
        }
        return "Blocked: " + String.join(", ", blocked);
    }

    private void bindApps(PreferenceScreen screen, Context appContext, List<AppEntry> entries) {
        if (!isAdded() || isDetached() || getActivity() == null) {
            return;
        }
        Context prefContext = getPrefContext();
        NetworkPolicyManager npm = NetworkPolicyManager.from(appContext);
        screen.removeAll();
        if (entries.isEmpty()) {
            Preference empty = new Preference(prefContext);
            empty.setTitle("No user apps with internet access found");
            empty.setEnabled(false);
            screen.addPreference(empty);
            return;
        }
        for (AppEntry entry : entries) {
            Preference pref = new Preference(prefContext);
            pref.setKey(entry.packageName);
            pref.setTitle(entry.label);
            pref.setSummary(buildSummary(entry.policy));
            if (entry.icon != null) {
                pref.setIcon(entry.icon);
            }
            pref.setOnPreferenceClickListener(p -> {
                showFirewallDialog(prefContext, npm, entry, p);
                return true;
            });
            screen.addPreference(pref);
        }
    }

    private void showFirewallDialog(Context dialogContext, NetworkPolicyManager npm,
            AppEntry entry, Preference pref) {
        boolean[] checked = new boolean[POLICY_FLAGS.length];
        for (int i = 0; i < POLICY_FLAGS.length; i++) {
            checked[i] = (entry.policy & POLICY_FLAGS[i]) != 0;
        }
        new AlertDialog.Builder(dialogContext)
                .setTitle(entry.label)
                .setMultiChoiceItems(POLICY_LABELS, checked, (dialog, which, isChecked) -> {
                    checked[which] = isChecked;
                })
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    for (int i = 0; i < POLICY_FLAGS.length; i++) {
                        try {
                            if (checked[i]) {
                                npm.addUidPolicy(entry.uid, POLICY_FLAGS[i]);
                            } else {
                                npm.removeUidPolicy(entry.uid, POLICY_FLAGS[i]);
                            }
                        } catch (RuntimeException ignored) {
                            // Ignore transient policy failures on individual flags.
                        }
                    }
                    try {
                        entry.policy = npm.getUidPolicy(entry.uid);
                    } catch (RuntimeException ignored) {
                        // Keep previous policy summary if refresh fails.
                    }
                    pref.setSummary(buildSummary(entry.policy));
                })
                .setNeutralButton("Permissions", (dialog, which) -> {
                    try {
                        Intent intent = new Intent(Intent.ACTION_MANAGE_APP_PERMISSIONS);
                        intent.putExtra(Intent.EXTRA_PACKAGE_NAME, entry.packageName);
                        startActivity(intent);
                    } catch (RuntimeException ignored) {
                        // Permission screen unavailable on this profile.
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mMainHandler.removeCallbacksAndMessages(null);
        if (mExecutor != null) {
            mExecutor.shutdownNow();
            mExecutor = null;
        }
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }
}
