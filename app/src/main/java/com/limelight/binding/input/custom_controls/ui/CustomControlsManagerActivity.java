package com.limelight.binding.input.custom_controls.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.limelight.R;
import com.limelight.binding.input.custom_controls.input.CustomControlInputSink;
import com.limelight.binding.input.custom_controls.model.ControlAction;
import com.limelight.binding.input.custom_controls.model.ControlProfile;
import com.limelight.binding.input.custom_controls.model.ControlProfileManager;
import com.limelight.binding.input.custom_controls.view.CustomControlOverlay;
import com.limelight.utils.UiHelper;

import java.util.ArrayList;
import java.util.List;

public class CustomControlsManagerActivity extends Activity {
    private static final int REQ_IMPORT_JSON = 4101;
    private static final int REQ_EXPORT_JSON = 4102;

    private ControlProfileManager profileManager;
    private final List<ControlProfile> profiles = new ArrayList<>();
    private ArrayAdapter<ControlProfile> listAdapter;
    private String pendingExportProfileId;

    private CustomControlOverlay previewOverlay;
    private boolean inOfflineEditor = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        UiHelper.setLocale(this);
        profileManager = new ControlProfileManager(this);
        showManagerScreen();
    }

    @Override
    protected void onDestroy() {
        if (previewOverlay != null) {
            previewOverlay.destroy();
            previewOverlay = null;
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (inOfflineEditor && previewOverlay != null) {
            profileManager.saveProfile(previewOverlay.getActiveProfile());
            exitOfflineEditor();
            return;
        }
        super.onBackPressed();
    }

    private void showManagerScreen() {
        inOfflineEditor = false;
        float density = getResources().getDisplayMetrics().density;
        int pad = Math.round(14f * density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        UiHelper.applyStatusBarPadding(root);

        TextView header = new TextView(this);
        header.setText(R.string.custom_controls_manager_title);
        header.setTextSize(20f);
        header.setTextColor(0xFFFFFFFF);
        root.addView(header);

        TextView subHeader = new TextView(this);
        subHeader.setText(R.string.custom_controls_manager_subtitle);
        subHeader.setTextSize(13f);
        subHeader.setTextColor(0xAAFFFFFF);
        subHeader.setPadding(0, Math.round(4f * density), 0, Math.round(10f * density));
        root.addView(subHeader);

        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setPadding(0, 0, 0, Math.round(8f * density));

        Button newBtn = new Button(this);
        newBtn.setText(R.string.custom_controls_new_profile);
        newBtn.setAllCaps(false);
        newBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                promptCreateProfile();
            }
        });
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        actionRow.addView(newBtn, btnLp);

        Button importBtn = new Button(this);
        importBtn.setText(R.string.custom_controls_import_json);
        importBtn.setAllCaps(false);
        importBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchImportPicker();
            }
        });
        actionRow.addView(importBtn, btnLp);
        root.addView(actionRow);

        ListView listView = new ListView(this);
        listAdapter = new ArrayAdapter<ControlProfile>(this, android.R.layout.simple_list_item_2, android.R.id.text1, profiles) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View row = super.getView(position, convertView, parent);
                ControlProfile profile = getItem(position);
                String activeId = profileManager.getActiveProfileId();
                TextView t1 = row.findViewById(android.R.id.text1);
                TextView t2 = row.findViewById(android.R.id.text2);
                if (profile != null) {
                    boolean isActive = profile.id.equals(activeId);
                    t1.setText((isActive ? "★ " : "") + profile.name + (isActive ? " (Active)" : ""));
                    t1.setTextColor(isActive ? 0xFF82B1FF : 0xFFFFFFFF);
                    t2.setText(getString(R.string.custom_controls_profile_item_count, profile.items.size()));
                    t2.setTextColor(0xAAFFFFFF);
                }
                return row;
            }
        };
        listView.setAdapter(listAdapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < profiles.size()) {
                    showProfileActionsDialog(profiles.get(position));
                }
            }
        });

        LinearLayout.LayoutParams listLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(listView, listLp);

        setContentView(root);
        UiHelper.notifyNewRootView(this);
        refreshProfiles();
    }

    private void refreshProfiles() {
        profiles.clear();
        profiles.addAll(profileManager.listProfiles());
        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
    }

    private void showProfileActionsDialog(final ControlProfile profile) {
        String[] options = new String[]{
                getString(R.string.custom_controls_action_set_active),
                getString(R.string.custom_controls_action_edit_offline),
                getString(R.string.custom_controls_action_rename),
                getString(R.string.custom_controls_action_duplicate),
                getString(R.string.custom_controls_action_export_json),
                getString(R.string.custom_controls_action_delete)
        };

        new AlertDialog.Builder(this)
                .setTitle(profile.name)
                .setItems(options, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        switch (which) {
                            case 0:
                                profileManager.setActiveProfileId(profile.id);
                                refreshProfiles();
                                break;
                            case 1:
                                enterOfflineEditor(profile);
                                break;
                            case 2:
                                promptRenameProfile(profile);
                                break;
                            case 3:
                                profileManager.duplicateProfile(profile.id, profile.name + " Copy");
                                refreshProfiles();
                                break;
                            case 4:
                                launchExportPicker(profile);
                                break;
                            case 5:
                                confirmDeleteProfile(profile);
                                break;
                        }
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void promptCreateProfile() {
        final EditText input = new EditText(this);
        input.setHint(R.string.custom_controls_profile_name_hint);
        input.setSingleLine(true);

        new AlertDialog.Builder(this)
                .setTitle(R.string.custom_controls_new_profile)
                .setView(input)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String name = input.getText().toString().trim();
                        ControlProfile created = profileManager.createEmptyProfile(name);
                        profileManager.setActiveProfileId(created.id);
                        refreshProfiles();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void promptRenameProfile(final ControlProfile profile) {
        final EditText input = new EditText(this);
        input.setText(profile.name);
        input.setSingleLine(true);

        new AlertDialog.Builder(this)
                .setTitle(R.string.custom_controls_action_rename)
                .setView(input)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String name = input.getText().toString().trim();
                        if (!name.isEmpty()) {
                            profileManager.renameProfile(profile.id, name);
                            refreshProfiles();
                        }
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void confirmDeleteProfile(final ControlProfile profile) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.custom_controls_action_delete)
                .setMessage(getString(R.string.custom_controls_delete_confirm, profile.name))
                .setPositiveButton(R.string.custom_controls_delete, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        profileManager.deleteProfile(profile.id);
                        refreshProfiles();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void enterOfflineEditor(ControlProfile targetProfile) {
        inOfflineEditor = true;

        FrameLayout previewRoot = new FrameLayout(this);
        previewRoot.setBackgroundColor(0xFF101216);

        TextView label = new TextView(this);
        label.setText(getString(R.string.custom_controls_offline_preview_fmt, targetProfile.name));
        label.setTextColor(0x55FFFFFF);
        label.setTextSize(14f);
        label.setGravity(Gravity.CENTER);
        previewRoot.addView(label, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));

        setContentView(previewRoot);
        UiHelper.notifyNewRootView(this);

        previewOverlay = new CustomControlOverlay(this, previewRoot, NO_OP_SINK, targetProfile.id);
        previewOverlay.setShowFloatingMenu(false);
        previewOverlay.setHostCallback(new CustomControlOverlay.OverlayHostCallback() {
            @Override
            public void onQuickMenuRequested() {
            }

            @Override
            public void onEditModeChanged(boolean editMode) {
                if (!editMode && inOfflineEditor) {
                    exitOfflineEditor();
                }
            }
        });
        previewOverlay.setEditMode(true);
    }

    private void exitOfflineEditor() {
        inOfflineEditor = false;
        if (previewOverlay != null) {
            previewOverlay.destroy();
            previewOverlay = null;
        }
        showManagerScreen();
    }

    private void launchImportPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain"});
        startActivityForResult(intent, REQ_IMPORT_JSON);
    }

    private void launchExportPicker(ControlProfile profile) {
        pendingExportProfileId = profile.id;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        String safeFile = profile.name.replaceAll("[^a-zA-Z0-9_\\- ]", "_").trim();
        if (safeFile.isEmpty()) {
            safeFile = "moonlight_controls";
        }
        intent.putExtra(Intent.EXTRA_TITLE, safeFile + ".json");
        startActivityForResult(intent, REQ_EXPORT_JSON);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQ_IMPORT_JSON) {
            try {
                ControlProfile imported = profileManager.importFromUri(getContentResolver(), uri);
                refreshProfiles();
                Toast.makeText(this, getString(R.string.custom_controls_import_success, imported.name), Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, getString(R.string.custom_controls_import_failed, e.getMessage()), Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == REQ_EXPORT_JSON && pendingExportProfileId != null) {
            try {
                profileManager.exportToUri(getContentResolver(), pendingExportProfileId, uri);
                Toast.makeText(this, R.string.custom_controls_export_success, Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(this, getString(R.string.custom_controls_export_failed, e.getMessage()), Toast.LENGTH_LONG).show();
            } finally {
                pendingExportProfileId = null;
            }
        }
    }

    private static final CustomControlInputSink NO_OP_SINK = new CustomControlInputSink() {
        @Override
        public short translateKeyCode(int androidKeyCode) {
            return 0;
        }

        @Override
        public boolean hasNormalizedMapping(int androidKeyCode) {
            return false;
        }

        @Override
        public byte getExternalModifierState() {
            return 0;
        }

        @Override
        public void sendKeyEvent(short keyMap, byte keyDirection, byte modifier, byte flags) {
        }

        @Override
        public void sendMouseButton(byte button, boolean down) {
        }

        @Override
        public void sendMouseScroll(byte scrollAmount) {
        }

        @Override
        public void performSystemAction(ControlAction.SystemAction action) {
        }
    };
}
