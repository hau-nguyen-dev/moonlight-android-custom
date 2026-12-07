package com.limelight.binding.input.custom_controls.view;

import android.content.Context;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.limelight.R;
import com.limelight.binding.input.custom_controls.input.CustomControlDispatcher;
import com.limelight.binding.input.custom_controls.input.CustomControlInputSink;
import com.limelight.binding.input.custom_controls.model.ControlProfile;
import com.limelight.binding.input.custom_controls.model.ControlProfileManager;
import com.limelight.binding.input.custom_controls.model.ControlType;
import com.limelight.binding.input.custom_controls.model.CustomControlItem;
import com.limelight.binding.input.custom_controls.ui.ControlPropertyDialog;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates rendering, positioning, Play/Edit switching, and lifecycle of custom virtual
 * keyboard/mouse controls directly inside the parent FrameLayout of StreamView.
 * Attaching children directly to hostLayout preserves Android touch-splitting with StreamView.
 */
public class CustomControlOverlay {
    public interface OverlayHostCallback {
        void onQuickMenuRequested();

        void onEditModeChanged(boolean editMode);
    }

    private final Context context;
    private final FrameLayout hostLayout;
    private final ControlProfileManager profileManager;
    private final CustomControlDispatcher dispatcher;
    private final float density;

    private final List<BaseControlView> controlViews = new ArrayList<>();
    private ControlProfile activeProfile;
    private String pinnedProfileId;

    private boolean overlayVisible = true;
    private boolean hiddenForPip = false;
    private boolean showFloatingMenu = true;
    private boolean editMode = false;

    private EditGridBackdropView editBackdrop;
    private LinearLayout editToolbar;
    private TextView emptyHintBanner;
    private FloatingMenuPill floatingMenuPill;
    private OverlayHostCallback hostCallback;

    private final View.OnLayoutChangeListener hostLayoutListener = new View.OnLayoutChangeListener() {
        @Override
        public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                   int oldLeft, int oldTop, int oldRight, int oldBottom) {
            int newW = right - left;
            int newH = bottom - top;
            int oldW = oldRight - oldLeft;
            int oldH = oldBottom - oldTop;
            if (newW != oldW || newH != oldH) {
                repositionAllViews();
            }
        }
    };

    public CustomControlOverlay(Context context, FrameLayout hostLayout, CustomControlInputSink sink) {
        this(context, hostLayout, sink, null);
    }

    public CustomControlOverlay(Context context, FrameLayout hostLayout, CustomControlInputSink sink, String pinnedProfileId) {
        this.context = context;
        this.hostLayout = hostLayout;
        this.profileManager = new ControlProfileManager(context);
        this.dispatcher = new CustomControlDispatcher(sink);
        this.density = context.getResources().getDisplayMetrics().density;
        this.pinnedProfileId = pinnedProfileId;

        this.hostLayout.addOnLayoutChangeListener(hostLayoutListener);
        reloadActiveProfile();
    }

    public void setHostCallback(OverlayHostCallback callback) {
        this.hostCallback = callback;
    }

    public void setShowFloatingMenu(boolean showFloatingMenu) {
        this.showFloatingMenu = showFloatingMenu;
        rebuildViews();
    }

    public boolean isOverlayVisible() {
        return overlayVisible;
    }

    public void setOverlayVisible(boolean visible) {
        if (this.overlayVisible == visible) {
            return;
        }
        this.overlayVisible = visible;
        if (!visible) {
            releaseAllInputs();
            if (editMode) {
                setEditMode(false);
            }
        }
        applyVisibility();
    }

    public void toggleOverlayVisible() {
        setOverlayVisible(!overlayVisible);
    }

    public boolean isEditMode() {
        return editMode;
    }

    public void setEditMode(boolean enabled) {
        if (this.editMode == enabled) {
            return;
        }
        this.editMode = enabled;
        releaseAllInputs();
        if (enabled && !overlayVisible) {
            overlayVisible = true;
        }
        rebuildViews();
        if (hostCallback != null) {
            hostCallback.onEditModeChanged(enabled);
        }
    }

    public void hideForPip() {
        if (!hiddenForPip) {
            hiddenForPip = true;
            releaseAllInputs();
            applyVisibility();
        }
    }

    public void restoreFromPip() {
        if (hiddenForPip) {
            hiddenForPip = false;
            applyVisibility();
        }
    }

    public ControlProfile getActiveProfile() {
        if (activeProfile == null) {
            if (pinnedProfileId != null) {
                activeProfile = profileManager.loadProfile(pinnedProfileId);
            }
            if (activeProfile == null) {
                activeProfile = profileManager.getActiveProfile();
            }
        }
        return activeProfile;
    }

    public ControlProfileManager getProfileManager() {
        return profileManager;
    }

    public void reloadActiveProfile() {
        releaseAllInputs();
        ControlProfile loaded = pinnedProfileId != null ? profileManager.loadProfile(pinnedProfileId) : null;
        activeProfile = loaded != null ? loaded : profileManager.getActiveProfile();
        rebuildViews();
    }

    public void switchProfile(String profileId) {
        if (pinnedProfileId != null) {
            pinnedProfileId = profileId;
        } else {
            profileManager.setActiveProfileId(profileId);
        }
        reloadActiveProfile();
    }

    public void releaseAllInputs() {
        dispatcher.releaseAll();
        for (BaseControlView view : controlViews) {
            view.resetVisualState();
            if (view instanceof ControlDrawerView) {
                ((ControlDrawerView) view).setExpanded(false);
            }
        }
    }

    public void destroy() {
        releaseAllInputs();
        removeManagedViews();
        hostLayout.removeOnLayoutChangeListener(hostLayoutListener);
    }

    private void removeManagedViews() {
        for (BaseControlView view : controlViews) {
            if (view instanceof ControlDrawerView) {
                ((ControlDrawerView) view).detachPanel();
            }
            hostLayout.removeView(view);
        }
        controlViews.clear();

        if (editBackdrop != null) {
            hostLayout.removeView(editBackdrop);
            editBackdrop = null;
        }
        if (editToolbar != null) {
            hostLayout.removeView(editToolbar);
            editToolbar = null;
        }
        if (emptyHintBanner != null) {
            hostLayout.removeView(emptyHintBanner);
            emptyHintBanner = null;
        }
        if (floatingMenuPill != null) {
            hostLayout.removeView(floatingMenuPill);
            floatingMenuPill = null;
        }
    }

    public void rebuildViews() {
        removeManagedViews();

        if (editMode) {
            editBackdrop = new EditGridBackdropView(context);
            hostLayout.addView(editBackdrop, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));
        }

        ControlProfile profile = getActiveProfile();
        int containerW = hostLayout.getWidth();
        int containerH = hostLayout.getHeight();

        for (CustomControlItem item : profile.items) {
            BaseControlView view = createControlView(item);
            view.setEditMode(editMode);
            view.setEditorListener(editorListener);
            Rect bounds = item.computeBounds(containerW, containerH, density);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(bounds.width(), bounds.height());
            lp.leftMargin = bounds.left;
            lp.topMargin = bounds.top;
            hostLayout.addView(view, lp);
            controlViews.add(view);
            if (view instanceof ControlDrawerView) {
                ((ControlDrawerView) view).attachToHost(hostLayout);
            }
        }

        if (editMode) {
            if (profile.items.isEmpty()) {
                buildEmptyHintBanner();
            }
            buildEditorToolbar();
        } else if (showFloatingMenu) {
            floatingMenuPill = new FloatingMenuPill(context);
            floatingMenuPill.setOnMenuClickListener(new Runnable() {
                @Override
                public void run() {
                    if (hostCallback != null) {
                        hostCallback.onQuickMenuRequested();
                    }
                }
            });
            hostLayout.addView(floatingMenuPill);
            floatingMenuPill.applySavedPosition(containerW, containerH);
        }

        applyVisibility();
    }

    public void repositionAllViews() {
        int containerW = hostLayout.getWidth();
        int containerH = hostLayout.getHeight();
        if (containerW <= 0 || containerH <= 0) {
            return;
        }
        for (BaseControlView view : controlViews) {
            CustomControlItem item = view.getItem();
            Rect bounds = item.computeBounds(containerW, containerH, density);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(bounds.width(), bounds.height());
            lp.leftMargin = bounds.left;
            lp.topMargin = bounds.top;
            view.setLayoutParams(lp);
            if (view instanceof ControlDrawerView) {
                ((ControlDrawerView) view).repositionPanel();
            }
        }
        if (floatingMenuPill != null) {
            floatingMenuPill.applySavedPosition(containerW, containerH);
        }
    }

    private void applyVisibility() {
        int controlsVis = (hiddenForPip || !overlayVisible) ? View.GONE : View.VISIBLE;
        for (BaseControlView view : controlViews) {
            view.setVisibility(controlsVis);
            if (view instanceof ControlDrawerView) {
                ((ControlDrawerView) view).setPanelVisibility(controlsVis);
            }
        }
        if (editBackdrop != null) {
            editBackdrop.setVisibility(hiddenForPip ? View.GONE : View.VISIBLE);
        }
        if (editToolbar != null) {
            editToolbar.setVisibility(hiddenForPip ? View.GONE : View.VISIBLE);
        }
        if (emptyHintBanner != null) {
            emptyHintBanner.setVisibility(hiddenForPip ? View.GONE : View.VISIBLE);
        }
        if (floatingMenuPill != null) {
            floatingMenuPill.setVisibility((hiddenForPip || !showFloatingMenu) ? View.GONE : View.VISIBLE);
        }
    }

    private BaseControlView createControlView(CustomControlItem item) {
        if (item.type == ControlType.DRAWER) {
            return new ControlDrawerView(context, item, dispatcher);
        } else if (item.type == ControlType.JOYSTICK) {
            return new ControlJoystickView(context, item, dispatcher);
        }
        return new ControlButtonView(context, item, dispatcher);
    }

    private void buildEmptyHintBanner() {
        emptyHintBanner = new TextView(context);
        emptyHintBanner.setText(R.string.custom_controls_empty_hint);
        emptyHintBanner.setTextColor(0xE6FFFFFF);
        emptyHintBanner.setTextSize(14f);
        emptyHintBanner.setGravity(Gravity.CENTER);
        int pad = CustomControlItem.dpToPx(14f, density);
        emptyHintBanner.setPadding(pad, pad, pad, pad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xAA181B20);
        bg.setCornerRadius(CustomControlItem.dpToPx(10f, density));
        emptyHintBanner.setBackground(bg);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        hostLayout.addView(emptyHintBanner, lp);
    }

    private void buildEditorToolbar() {
        editToolbar = new LinearLayout(context);
        editToolbar.setOrientation(LinearLayout.HORIZONTAL);
        editToolbar.setGravity(Gravity.CENTER_VERTICAL);
        int padH = CustomControlItem.dpToPx(8f, density);
        int padV = CustomControlItem.dpToPx(4f, density);
        editToolbar.setPadding(padH, padV, padH, padV);

        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xDD1A1D24);
        bg.setStroke(CustomControlItem.dpToPx(1f, density), 0x88FFFFFF);
        bg.setCornerRadius(CustomControlItem.dpToPx(16f, density));
        editToolbar.setBackground(bg);

        addToolbarButton(context.getString(R.string.custom_controls_add_button), 0xFF2979FF, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addNewControl(CustomControlItem.createDefaultButton("Key", KeyEvent.KEYCODE_SPACE));
            }
        });
        addToolbarButton(context.getString(R.string.custom_controls_add_drawer), 0xFF00BFA5, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addNewControl(CustomControlItem.createDefaultDrawer("Menu"));
            }
        });
        addToolbarButton(context.getString(R.string.custom_controls_add_joystick), 0xFFFF9100, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addNewControl(CustomControlItem.createDefaultJoystick("WASD"));
            }
        });
        addToolbarButton(context.getString(R.string.custom_controls_done), 0xFF00C853, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                profileManager.saveProfile(getActiveProfile());
                setEditMode(false);
                Toast.makeText(context, R.string.custom_controls_saved_toast, Toast.LENGTH_SHORT).show();
            }
        });

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        lp.topMargin = CustomControlItem.dpToPx(10f, density);
        hostLayout.addView(editToolbar, lp);
    }

    private void addToolbarButton(String title, int accentColor, View.OnClickListener listener) {
        Button btn = new Button(context);
        btn.setText(title);
        btn.setAllCaps(false);
        btn.setTextColor(0xFFFFFFFF);
        btn.setTextSize(12f);
        btn.setMinHeight(0);
        btn.setMinimumHeight(0);
        btn.setMinWidth(0);
        btn.setMinimumWidth(0);
        int padH = CustomControlItem.dpToPx(10f, density);
        int padV = CustomControlItem.dpToPx(6f, density);
        btn.setPadding(padH, padV, padH, padV);

        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setColor(accentColor);
        btnBg.setCornerRadius(CustomControlItem.dpToPx(10f, density));
        btn.setBackground(btnBg);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        int margin = CustomControlItem.dpToPx(4f, density);
        lp.setMargins(margin, 0, margin, 0);
        btn.setOnClickListener(listener);
        editToolbar.addView(btn, lp);
    }

    private void addNewControl(final CustomControlItem newItem) {
        ControlProfile profile = getActiveProfile();
        profile.items.add(newItem);
        profileManager.saveProfile(profile);
        rebuildViews();
        openPropertyEditor(newItem);
    }

    private void openPropertyEditor(final CustomControlItem item) {
        ControlPropertyDialog.show(context, item, hostLayout.getWidth(), hostLayout.getHeight(),
                new ControlPropertyDialog.Listener() {
                    @Override
                    public void onSaved(CustomControlItem updated) {
                        profileManager.saveProfile(getActiveProfile());
                        rebuildViews();
                    }

                    @Override
                    public void onDeleted(CustomControlItem deleted) {
                        getActiveProfile().items.remove(deleted);
                        profileManager.saveProfile(getActiveProfile());
                        rebuildViews();
                    }

                    @Override
                    public void onDuplicated(CustomControlItem source) {
                        CustomControlItem copy = source.copy(true);
                        copy.xRatio = Math.min(0.95f, copy.xRatio + 0.04f);
                        copy.yRatio = Math.min(0.95f, copy.yRatio + 0.04f);
                        getActiveProfile().items.add(copy);
                        profileManager.saveProfile(getActiveProfile());
                        rebuildViews();
                    }
                });
    }

    private final BaseControlView.EditorListener editorListener = new BaseControlView.EditorListener() {
        @Override
        public void onControlTapped(CustomControlItem item, BaseControlView view) {
            openPropertyEditor(item);
        }

        @Override
        public void onControlMoved(CustomControlItem item, BaseControlView view) {
            if (view instanceof ControlDrawerView) {
                ((ControlDrawerView) view).repositionPanel();
            }
        }

        @Override
        public void onControlDragFinished(CustomControlItem item, BaseControlView view) {
            profileManager.saveProfile(getActiveProfile());
        }
    };
}
