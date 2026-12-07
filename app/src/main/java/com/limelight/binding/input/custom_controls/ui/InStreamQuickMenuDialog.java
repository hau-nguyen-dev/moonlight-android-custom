package com.limelight.binding.input.custom_controls.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;

import com.limelight.R;
import com.limelight.binding.input.custom_controls.model.ControlProfile;
import com.limelight.binding.input.custom_controls.view.CustomControlOverlay;

import java.util.ArrayList;
import java.util.List;

public final class InStreamQuickMenuDialog {
    public interface StreamMenuCallbacks {
        boolean hasVirtualGamepad();

        boolean isVirtualGamepadVisible();

        void setVirtualGamepadVisible(boolean visible);

        void toggleImeKeyboard();

        boolean isTrackpadMode();

        void toggleMouseMode();

        void exitStream();
    }

    private InStreamQuickMenuDialog() {
    }

    public static void show(final Context context,
                            final CustomControlOverlay overlay,
                            final StreamMenuCallbacks callbacks) {
        if (overlay == null) {
            return;
        }
        ControlProfile active = overlay.getActiveProfile();
        String profileLabel = active != null ? active.name : "Default";

        final List<String> labels = new ArrayList<>();
        final List<Runnable> actions = new ArrayList<>();

        labels.add(context.getString(overlay.isOverlayVisible()
                ? R.string.custom_controls_menu_hide_overlay
                : R.string.custom_controls_menu_show_overlay));
        actions.add(new Runnable() {
            @Override
            public void run() {
                overlay.toggleOverlayVisible();
            }
        });

        labels.add(context.getString(overlay.isEditMode()
                ? R.string.custom_controls_menu_exit_edit
                : R.string.custom_controls_menu_enter_edit));
        actions.add(new Runnable() {
            @Override
            public void run() {
                overlay.setEditMode(!overlay.isEditMode());
            }
        });

        labels.add(context.getString(R.string.custom_controls_menu_switch_profile, profileLabel));
        actions.add(new Runnable() {
            @Override
            public void run() {
                showProfileSwitcher(context, overlay);
            }
        });

        if (callbacks != null && callbacks.hasVirtualGamepad()) {
            final boolean currentlyVisible = callbacks.isVirtualGamepadVisible();
            labels.add(context.getString(currentlyVisible
                    ? R.string.custom_controls_menu_hide_gamepad
                    : R.string.custom_controls_menu_show_gamepad));
            actions.add(new Runnable() {
                @Override
                public void run() {
                    callbacks.setVirtualGamepadVisible(!currentlyVisible);
                }
            });
        }

        if (callbacks != null) {
            labels.add(context.getString(R.string.custom_controls_menu_toggle_ime));
            actions.add(new Runnable() {
                @Override
                public void run() {
                    callbacks.toggleImeKeyboard();
                }
            });

            labels.add(context.getString(callbacks.isTrackpadMode()
                    ? R.string.custom_controls_menu_switch_touch_mouse
                    : R.string.custom_controls_menu_switch_trackpad));
            actions.add(new Runnable() {
                @Override
                public void run() {
                    callbacks.toggleMouseMode();
                }
            });

            labels.add(context.getString(R.string.custom_controls_menu_exit_stream));
            actions.add(new Runnable() {
                @Override
                public void run() {
                    callbacks.exitStream();
                }
            });
        }

        new AlertDialog.Builder(context)
                .setTitle(context.getString(R.string.custom_controls_quick_menu_title) + " — " + profileLabel)
                .setItems(labels.toArray(new String[0]), new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which >= 0 && which < actions.size()) {
                            actions.get(which).run();
                        }
                    }
                })
                .setNegativeButton(R.string.custom_controls_menu_resume, null)
                .show();
    }

    private static void showProfileSwitcher(Context context, final CustomControlOverlay overlay) {
        final List<ControlProfile> profiles = overlay.getProfileManager().listProfiles();
        String activeId = overlay.getProfileManager().getActiveProfileId();
        String[] names = new String[profiles.size()];
        int checked = 0;
        for (int i = 0; i < profiles.size(); i++) {
            ControlProfile p = profiles.get(i);
            names[i] = p.name + " (" + p.items.size() + ")";
            if (p.id.equals(activeId)) {
                checked = i;
            }
        }

        new AlertDialog.Builder(context)
                .setTitle(R.string.custom_controls_switch_profile_title)
                .setSingleChoiceItems(names, checked, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which >= 0 && which < profiles.size()) {
                            overlay.switchProfile(profiles.get(which).id);
                        }
                        dialog.dismiss();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
