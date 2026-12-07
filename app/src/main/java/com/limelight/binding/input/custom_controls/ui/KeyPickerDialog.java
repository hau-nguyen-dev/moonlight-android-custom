package com.limelight.binding.input.custom_controls.ui;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import com.limelight.R;
import com.limelight.binding.input.custom_controls.input.KeyCodeCatalog;
import com.limelight.binding.input.custom_controls.model.ControlAction;

import java.util.ArrayList;
import java.util.List;

public final class KeyPickerDialog {
    public interface ActionCallback {
        void onActionPicked(ControlAction action, String suggestedLabel);
    }

    public interface KeyCodeCallback {
        void onKeyCodePicked(int keyCode, String suggestedLabel);
    }

    private KeyPickerDialog() {
    }

    public static void showForAction(Context context, final ActionCallback callback) {
        showInternal(context, false, new ActionCallback() {
            @Override
            public void onActionPicked(ControlAction action, String suggestedLabel) {
                if (callback != null) {
                    callback.onActionPicked(action, suggestedLabel);
                }
            }
        });
    }

    public static void showForKeyCode(Context context, final KeyCodeCallback callback) {
        showInternal(context, true, new ActionCallback() {
            @Override
            public void onActionPicked(ControlAction action, String suggestedLabel) {
                if (callback != null && action != null) {
                    callback.onKeyCodePicked(action.keyCode, suggestedLabel);
                }
            }
        });
    }

    private static void showInternal(Context context, final boolean keyboardOnly, final ActionCallback callback) {
        float density = context.getResources().getDisplayMetrics().density;
        int pad = Math.round(12f * density);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        TextView hwHint = new TextView(context);
        hwHint.setText(R.string.custom_controls_key_picker_hint);
        hwHint.setTextSize(12f);
        hwHint.setTextColor(0xBBFFFFFF);
        root.addView(hwHint);

        final List<KeyCodeCatalog.Category> categories = new ArrayList<>();
        final List<String> categoryLabels = new ArrayList<>();
        categories.add(null);
        categoryLabels.add(context.getString(R.string.custom_controls_category_all));
        for (KeyCodeCatalog.Category cat : KeyCodeCatalog.Category.values()) {
            if (keyboardOnly && (cat == KeyCodeCatalog.Category.MOUSE || cat == KeyCodeCatalog.Category.SYSTEM)) {
                continue;
            }
            categories.add(cat);
            categoryLabels.add(cat.displayName);
        }

        final Spinner categorySpinner = new Spinner(context);
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, categoryLabels);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(catAdapter);
        root.addView(categorySpinner);

        final EditText searchInput = new EditText(context);
        searchInput.setHint(R.string.custom_controls_search_key_hint);
        searchInput.setSingleLine(true);
        root.addView(searchInput);

        final List<KeyCodeCatalog.Entry> displayedEntries = new ArrayList<>();
        final ArrayAdapter<KeyCodeCatalog.Entry> listAdapter = new ArrayAdapter<KeyCodeCatalog.Entry>(
                context, android.R.layout.simple_list_item_2, android.R.id.text1, displayedEntries) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = super.getView(position, convertView, parent);
                KeyCodeCatalog.Entry entry = getItem(position);
                TextView t1 = row.findViewById(android.R.id.text1);
                TextView t2 = row.findViewById(android.R.id.text2);
                if (entry != null) {
                    t1.setText(entry.displayName);
                    t2.setText(entry.shortLabel + " (" + entry.category.displayName + ")");
                    t2.setTextColor(0xAAFFFFFF);
                }
                return row;
            }
        };

        ListView listView = new ListView(context);
        listView.setAdapter(listAdapter);
        LinearLayout.LayoutParams listLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                Math.round(280f * density));
        listView.setLayoutParams(listLp);
        root.addView(listView);

        final Runnable refreshList = new Runnable() {
            @Override
            public void run() {
                displayedEntries.clear();
                int idx = categorySpinner.getSelectedItemPosition();
                KeyCodeCatalog.Category selectedCat = (idx >= 0 && idx < categories.size()) ? categories.get(idx) : null;
                String q = searchInput.getText() != null ? searchInput.getText().toString() : "";
                List<KeyCodeCatalog.Entry> source = keyboardOnly
                        ? KeyCodeCatalog.getKeyboardOnlyEntries(q)
                        : KeyCodeCatalog.getEntries(selectedCat, q);
                for (KeyCodeCatalog.Entry entry : source) {
                    if (selectedCat == null || entry.category == selectedCat) {
                        displayedEntries.add(entry);
                    }
                }
                listAdapter.notifyDataSetChanged();
            }
        };

        categorySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                refreshList.run();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshList.run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        refreshList.run();

        final AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(R.string.custom_controls_pick_action_title)
                .setView(root)
                .setNegativeButton(android.R.string.cancel, null)
                .create();

        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < displayedEntries.size()) {
                    KeyCodeCatalog.Entry picked = displayedEntries.get(position);
                    dialog.dismiss();
                    if (callback != null) {
                        callback.onActionPicked(picked.action.copy(), picked.shortLabel);
                    }
                }
            }
        });

        // Allow hardware key press when EditText isn't focused, or for non-character function keys
        dialog.setOnKeyListener(new DialogInterface.OnKeyListener() {
            @Override
            public boolean onKey(DialogInterface d, int keyCode, KeyEvent event) {
                if (event.getAction() != KeyEvent.ACTION_DOWN) {
                    return false;
                }
                if (keyCode == KeyEvent.KEYCODE_BACK
                        || keyCode == KeyEvent.KEYCODE_VOLUME_UP
                        || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
                        || keyCode == KeyEvent.KEYCODE_VOLUME_MUTE) {
                    return false;
                }
                if (searchInput.hasFocus() && (event.isPrintingKey() || keyCode == KeyEvent.KEYCODE_DEL)) {
                    return false;
                }
                String label = KeyCodeCatalog.describeKeyCode(keyCode);
                dialog.dismiss();
                if (callback != null) {
                    callback.onActionPicked(ControlAction.key(keyCode), label);
                }
                return true;
            }
        });

        dialog.show();
    }
}
