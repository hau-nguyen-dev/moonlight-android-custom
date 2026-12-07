package com.limelight.binding.input.custom_controls.model;

import android.graphics.Rect;
import android.view.KeyEvent;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CustomControlItem {
    public static final int MAX_ACTIONS = 4;

    public static final int DEFAULT_BG_COLOR = 0xB31E222A;
    public static final int DEFAULT_PRESSED_BG_COLOR = 0xCC2979FF;
    public static final int DEFAULT_STROKE_COLOR = 0x99FFFFFF;
    public static final int DEFAULT_TEXT_COLOR = 0xFFFFFFFF;

    public String id;
    public ControlType type;
    public String label;

    public ControlAnchor anchor;
    public float xRatio;
    public float yRatio;
    public float widthDp;
    public float heightDp;

    public int bgColor;
    public int pressedBgColor;
    public int strokeColor;
    public float strokeWidthDp;
    public int textColor;
    public float textSizeSp;
    public float cornerRadiusDp;
    public float opacity;

    // BUTTON fields
    public final List<ControlAction> actions = new ArrayList<>();
    public boolean toggleable;

    // DRAWER fields
    public DrawerDirection drawerDirection;
    public boolean autoCollapseOnPress;
    public final List<CustomControlItem> children = new ArrayList<>();

    // JOYSTICK fields
    public JoystickPreset joystickPreset;
    public int upKeyCode;
    public int downKeyCode;
    public int leftKeyCode;
    public int rightKeyCode;
    public float deadzoneRatio;
    public boolean enableDiagonal;

    public CustomControlItem() {
        this.id = UUID.randomUUID().toString();
        this.type = ControlType.BUTTON;
        this.label = "Key";
        this.anchor = ControlAnchor.CENTER;
        this.xRatio = 0f;
        this.yRatio = 0f;
        this.widthDp = 56f;
        this.heightDp = 56f;
        this.bgColor = DEFAULT_BG_COLOR;
        this.pressedBgColor = DEFAULT_PRESSED_BG_COLOR;
        this.strokeColor = DEFAULT_STROKE_COLOR;
        this.strokeWidthDp = 1.5f;
        this.textColor = DEFAULT_TEXT_COLOR;
        this.textSizeSp = 13f;
        this.cornerRadiusDp = 12f;
        this.opacity = 0.85f;

        this.toggleable = false;

        this.drawerDirection = DrawerDirection.RIGHT;
        this.autoCollapseOnPress = true;

        this.joystickPreset = JoystickPreset.WASD;
        this.upKeyCode = KeyEvent.KEYCODE_W;
        this.downKeyCode = KeyEvent.KEYCODE_S;
        this.leftKeyCode = KeyEvent.KEYCODE_A;
        this.rightKeyCode = KeyEvent.KEYCODE_D;
        this.deadzoneRatio = 0.22f;
        this.enableDiagonal = true;
    }

    public static CustomControlItem createDefaultButton(String label, int keyCode) {
        CustomControlItem item = new CustomControlItem();
        item.type = ControlType.BUTTON;
        item.label = label;
        item.actions.add(ControlAction.key(keyCode));
        return item;
    }

    public static CustomControlItem createDefaultDrawer(String label) {
        CustomControlItem item = new CustomControlItem();
        item.type = ControlType.DRAWER;
        item.label = label;
        item.widthDp = 64f;
        item.heightDp = 48f;
        item.drawerDirection = DrawerDirection.RIGHT;
        item.autoCollapseOnPress = true;
        return item;
    }

    public static CustomControlItem createDefaultJoystick(String label) {
        CustomControlItem item = new CustomControlItem();
        item.type = ControlType.JOYSTICK;
        item.label = label;
        item.anchor = ControlAnchor.BOTTOM_LEFT;
        item.xRatio = 0.06f;
        item.yRatio = 0.08f;
        item.widthDp = 130f;
        item.heightDp = 130f;
        item.cornerRadiusDp = 65f;
        item.joystickPreset = JoystickPreset.WASD;
        JoystickPreset.WASD.applyKeys(item);
        return item;
    }

    public CustomControlItem copy(boolean newIds) {
        CustomControlItem clone = new CustomControlItem();
        clone.id = newIds ? UUID.randomUUID().toString() : this.id;
        clone.type = this.type;
        clone.label = this.label;
        clone.anchor = this.anchor;
        clone.xRatio = this.xRatio;
        clone.yRatio = this.yRatio;
        clone.widthDp = this.widthDp;
        clone.heightDp = this.heightDp;
        clone.bgColor = this.bgColor;
        clone.pressedBgColor = this.pressedBgColor;
        clone.strokeColor = this.strokeColor;
        clone.strokeWidthDp = this.strokeWidthDp;
        clone.textColor = this.textColor;
        clone.textSizeSp = this.textSizeSp;
        clone.cornerRadiusDp = this.cornerRadiusDp;
        clone.opacity = this.opacity;
        clone.toggleable = this.toggleable;
        for (ControlAction action : this.actions) {
            clone.actions.add(action.copy());
        }
        clone.drawerDirection = this.drawerDirection;
        clone.autoCollapseOnPress = this.autoCollapseOnPress;
        for (CustomControlItem child : this.children) {
            clone.children.add(child.copy(newIds));
        }
        clone.joystickPreset = this.joystickPreset;
        clone.upKeyCode = this.upKeyCode;
        clone.downKeyCode = this.downKeyCode;
        clone.leftKeyCode = this.leftKeyCode;
        clone.rightKeyCode = this.rightKeyCode;
        clone.deadzoneRatio = this.deadzoneRatio;
        clone.enableDiagonal = this.enableDiagonal;
        return clone;
    }

    /**
     * Resolves anchored normalized coordinates into clamped pixel bounds inside a container.
     */
    public Rect computeBounds(int containerW, int containerH, float density) {
        int wPx = Math.max(dpToPx(24f, density), dpToPx(widthDp, density));
        int hPx = Math.max(dpToPx(24f, density), dpToPx(heightDp, density));
        if (containerW <= 0 || containerH <= 0) {
            return new Rect(0, 0, wPx, hPx);
        }

        wPx = Math.min(wPx, containerW);
        hPx = Math.min(hPx, containerH);

        int maxLeft = Math.max(0, containerW - wPx);
        int maxTop = Math.max(0, containerH - hPx);

        float leftF;
        float topF;
        switch (anchor) {
            case TOP_LEFT:
                leftF = xRatio * containerW;
                topF = yRatio * containerH;
                break;
            case TOP_RIGHT:
                leftF = containerW - wPx - (xRatio * containerW);
                topF = yRatio * containerH;
                break;
            case BOTTOM_LEFT:
                leftF = xRatio * containerW;
                topF = containerH - hPx - (yRatio * containerH);
                break;
            case BOTTOM_RIGHT:
                leftF = containerW - wPx - (xRatio * containerW);
                topF = containerH - hPx - (yRatio * containerH);
                break;
            case CENTER:
            default:
                leftF = ((0.5f + xRatio) * containerW) - (wPx / 2f);
                topF = ((0.5f + yRatio) * containerH) - (hPx / 2f);
                break;
        }

        int left = clampInt(Math.round(leftF), 0, maxLeft);
        int top = clampInt(Math.round(topF), 0, maxTop);
        return new Rect(left, top, left + wPx, top + hPx);
    }

    /**
     * Updates xRatio/yRatio from pixel top-left coordinates while respecting current anchor.
     */
    public void updateRatioFromPosition(int left, int top, int wPx, int hPx, int containerW, int containerH) {
        if (containerW <= 0 || containerH <= 0) {
            return;
        }
        int clampedLeft = clampInt(left, 0, Math.max(0, containerW - wPx));
        int clampedTop = clampInt(top, 0, Math.max(0, containerH - hPx));

        switch (anchor) {
            case TOP_LEFT:
                xRatio = (float) clampedLeft / containerW;
                yRatio = (float) clampedTop / containerH;
                break;
            case TOP_RIGHT:
                xRatio = (float) (containerW - wPx - clampedLeft) / containerW;
                yRatio = (float) clampedTop / containerH;
                break;
            case BOTTOM_LEFT:
                xRatio = (float) clampedLeft / containerW;
                yRatio = (float) (containerH - hPx - clampedTop) / containerH;
                break;
            case BOTTOM_RIGHT:
                xRatio = (float) (containerW - wPx - clampedLeft) / containerW;
                yRatio = (float) (containerH - hPx - clampedTop) / containerH;
                break;
            case CENTER:
            default:
                xRatio = ((clampedLeft + wPx / 2f) / containerW) - 0.5f;
                yRatio = ((clampedTop + hPx / 2f) / containerH) - 0.5f;
                break;
        }
    }

    public static int dpToPx(float dp, float density) {
        return Math.round(dp * density);
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clampFloat(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("id", id);
        obj.put("type", type.name());
        obj.put("label", label != null ? label : "");
        obj.put("anchor", anchor.name());
        obj.put("xRatio", xRatio);
        obj.put("yRatio", yRatio);
        obj.put("widthDp", widthDp);
        obj.put("heightDp", heightDp);
        obj.put("bgColor", bgColor);
        obj.put("pressedBgColor", pressedBgColor);
        obj.put("strokeColor", strokeColor);
        obj.put("strokeWidthDp", strokeWidthDp);
        obj.put("textColor", textColor);
        obj.put("textSizeSp", textSizeSp);
        obj.put("cornerRadiusDp", cornerRadiusDp);
        obj.put("opacity", opacity);

        if (type == ControlType.BUTTON) {
            obj.put("toggleable", toggleable);
            JSONArray actionArr = new JSONArray();
            int limit = Math.min(actions.size(), MAX_ACTIONS);
            for (int i = 0; i < limit; i++) {
                actionArr.put(actions.get(i).toJson());
            }
            obj.put("actions", actionArr);
        } else if (type == ControlType.DRAWER) {
            obj.put("drawerDirection", drawerDirection.name());
            obj.put("autoCollapseOnPress", autoCollapseOnPress);
            JSONArray childArr = new JSONArray();
            for (CustomControlItem child : children) {
                childArr.put(child.toJson());
            }
            obj.put("children", childArr);
        } else if (type == ControlType.JOYSTICK) {
            obj.put("joystickPreset", joystickPreset.name());
            obj.put("upKeyCode", upKeyCode);
            obj.put("downKeyCode", downKeyCode);
            obj.put("leftKeyCode", leftKeyCode);
            obj.put("rightKeyCode", rightKeyCode);
            obj.put("deadzoneRatio", deadzoneRatio);
            obj.put("enableDiagonal", enableDiagonal);
        }
        return obj;
    }

    public static CustomControlItem fromJson(JSONObject obj) {
        CustomControlItem item = new CustomControlItem();
        String parsedId = obj.optString("id", "");
        item.id = parsedId.isEmpty() ? UUID.randomUUID().toString() : parsedId;
        item.type = ControlType.fromString(obj.optString("type", "BUTTON"));
        item.label = obj.optString("label", "");
        item.anchor = ControlAnchor.fromString(obj.optString("anchor", "CENTER"));
        item.xRatio = clampFloat((float) obj.optDouble("xRatio", 0.0), -1.0f, 1.0f);
        item.yRatio = clampFloat((float) obj.optDouble("yRatio", 0.0), -1.0f, 1.0f);
        item.widthDp = clampFloat((float) obj.optDouble("widthDp", 56.0), 24f, 360f);
        item.heightDp = clampFloat((float) obj.optDouble("heightDp", 56.0), 24f, 360f);
        item.bgColor = obj.optInt("bgColor", DEFAULT_BG_COLOR);
        item.pressedBgColor = obj.optInt("pressedBgColor", DEFAULT_PRESSED_BG_COLOR);
        item.strokeColor = obj.optInt("strokeColor", DEFAULT_STROKE_COLOR);
        item.strokeWidthDp = clampFloat((float) obj.optDouble("strokeWidthDp", 1.5), 0f, 8f);
        item.textColor = obj.optInt("textColor", DEFAULT_TEXT_COLOR);
        item.textSizeSp = clampFloat((float) obj.optDouble("textSizeSp", 13.0), 8f, 36f);
        item.cornerRadiusDp = clampFloat((float) obj.optDouble("cornerRadiusDp", 12.0), 0f, 180f);
        item.opacity = clampFloat((float) obj.optDouble("opacity", 0.85), 0.1f, 1.0f);

        item.toggleable = obj.optBoolean("toggleable", false);
        JSONArray actionArr = obj.optJSONArray("actions");
        if (actionArr != null) {
            int limit = Math.min(actionArr.length(), MAX_ACTIONS);
            for (int i = 0; i < limit; i++) {
                JSONObject actionObj = actionArr.optJSONObject(i);
                if (actionObj != null) {
                    item.actions.add(ControlAction.fromJson(actionObj));
                }
            }
        }

        item.drawerDirection = DrawerDirection.fromString(obj.optString("drawerDirection", "RIGHT"));
        item.autoCollapseOnPress = obj.optBoolean("autoCollapseOnPress", true);
        JSONArray childArr = obj.optJSONArray("children");
        if (childArr != null) {
            for (int i = 0; i < childArr.length(); i++) {
                JSONObject childObj = childArr.optJSONObject(i);
                if (childObj != null) {
                    CustomControlItem child = CustomControlItem.fromJson(childObj);
                    // Nested drawers inside drawers are disallowed to keep overlay flat and predictable
                    child.type = ControlType.BUTTON;
                    item.children.add(child);
                }
            }
        }

        item.joystickPreset = JoystickPreset.fromString(obj.optString("joystickPreset", "WASD"));
        item.upKeyCode = obj.optInt("upKeyCode", KeyEvent.KEYCODE_W);
        item.downKeyCode = obj.optInt("downKeyCode", KeyEvent.KEYCODE_S);
        item.leftKeyCode = obj.optInt("leftKeyCode", KeyEvent.KEYCODE_A);
        item.rightKeyCode = obj.optInt("rightKeyCode", KeyEvent.KEYCODE_D);
        item.deadzoneRatio = clampFloat((float) obj.optDouble("deadzoneRatio", 0.22), 0.05f, 0.70f);
        item.enableDiagonal = obj.optBoolean("enableDiagonal", true);
        return item;
    }
}
