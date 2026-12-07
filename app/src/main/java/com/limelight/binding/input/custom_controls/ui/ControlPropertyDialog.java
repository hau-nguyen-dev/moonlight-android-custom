package com.limelight.binding.input.custom_controls.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.limelight.R;
import com.limelight.binding.input.custom_controls.input.KeyCodeCatalog;
import com.limelight.binding.input.custom_controls.model.ControlAction;
import com.limelight.binding.input.custom_controls.model.ControlAnchor;
import com.limelight.binding.input.custom_controls.model.ControlType;
import com.limelight.binding.input.custom_controls.model.CustomControlItem;
import com.limelight.binding.input.custom_controls.model.DrawerDirection;
import com.limelight.binding.input.custom_controls.model.JoystickPreset;

import java.util.ArrayList;
import java.util.List;

public final class ControlPropertyDialog {
    public interface Listener {
        void onSaved(CustomControlItem updated);

        void onDeleted(CustomControlItem deleted);

        void onDuplicated(CustomControlItem source);
    }

    private static final int[] COLOR_PRESETS = new int[]{
            0xB31E222A,
            0xCC000000,
            0xCC2979FF,
            0xCC00C853,
            0xCCFF6D00,
            0xCCD50000,
            0xCCAA00FF,
            0xFFFFFFFF,
            0x99FFFFFF,
            0x00000000
    };

    private ControlPropertyDialog() {
    }

    public static void show(Context context, CustomControlItem item, int containerW, int containerH, Listener listener) {
        showInternal(context, item, false, containerW, containerH, listener);
    }

    public static void showChildEditor(Context context, CustomControlItem childItem, Listener listener) {
        showInternal(context, childItem, true, 0, 0, listener);
    }

    private static void showInternal(final Context context,
                                     final CustomControlItem item,
                                     final boolean isDrawerChild,
                                     final int containerW,
                                     final int containerH,
                                     final Listener listener) {
        final float density = context.getResources().getDisplayMetrics().density;
        int pad = Math.round(14f * density);

        ScrollView scrollView = new ScrollView(context);
        LinearLayout form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(pad, pad, pad, pad);
        scrollView.addView(form);

        // Work on temporary copies of mutable lists/fields and commit on Save
        final List<ControlAction> workingActions = new ArrayList<>();
        for (ControlAction action : item.actions) {
            workingActions.add(action.copy());
        }
        final int[] workingColors = new int[]{
                item.bgColor,
                item.pressedBgColor,
                item.strokeColor,
                item.textColor
        };
        final int[] workingJoystickKeys = new int[]{
                item.upKeyCode,
                item.downKeyCode,
                item.leftKeyCode,
                item.rightKeyCode
        };

        // Label
        addSectionLabel(context, form, context.getString(R.string.custom_controls_prop_label));
        final EditText labelInput = new EditText(context);
        labelInput.setText(item.label);
        labelInput.setSingleLine(true);
        form.addView(labelInput);

        // Anchor (only for top-level positioned elements)
        final Spinner anchorSpinner;
        if (!isDrawerChild) {
            addSectionLabel(context, form, context.getString(R.string.custom_controls_prop_anchor));
            anchorSpinner = new Spinner(context);
            ControlAnchor[] anchors = ControlAnchor.values();
            String[] anchorNames = new String[anchors.length];
            int selectedAnchorIdx = 0;
            for (int i = 0; i < anchors.length; i++) {
                anchorNames[i] = anchors[i].name();
                if (anchors[i] == item.anchor) {
                    selectedAnchorIdx = i;
                }
            }
            ArrayAdapter<String> anchorAdapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, anchorNames);
            anchorAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            anchorSpinner.setAdapter(anchorAdapter);
            anchorSpinner.setSelection(selectedAnchorIdx);
            form.addView(anchorSpinner);
        } else {
            anchorSpinner = null;
        }

        // Dimensions, Opacity, Corner Radius, Stroke
        final int[] widthValue = new int[]{Math.round(item.widthDp)};
        final int[] heightValue = new int[]{Math.round(item.heightDp)};
        final int[] opacityValue = new int[]{Math.round(item.opacity * 100f)};
        final int[] radiusValue = new int[]{Math.round(item.cornerRadiusDp)};
        final int[] strokeValue = new int[]{Math.round(item.strokeWidthDp * 2f)}; // 0.5dp steps

        addSeekRow(context, form, context.getString(R.string.custom_controls_prop_width), 24, 300, widthValue[0], "dp",
                new SeekCallback() {
                    @Override
                    public void onChanged(int value) {
                        widthValue[0] = value;
                    }
                });
        addSeekRow(context, form, context.getString(R.string.custom_controls_prop_height), 24, 300, heightValue[0], "dp",
                new SeekCallback() {
                    @Override
                    public void onChanged(int value) {
                        heightValue[0] = value;
                    }
                });
        addSeekRow(context, form, context.getString(R.string.custom_controls_prop_opacity), 10, 100, opacityValue[0], "%",
                new SeekCallback() {
                    @Override
                    public void onChanged(int value) {
                        opacityValue[0] = value;
                    }
                });
        addSeekRow(context, form, context.getString(R.string.custom_controls_prop_corner_radius), 0, 120, radiusValue[0], "dp",
                new SeekCallback() {
                    @Override
                    public void onChanged(int value) {
                        radiusValue[0] = value;
                    }
                });
        addSeekRow(context, form, context.getString(R.string.custom_controls_prop_stroke), 0, 12, strokeValue[0], " (x0.5dp)",
                new SeekCallback() {
                    @Override
                    public void onChanged(int value) {
                        strokeValue[0] = value;
                    }
                });

        // Color pickers
        addColorRow(context, form, context.getString(R.string.custom_controls_prop_bg_color), workingColors, 0, density);
        addColorRow(context, form, context.getString(R.string.custom_controls_prop_pressed_color), workingColors, 1, density);
        addColorRow(context, form, context.getString(R.string.custom_controls_prop_stroke_color), workingColors, 2, density);
        addColorRow(context, form, context.getString(R.string.custom_controls_prop_text_color), workingColors, 3, density);

        // Type-specific fields
        final CheckBox toggleCheckBox;
        final Spinner drawerDirSpinner;
        final CheckBox autoCollapseCheckBox;
        final Spinner joystickPresetSpinner;
        final CheckBox diagonalCheckBox;
        final int[] deadzonePct = new int[]{Math.round(item.deadzoneRatio * 100f)};

        if (item.type == ControlType.BUTTON) {
            toggleCheckBox = new CheckBox(context);
            toggleCheckBox.setText(R.string.custom_controls_prop_toggleable);
            toggleCheckBox.setChecked(item.toggleable);
            form.addView(toggleCheckBox);

            addSectionLabel(context, form, context.getString(R.string.custom_controls_prop_actions));
            final LinearLayout actionsContainer = new LinearLayout(context);
            actionsContainer.setOrientation(LinearLayout.VERTICAL);
            form.addView(actionsContainer);

            final Button addActionBtn = new Button(context);
            addActionBtn.setText(R.string.custom_controls_add_action);
            addActionBtn.setAllCaps(false);
            form.addView(addActionBtn);

            final Runnable[] refreshActionsRef = new Runnable[1];
            refreshActionsRef[0] = new Runnable() {
                @Override
                public void run() {
                    actionsContainer.removeAllViews();
                    if (workingActions.isEmpty()) {
                        TextView empty = new TextView(context);
                        empty.setText(R.string.custom_controls_no_actions);
                        empty.setTextColor(0xAAFFFFFF);
                        actionsContainer.addView(empty);
                    } else {
                        for (int i = 0; i < workingActions.size(); i++) {
                            final int idx = i;
                            LinearLayout row = new LinearLayout(context);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);

                            TextView tv = new TextView(context);
                            tv.setText((idx + 1) + ". " + KeyCodeCatalog.describeAction(workingActions.get(idx)));
                            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                            row.addView(tv, lp);

                            Button removeBtn = new Button(context);
                            removeBtn.setText("✕");
                            removeBtn.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    workingActions.remove(idx);
                                    refreshActionsRef[0].run();
                                }
                            });
                            row.addView(removeBtn);
                            actionsContainer.addView(row);
                        }
                    }
                    addActionBtn.setEnabled(workingActions.size() < CustomControlItem.MAX_ACTIONS);
                }
            };

            addActionBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (workingActions.size() >= CustomControlItem.MAX_ACTIONS) {
                        return;
                    }
                    KeyPickerDialog.showForAction(context, new KeyPickerDialog.ActionCallback() {
                        @Override
                        public void onActionPicked(ControlAction action, String suggestedLabel) {
                            workingActions.add(action);
                            String currentLabel = labelInput.getText().toString().trim();
                            if (currentLabel.isEmpty() || currentLabel.equals("Key") || currentLabel.equals("1")) {
                                labelInput.setText(suggestedLabel);
                            } else if (workingActions.size() > 1 && workingActions.size() <= 2 && currentLabel.length() <= 6) {
                                labelInput.setText(KeyCodeCatalog.describeActions(workingActions));
                            }
                            refreshActionsRef[0].run();
                        }
                    });
                }
            });

            refreshActionsRef[0].run();
            drawerDirSpinner = null;
            autoCollapseCheckBox = null;
            joystickPresetSpinner = null;
            diagonalCheckBox = null;
        } else if (item.type == ControlType.DRAWER) {
            toggleCheckBox = null;
            joystickPresetSpinner = null;
            diagonalCheckBox = null;

            addSectionLabel(context, form, context.getString(R.string.custom_controls_prop_drawer_dir));
            drawerDirSpinner = new Spinner(context);
            DrawerDirection[] dirs = DrawerDirection.values();
            String[] dirNames = new String[dirs.length];
            int dirIdx = 0;
            for (int i = 0; i < dirs.length; i++) {
                dirNames[i] = dirs[i].name();
                if (dirs[i] == item.drawerDirection) {
                    dirIdx = i;
                }
            }
            ArrayAdapter<String> dirAdapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, dirNames);
            dirAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            drawerDirSpinner.setAdapter(dirAdapter);
            drawerDirSpinner.setSelection(dirIdx);
            form.addView(drawerDirSpinner);

            autoCollapseCheckBox = new CheckBox(context);
            autoCollapseCheckBox.setText(R.string.custom_controls_prop_auto_collapse);
            autoCollapseCheckBox.setChecked(item.autoCollapseOnPress);
            form.addView(autoCollapseCheckBox);

            final Button manageChildrenBtn = new Button(context);
            manageChildrenBtn.setAllCaps(false);
            manageChildrenBtn.setText(context.getString(R.string.custom_controls_manage_children_fmt, item.children.size()));
            manageChildrenBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    DrawerChildrenDialog.show(context, item, new Runnable() {
                        @Override
                        public void run() {
                            manageChildrenBtn.setText(context.getString(
                                    R.string.custom_controls_manage_children_fmt, item.children.size()));
                        }
                    });
                }
            });
            form.addView(manageChildrenBtn);
        } else {
            // JOYSTICK
            toggleCheckBox = null;
            drawerDirSpinner = null;
            autoCollapseCheckBox = null;

            addSectionLabel(context, form, context.getString(R.string.custom_controls_prop_joystick_preset));
            joystickPresetSpinner = new Spinner(context);
            final JoystickPreset[] presets = JoystickPreset.values();
            String[] presetNames = new String[presets.length];
            int presetIdx = 0;
            for (int i = 0; i < presets.length; i++) {
                presetNames[i] = presets[i].name();
                if (presets[i] == item.joystickPreset) {
                    presetIdx = i;
                }
            }
            ArrayAdapter<String> presetAdapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, presetNames);
            presetAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            joystickPresetSpinner.setAdapter(presetAdapter);
            joystickPresetSpinner.setSelection(presetIdx);
            form.addView(joystickPresetSpinner);

            final Button[] dirButtons = new Button[4];
            final String[] dirTitles = new String[]{"Up", "Down", "Left", "Right"};
            LinearLayout dirGrid = new LinearLayout(context);
            dirGrid.setOrientation(LinearLayout.VERTICAL);
            form.addView(dirGrid);

            final Runnable updateDirButtonLabels = new Runnable() {
                @Override
                public void run() {
                    for (int i = 0; i < 4; i++) {
                        dirButtons[i].setText(dirTitles[i] + ": " + KeyCodeCatalog.describeKeyCode(workingJoystickKeys[i]));
                    }
                }
            };

            for (int i = 0; i < 4; i++) {
                final int slot = i;
                Button b = new Button(context);
                b.setAllCaps(false);
                b.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        KeyPickerDialog.showForKeyCode(context, new KeyPickerDialog.KeyCodeCallback() {
                            @Override
                            public void onKeyCodePicked(int keyCode, String suggestedLabel) {
                                workingJoystickKeys[slot] = keyCode;
                                joystickPresetSpinner.setSelection(JoystickPreset.CUSTOM.ordinal());
                                updateDirButtonLabels.run();
                            }
                        });
                    }
                });
                dirButtons[i] = b;
                dirGrid.addView(b);
            }
            updateDirButtonLabels.run();

            joystickPresetSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    JoystickPreset picked = presets[position];
                    if (picked == JoystickPreset.WASD) {
                        CustomControlItem tmp = new CustomControlItem();
                        JoystickPreset.WASD.applyKeys(tmp);
                        workingJoystickKeys[0] = tmp.upKeyCode;
                        workingJoystickKeys[1] = tmp.downKeyCode;
                        workingJoystickKeys[2] = tmp.leftKeyCode;
                        workingJoystickKeys[3] = tmp.rightKeyCode;
                        updateDirButtonLabels.run();
                    } else if (picked == JoystickPreset.ARROWS) {
                        CustomControlItem tmp = new CustomControlItem();
                        JoystickPreset.ARROWS.applyKeys(tmp);
                        workingJoystickKeys[0] = tmp.upKeyCode;
                        workingJoystickKeys[1] = tmp.downKeyCode;
                        workingJoystickKeys[2] = tmp.leftKeyCode;
                        workingJoystickKeys[3] = tmp.rightKeyCode;
                        updateDirButtonLabels.run();
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });

            diagonalCheckBox = new CheckBox(context);
            diagonalCheckBox.setText(R.string.custom_controls_prop_diagonal);
            diagonalCheckBox.setChecked(item.enableDiagonal);
            form.addView(diagonalCheckBox);

            addSeekRow(context, form, context.getString(R.string.custom_controls_prop_deadzone), 5, 65, deadzonePct[0], "%",
                    new SeekCallback() {
                        @Override
                        public void onChanged(int value) {
                            deadzonePct[0] = value;
                        }
                    });
        }

        // Duplicate & Delete row inside the form
        LinearLayout quickOps = new LinearLayout(context);
        quickOps.setOrientation(LinearLayout.HORIZONTAL);
        quickOps.setPadding(0, Math.round(10f * density), 0, 0);

        Button duplicateBtn = new Button(context);
        duplicateBtn.setText(R.string.custom_controls_duplicate);
        duplicateBtn.setAllCaps(false);
        LinearLayout.LayoutParams opLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        quickOps.addView(duplicateBtn, opLp);

        Button deleteBtn = new Button(context);
        deleteBtn.setText(R.string.custom_controls_delete);
        deleteBtn.setAllCaps(false);
        deleteBtn.setTextColor(0xFFFF5252);
        quickOps.addView(deleteBtn, opLp);
        form.addView(quickOps);

        final AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(R.string.custom_controls_edit_item_title)
                .setView(scrollView)
                .setPositiveButton(R.string.custom_controls_save, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Rect previousBounds = null;
                        if (!isDrawerChild && containerW > 0 && containerH > 0) {
                            previousBounds = item.computeBounds(containerW, containerH, density);
                        }

                        item.label = labelInput.getText().toString().trim();
                        item.widthDp = widthValue[0];
                        item.heightDp = heightValue[0];
                        item.opacity = opacityValue[0] / 100f;
                        item.cornerRadiusDp = radiusValue[0];
                        item.strokeWidthDp = strokeValue[0] / 2f;
                        item.bgColor = workingColors[0];
                        item.pressedBgColor = workingColors[1];
                        item.strokeColor = workingColors[2];
                        item.textColor = workingColors[3];

                        if (anchorSpinner != null) {
                            ControlAnchor newAnchor = ControlAnchor.values()[anchorSpinner.getSelectedItemPosition()];
                            if (newAnchor != item.anchor && previousBounds != null) {
                                item.anchor = newAnchor;
                                int newWPx = CustomControlItem.dpToPx(item.widthDp, density);
                                int newHPx = CustomControlItem.dpToPx(item.heightDp, density);
                                item.updateRatioFromPosition(previousBounds.left, previousBounds.top,
                                        newWPx, newHPx, containerW, containerH);
                            } else {
                                item.anchor = newAnchor;
                            }
                        }

                        if (item.type == ControlType.BUTTON) {
                            item.toggleable = toggleCheckBox != null && toggleCheckBox.isChecked();
                            item.actions.clear();
                            item.actions.addAll(workingActions);
                        } else if (item.type == ControlType.DRAWER) {
                            if (drawerDirSpinner != null) {
                                item.drawerDirection = DrawerDirection.values()[drawerDirSpinner.getSelectedItemPosition()];
                            }
                            item.autoCollapseOnPress = autoCollapseCheckBox != null && autoCollapseCheckBox.isChecked();
                        } else if (item.type == ControlType.JOYSTICK) {
                            if (joystickPresetSpinner != null) {
                                item.joystickPreset = JoystickPreset.values()[joystickPresetSpinner.getSelectedItemPosition()];
                            }
                            item.upKeyCode = workingJoystickKeys[0];
                            item.downKeyCode = workingJoystickKeys[1];
                            item.leftKeyCode = workingJoystickKeys[2];
                            item.rightKeyCode = workingJoystickKeys[3];
                            item.enableDiagonal = diagonalCheckBox == null || diagonalCheckBox.isChecked();
                            item.deadzoneRatio = deadzonePct[0] / 100f;
                        }

                        if (listener != null) {
                            listener.onSaved(item);
                        }
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        duplicateBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                if (listener != null) {
                    listener.onDuplicated(item);
                }
            }
        });

        deleteBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                if (listener != null) {
                    listener.onDeleted(item);
                }
            }
        });

        dialog.show();
    }

    private interface SeekCallback {
        void onChanged(int value);
    }

    private static void addSectionLabel(Context context, LinearLayout parent, String text) {
        TextView tv = new TextView(context);
        tv.setText(text);
        tv.setTextSize(13f);
        tv.setTextColor(0xFFFFFFFF);
        float density = context.getResources().getDisplayMetrics().density;
        tv.setPadding(0, Math.round(8f * density), 0, Math.round(2f * density));
        parent.addView(tv);
    }

    private static void addSeekRow(Context context, LinearLayout parent, final String title,
                                   final int min, int max, int initial, final String unit,
                                   final SeekCallback callback) {
        int clampedInit = Math.max(min, Math.min(max, initial));
        final TextView label = new TextView(context);
        label.setText(title + ": " + clampedInit + unit);
        label.setTextSize(12.5f);
        parent.addView(label);

        SeekBar seekBar = new SeekBar(context);
        seekBar.setMax(max - min);
        seekBar.setProgress(clampedInit - min);
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                int val = min + progress;
                label.setText(title + ": " + val + unit);
                callback.onChanged(val);
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
            }
        });
        parent.addView(seekBar);
    }

    private static void addColorRow(final Context context, LinearLayout parent, final String title,
                                    final int[] colorHolder, final int index, final float density) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Math.round(4f * density), 0, Math.round(4f * density));

        TextView label = new TextView(context);
        label.setText(title);
        label.setTextSize(12.5f);
        LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(label, labelLp);

        final View preview = new View(context);
        int swatchSize = Math.round(28f * density);
        final GradientDrawable previewBg = new GradientDrawable();
        previewBg.setColor(colorHolder[index]);
        previewBg.setStroke(Math.round(1.5f * density), 0xFFFFFFFF);
        previewBg.setCornerRadius(Math.round(6f * density));
        preview.setBackground(previewBg);
        LinearLayout.LayoutParams swatchLp = new LinearLayout.LayoutParams(swatchSize, swatchSize);
        swatchLp.rightMargin = Math.round(8f * density);
        row.addView(preview, swatchLp);

        Button pickBtn = new Button(context);
        pickBtn.setText(R.string.custom_controls_pick_color);
        pickBtn.setAllCaps(false);
        pickBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showColorPickerDialog(context, title, colorHolder[index], density, new ColorPickedCallback() {
                    @Override
                    public void onPicked(int color) {
                        colorHolder[index] = color;
                        previewBg.setColor(color);
                    }
                });
            }
        });
        row.addView(pickBtn);
        parent.addView(row);
    }

    private interface ColorPickedCallback {
        void onPicked(int color);
    }

    private static void showColorPickerDialog(final Context context, String title, int currentColor,
                                              float density, final ColorPickedCallback callback) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(12f * density);
        root.setPadding(pad, pad, pad, pad);

        final EditText hexInput = new EditText(context);
        hexInput.setText(String.format("#%08X", currentColor));
        hexInput.setSingleLine(true);
        hexInput.setHint("#AARRGGBB");
        root.addView(hexInput);

        LinearLayout swatchesRow1 = new LinearLayout(context);
        swatchesRow1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout swatchesRow2 = new LinearLayout(context);
        swatchesRow2.setOrientation(LinearLayout.HORIZONTAL);

        int size = Math.round(34f * density);
        int margin = Math.round(4f * density);
        for (int i = 0; i < COLOR_PRESETS.length; i++) {
            final int preset = COLOR_PRESETS[i];
            View chip = new View(context);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(preset);
            bg.setStroke(Math.round(1f * density), 0xFFFFFFFF);
            bg.setCornerRadius(Math.round(6f * density));
            chip.setBackground(bg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            lp.setMargins(margin, margin, margin, margin);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    hexInput.setText(String.format("#%08X", preset));
                }
            });
            if (i < 5) {
                swatchesRow1.addView(chip, lp);
            } else {
                swatchesRow2.addView(chip, lp);
            }
        }
        root.addView(swatchesRow1);
        root.addView(swatchesRow2);

        new AlertDialog.Builder(context)
                .setTitle(title)
                .setView(root)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        try {
                            String raw = hexInput.getText().toString().trim();
                            if (!raw.startsWith("#")) {
                                raw = "#" + raw;
                            }
                            int parsed = Color.parseColor(raw);
                            callback.onPicked(parsed);
                        } catch (IllegalArgumentException e) {
                            Toast.makeText(context, R.string.custom_controls_invalid_color, Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
