package com.limelight.binding.input.custom_controls.model;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.preference.PreferenceManager;

import com.limelight.LimeLog;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class ControlProfileManager {
    private static final String PREF_ACTIVE_PROFILE_ID = "custom_controls_active_profile_id";
    private static final String DIR_NAME = "custom_controls";
    private static final int MAX_IMPORT_BYTES = 2 * 1024 * 1024;

    private final Context context;
    private final File storageDir;
    private final SharedPreferences prefs;

    public ControlProfileManager(Context context) {
        this.context = context.getApplicationContext();
        this.storageDir = new File(this.context.getFilesDir(), DIR_NAME);
        if (!this.storageDir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            this.storageDir.mkdirs();
        }
        this.prefs = PreferenceManager.getDefaultSharedPreferences(this.context);
    }

    public synchronized List<ControlProfile> listProfiles() {
        List<ControlProfile> result = new ArrayList<>();
        File[] files = storageDir.listFiles();
        if (files != null) {
            for (File file : files) {
                if (!file.isFile() || !file.getName().endsWith(".json")) {
                    continue;
                }
                try {
                    String raw = readUtf8File(file, MAX_IMPORT_BYTES);
                    ControlProfile profile = ControlProfile.fromJson(new JSONObject(raw));
                    result.add(profile);
                } catch (Exception e) {
                    LimeLog.warning("Failed to load custom control profile " + file.getName() + ": " + e.getMessage());
                }
            }
        }

        if (result.isEmpty()) {
            ControlProfile defaultProfile = ControlProfile.createEmpty("Default");
            saveProfileInternal(defaultProfile);
            setActiveProfileId(defaultProfile.id);
            result.add(defaultProfile);
        }

        Collections.sort(result, new Comparator<ControlProfile>() {
            @Override
            public int compare(ControlProfile a, ControlProfile b) {
                int byName = a.name.compareToIgnoreCase(b.name);
                if (byName != 0) {
                    return byName;
                }
                return Long.compare(a.createdAt, b.createdAt);
            }
        });
        return result;
    }

    public synchronized String getActiveProfileId() {
        return prefs.getString(PREF_ACTIVE_PROFILE_ID, null);
    }

    public synchronized void setActiveProfileId(String id) {
        prefs.edit().putString(PREF_ACTIVE_PROFILE_ID, id).apply();
    }

    public synchronized ControlProfile getActiveProfile() {
        String activeId = getActiveProfileId();
        List<ControlProfile> profiles = listProfiles();
        if (activeId != null) {
            for (ControlProfile profile : profiles) {
                if (activeId.equals(profile.id)) {
                    return profile;
                }
            }
        }
        ControlProfile first = profiles.get(0);
        setActiveProfileId(first.id);
        return first;
    }

    public synchronized ControlProfile loadProfile(String id) {
        if (id == null) {
            return null;
        }
        File file = getProfileFile(id);
        if (!file.exists()) {
            return null;
        }
        try {
            String raw = readUtf8File(file, MAX_IMPORT_BYTES);
            return ControlProfile.fromJson(new JSONObject(raw));
        } catch (Exception e) {
            LimeLog.warning("Failed to read profile " + id + ": " + e.getMessage());
            return null;
        }
    }

    public synchronized ControlProfile createEmptyProfile(String name) {
        String uniqueName = makeUniqueName(name == null || name.trim().isEmpty() ? "New Layout" : name.trim());
        ControlProfile profile = ControlProfile.createEmpty(uniqueName);
        saveProfileInternal(profile);
        return profile;
    }

    public synchronized boolean saveProfile(ControlProfile profile) {
        if (profile == null) {
            return false;
        }
        profile.updatedAt = System.currentTimeMillis();
        return saveProfileInternal(profile);
    }

    public synchronized ControlProfile duplicateProfile(String sourceId, String newName) {
        ControlProfile source = loadProfile(sourceId);
        if (source == null) {
            return null;
        }
        String candidate = (newName == null || newName.trim().isEmpty()) ? (source.name + " Copy") : newName.trim();
        ControlProfile copy = source.copyWithNewId(makeUniqueName(candidate));
        saveProfileInternal(copy);
        return copy;
    }

    public synchronized boolean renameProfile(String id, String newName) {
        if (newName == null || newName.trim().isEmpty()) {
            return false;
        }
        ControlProfile profile = loadProfile(id);
        if (profile == null) {
            return false;
        }
        profile.name = newName.trim();
        return saveProfile(profile);
    }

    public synchronized void deleteProfile(String id) {
        if (id == null) {
            return;
        }
        File file = getProfileFile(id);
        if (file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
        List<ControlProfile> remaining = listProfiles();
        String activeId = getActiveProfileId();
        boolean foundActive = false;
        for (ControlProfile p : remaining) {
            if (p.id.equals(activeId)) {
                foundActive = true;
                break;
            }
        }
        if (!foundActive && !remaining.isEmpty()) {
            setActiveProfileId(remaining.get(0).id);
        }
    }

    public synchronized void exportToUri(ContentResolver resolver, String id, Uri uri) throws IOException, JSONException {
        ControlProfile profile = loadProfile(id);
        if (profile == null) {
            throw new IOException("Profile not found");
        }
        String serialized = profile.toJson().toString(2);
        try (OutputStream out = resolver.openOutputStream(uri)) {
            if (out == null) {
                throw new IOException("Could not open output stream for export");
            }
            out.write(serialized.getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
    }

    public synchronized ControlProfile importFromUri(ContentResolver resolver, Uri uri) throws IOException, JSONException {
        String raw;
        try (InputStream in = resolver.openInputStream(uri)) {
            if (in == null) {
                throw new IOException("Could not open input stream for import");
            }
            raw = readUtf8Stream(in, MAX_IMPORT_BYTES);
        }
        ControlProfile parsed = ControlProfile.fromJson(new JSONObject(raw));
        // Always assign fresh IDs and unique name on import to avoid colliding with local profiles
        ControlProfile imported = parsed.copyWithNewId(makeUniqueName(parsed.name));
        if (!saveProfileInternal(imported)) {
            throw new IOException("Failed to save imported profile");
        }
        return imported;
    }

    private boolean saveProfileInternal(ControlProfile profile) {
        if (profile.id == null || profile.id.trim().isEmpty()) {
            profile.id = UUID.randomUUID().toString();
        }
        File file = getProfileFile(profile.id);
        try (FileOutputStream out = new FileOutputStream(file)) {
            String json = profile.toJson().toString(2);
            out.write(json.getBytes(StandardCharsets.UTF_8));
            out.flush();
            return true;
        } catch (Exception e) {
            LimeLog.warning("Failed to save profile " + profile.id + ": " + e.getMessage());
            return false;
        }
    }

    private File getProfileFile(String id) {
        String safeId = id.replaceAll("[^a-zA-Z0-9_\\-]", "_");
        if (safeId.isEmpty()) {
            safeId = UUID.randomUUID().toString();
        }
        return new File(storageDir, safeId + ".json");
    }

    private String makeUniqueName(String desired) {
        List<ControlProfile> existing = listProfiles();
        String candidate = desired;
        int suffix = 2;
        while (nameExists(existing, candidate)) {
            candidate = desired + " (" + suffix + ")";
            suffix++;
        }
        return candidate;
    }

    private boolean nameExists(List<ControlProfile> profiles, String name) {
        for (ControlProfile profile : profiles) {
            if (profile.name.equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }

    private static String readUtf8File(File file, int maxBytes) throws IOException {
        try (FileInputStream in = new FileInputStream(file)) {
            return readUtf8Stream(in, maxBytes);
        }
    }

    private static String readUtf8Stream(InputStream in, int maxBytes) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        int total = 0;
        int read;
        while ((read = in.read(chunk)) != -1) {
            total += read;
            if (total > maxBytes) {
                throw new IOException("Profile JSON exceeds maximum allowed size (" + maxBytes + " bytes)");
            }
            buffer.write(chunk, 0, read);
        }
        return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
    }
}
