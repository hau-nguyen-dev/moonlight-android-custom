package com.limelight.binding.input.custom_controls.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.binding.input.custom_controls.input.KeyCodeCatalog;
import com.limelight.binding.input.custom_controls.model.ControlType;
import com.limelight.binding.input.custom_controls.model.CustomControlItem;

import java.util.Collections;

public final class DrawerChildrenDialog {
    private DrawerChildrenDialog() {
    }

    public static void show(final Context context, final CustomControlItem drawerItem, final Runnable onChanged) {
        float density = context.getResources().getDisplayMetrics().density;
        final int pad = Math.round(12f * density);

        LinearLayout wrapper = new LinearLayout(context);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setPadding(pad, pad, pad, pad);

        final LinearLayout listContainer = new LinearLayout(context);
        listContainer.setOrientation(LinearLayout.VERTICAL);

        ScrollView scrollView = new ScrollView(context);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                Math.round(280f * density));
        scrollView.addView(listContainer);
        wrapper.addView(scrollView, scrollLp);

        Button addBtn = new Button(context);
        addBtn.setText(R.string.custom_controls_drawer_add_child);
        addBtn.setAllCaps(false);
        wrapper.addView(addBtn);

        final Runnable[] rebuildRowsRef = new Runnable[1];
        rebuildRowsRef[0] = new Runnable() {
            @Override
            public void run() {
                listContainer.removeAllViews();
                if (drawerItem.children.isEmpty()) {
                    TextView empty = new TextView(context);
                    empty.setText(R.string.custom_controls_drawer_empty);
                    empty.setTextColor(0xAAFFFFFF);
                    empty.setPadding(0, pad, 0, pad);
                    listContainer.addView(empty);
                    return;
                }
                for (int i = 0; i < drawerItem.children.size(); i++) {
                    final int index = i;
                    final CustomControlItem child = drawerItem.children.get(i);

                    LinearLayout row = new LinearLayout(context);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setPadding(0, Math.round(4f * density), 0, Math.round(4f * density));

                    TextView label = new TextView(context);
                    String actionDesc = KeyCodeCatalog.describeActions(child.actions);
                    String toggleTag = child.toggleable ? " [Toggle]" : "";
                    label.setText((index + 1) + ". " + child.label + " (" + actionDesc + ")" + toggleTag);
                    label.setTextSize(13f);
                    LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(
                            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                    row.addView(label, labelLp);

                    Button upBtn = new Button(context);
                    upBtn.setText("↑");
                    upBtn.setEnabled(index > 0);
                    upBtn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (index > 0) {
                                Collections.swap(drawerItem.children, index, index - 1);
                                rebuildRowsRef[0].run();
                                if (onChanged != null) onChanged.run();
                            }
                        }
                    });
                    row.addView(upBtn);

                    Button downBtn = new Button(context);
                    downBtn.setText("↓");
                    downBtn.setEnabled(index < drawerItem.children.size() - 1);
                    downBtn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            if (index < drawerItem.children.size() - 1) {
                                Collections.swap(drawerItem.children, index, index + 1);
                                rebuildRowsRef[0].run();
                                if (onChanged != null) onChanged.run();
                            }
                        }
                    });
                    row.addView(downBtn);

                    Button editBtn = new Button(context);
                    editBtn.setText(R.string.custom_controls_edit_short);
                    editBtn.setAllCaps(false);
                    editBtn.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            ControlPropertyDialog.showChildEditor(context, child, new ControlPropertyDialog.Listener() {
                                @Override
                                public void onSaved(CustomControlItem updated) {
                                    rebuildRowsRef[0].run();
                                    if (onChanged != null) onChanged.run();
                                }

                                @Override
                                public void onDeleted(CustomControlItem deleted) {
                                    drawerItem.children.remove(deleted);
                                    rebuildRowsRef[0].run();
                                    if (onChanged != null) onChanged.run();
                                }

                                @Override
                                public void onDuplicated(CustomControlItem source) {
                                    CustomControlItem copy = source.copy(true);
                                    copy.type = ControlType.BUTTON;
                                    drawerItem.children.add(copy);
                                    rebuildRowsRef[0].run();
                                    if (onChanged != null) onChanged.run();
                                }
                            });
                        }
                    });
                    row.addView(editBtn);

                    listContainer.addView(row);
                }
            }
        };

        addBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final CustomControlItem newChild = CustomControlItem.createDefaultButton("1", KeyEvent.KEYCODE_1);
                newChild.widthDp = 50f;
                newChild.heightDp = 50f;
                drawerItem.children.add(newChild);
                rebuildRowsRef[0].run();
                if (onChanged != null) onChanged.run();

                ControlPropertyDialog.showChildEditor(context, newChild, new ControlPropertyDialog.Listener() {
                    @Override
                    public void onSaved(CustomControlItem updated) {
                        rebuildRowsRef[0].run();
                        if (onChanged != null) onChanged.run();
                    }

                    @Override
                    public void onDeleted(CustomControlItem deleted) {
                        drawerItem.children.remove(deleted);
                        rebuildRowsRef[0].run();
                        if (onChanged != null) onChanged.run();
                    }

                    @Override
                    public void onDuplicated(CustomControlItem source) {
                        CustomControlItem copy = source.copy(true);
                        copy.type = ControlType.BUTTON;
                        drawerItem.children.add(copy);
                        rebuildRowsRef[0].run();
                        if (onChanged != null) onChanged.run();
                    }
                });
            }
        });

        rebuildRowsRef[0].run();

        new AlertDialog.Builder(context)
                .setTitle(R.string.custom_controls_drawer_children_title)
                .setView(wrapper)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (onChanged != null) {
                            onChanged.run();
                        }
                    }
                })
                .show();
    }
}
