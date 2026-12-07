package com.limelight.binding.input.custom_controls.model;

import android.view.KeyEvent;

import com.limelight.nvstream.input.MouseButtonPacket;

import org.json.JSONException;
import org.json.JSONObject;

public class ControlAction {
    public enum SystemAction {
        TOGGLE_IME,
        TOGGLE_MOUSE_MODE,
        TOGGLE_OVERLAY,
        OPEN_QUICK_MENU;

        public static SystemAction fromString(String value) {
            if (value != null) {
                for (SystemAction action : values()) {
                    if (action.name().equalsIgnoreCase(value)) {
                        return action;
                    }
                }
            }
            return TOGGLE_IME;
        }
    }

    public ControlActionType actionType;
    public int keyCode;
    public byte mouseButton;
    public int scrollDelta;
    public SystemAction systemAction;

    public ControlAction() {
        this.actionType = ControlActionType.KEY;
        this.keyCode = KeyEvent.KEYCODE_UNKNOWN;
        this.mouseButton = MouseButtonPacket.BUTTON_LEFT;
        this.scrollDelta = 1;
        this.systemAction = SystemAction.TOGGLE_IME;
    }

    public static ControlAction key(int keyCode) {
        ControlAction action = new ControlAction();
        action.actionType = ControlActionType.KEY;
        action.keyCode = keyCode;
        return action;
    }

    public static ControlAction mouseButton(byte button) {
        ControlAction action = new ControlAction();
        action.actionType = ControlActionType.MOUSE_BUTTON;
        action.mouseButton = button;
        return action;
    }

    public static ControlAction mouseScroll(int delta) {
        ControlAction action = new ControlAction();
        action.actionType = ControlActionType.MOUSE_SCROLL;
        action.scrollDelta = delta >= 0 ? 1 : -1;
        return action;
    }

    public static ControlAction system(SystemAction systemAction) {
        ControlAction action = new ControlAction();
        action.actionType = ControlActionType.SYSTEM;
        action.systemAction = systemAction != null ? systemAction : SystemAction.TOGGLE_IME;
        return action;
    }

    public ControlAction copy() {
        ControlAction clone = new ControlAction();
        clone.actionType = this.actionType;
        clone.keyCode = this.keyCode;
        clone.mouseButton = this.mouseButton;
        clone.scrollDelta = this.scrollDelta;
        clone.systemAction = this.systemAction;
        return clone;
    }

    public JSONObject toJson() throws JSONException {
        JSONObject obj = new JSONObject();
        obj.put("actionType", actionType.name());
        switch (actionType) {
            case KEY:
                obj.put("keyCode", keyCode);
                break;
            case MOUSE_BUTTON:
                obj.put("mouseButton", (int) mouseButton);
                break;
            case MOUSE_SCROLL:
                obj.put("scrollDelta", scrollDelta);
                break;
            case SYSTEM:
                obj.put("systemAction", systemAction.name());
                break;
        }
        return obj;
    }

    public static ControlAction fromJson(JSONObject obj) {
        ControlAction action = new ControlAction();
        action.actionType = ControlActionType.fromString(obj.optString("actionType", "KEY"));
        switch (action.actionType) {
            case KEY:
                action.keyCode = obj.optInt("keyCode", KeyEvent.KEYCODE_UNKNOWN);
                break;
            case MOUSE_BUTTON:
                action.mouseButton = (byte) obj.optInt("mouseButton", MouseButtonPacket.BUTTON_LEFT);
                break;
            case MOUSE_SCROLL:
                int delta = obj.optInt("scrollDelta", 1);
                action.scrollDelta = delta >= 0 ? 1 : -1;
                break;
            case SYSTEM:
                action.systemAction = SystemAction.fromString(obj.optString("systemAction", "TOGGLE_IME"));
                break;
        }
        return action;
    }
}
