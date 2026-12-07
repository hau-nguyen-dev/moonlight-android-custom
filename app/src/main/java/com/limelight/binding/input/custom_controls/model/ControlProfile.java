package com.limelight.binding.input.custom_controls.model;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ControlProfile {
    public static final int SCHEMA_VERSION = 1;

    public int schemaVersion;
    public String id;
    public String name;
    public long createdAt;
    public long updatedAt;
    public final List<CustomControlItem> items = new ArrayList<>();

    public ControlProfile() {
        long now = System.currentTimeMillis();
        this.schemaVersion = SCHEMA_VERSION;
        this.id = UUID.randomUUID().toString();
        this.name = "Default";
        this.createdAt = now;
        this.updatedAt = now;
    }

    public static ControlProfile createEmpty(String name) {
        ControlProfile profile = new ControlProfile();
        profile.name = (name == null || name.trim().isEmpty()) ? "Default" : name.trim();
        return profile;
    }

    public ControlProfile copyWithNewId(String newName) {
        ControlProfile clone = createEmpty(newName);
        for (CustomControlItem item : this.items) {
            clone.items.add(item.copy(true));
        }
        return clone;
    }

    public CustomControlItem findItemById(String itemId) {
        if (itemId == null) {
            return null;
        }
        for (CustomControlItem item : items) {
            if (itemId.equals(item.id)) {
                return item;
            }
            for (CustomControlItem child : item.children) {
                if (itemId.equals(child.id)) {
                    return child;
                }
            }
        }
        return null;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("schemaVersion", SCHEMA_VERSION);
        obj.put("id", id);
        obj.put("name", name != null ? name : "Default");
        obj.put("createdAt", createdAt);
        obj.put("updatedAt", updatedAt);
        JSONArray itemArr = new JSONArray();
        for (CustomControlItem item : items) {
            itemArr.put(item.toJson());
        }
        obj.put("items", itemArr);
        return obj;
    }

    public static ControlProfile fromJson(JSONObject obj) throws JSONException {
        if (obj == null) {
            throw new JSONException("Empty JSON object");
        }
        int version = obj.optInt("schemaVersion", SCHEMA_VERSION);
        if (version < 1 || version > SCHEMA_VERSION) {
            throw new JSONException("Unsupported control profile schemaVersion: " + version);
        }
        if (!obj.has("items") || obj.isNull("items")) {
            throw new JSONException("Missing 'items' array in control profile");
        }
        JSONArray itemArr = obj.getJSONArray("items");

        ControlProfile profile = new ControlProfile();
        profile.schemaVersion = version;
        String parsedId = obj.optString("id", "").trim();
        profile.id = parsedId.isEmpty() ? UUID.randomUUID().toString() : parsedId;
        String parsedName = obj.optString("name", "Imported Layout").trim();
        profile.name = parsedName.isEmpty() ? "Imported Layout" : parsedName;
        long now = System.currentTimeMillis();
        profile.createdAt = obj.optLong("createdAt", now);
        profile.updatedAt = obj.optLong("updatedAt", now);

        for (int i = 0; i < itemArr.length(); i++) {
            JSONObject itemObj = itemArr.optJSONObject(i);
            if (itemObj != null) {
                profile.items.add(CustomControlItem.fromJson(itemObj));
            }
        }
        return profile;
    }
}
