/*
 * SPDX-FileCopyrightText: 2026 LOS+ Community Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.losplus.extra;

import android.app.settings.SettingsEnums;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Outline;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

public class PlusExtra extends SettingsPreferenceFragment {

    private static final int MENU_ABOUT = Menu.FIRST;

    private static final String URL_GITHUB = "https://github.com/TopexGuy";
    private static final String URL_COMMUNITY = "https://t.me/TheToplexy/";
    private static final String URL_TELEGRAM = "https://t.me/TopexGuy";
    private static final String URL_DONATE = "https://t.me/TheToplexy/11/8295";

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        addPreferencesFromResource(R.xml.plus_extra);
        setHasOptionsMenu(true);
    }

    @Override
    public void onCreateOptionsMenu(Menu menu, MenuInflater inflater) {
        final MenuItem about = menu.add(Menu.NONE, MENU_ABOUT, Menu.NONE, R.string.plus_about_title);
        about.setIcon(R.drawable.ic_info);
        about.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        super.onCreateOptionsMenu(menu, inflater);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == MENU_ABOUT) {
            showAboutDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showAboutDialog() {
        final View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.plus_about_dialog, null);
        final ImageView avatar = view.findViewById(R.id.plus_about_avatar);
        avatar.setClipToOutline(true);
        avatar.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View v, Outline outline) {
                outline.setOval(0, 0, v.getWidth(), v.getHeight());
            }
        });
        bindLink(view, R.id.plus_about_github, URL_GITHUB);
        bindLink(view, R.id.plus_about_telegram, URL_TELEGRAM);
        bindLink(view, R.id.plus_about_community, URL_COMMUNITY);
        bindLink(view, R.id.plus_about_donate, URL_DONATE);

        new AlertDialog.Builder(requireContext())
                .setView(view)
                .setPositiveButton(R.string.plus_about_dismiss, null)
                .show();
    }

    private void bindLink(View root, int id, String url) {
        final View btn = root.findViewById(id);
        if (btn != null) {
            btn.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                } catch (ActivityNotFoundException e) {
                    Toast.makeText(requireContext(), R.string.plus_about_link_unavailable,
                            Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.PAGE_UNKNOWN;
    }
}
