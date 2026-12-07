package com.limelight.binding.input.custom_controls.model;

import android.view.KeyEvent;

public enum JoystickPreset {
    WASD,
    ARROWS,
    CUSTOM;

    public static JoystickPreset fromString(String value) {
        if (value != null) {
            for (JoystickPreset preset : values()) {
                if (preset.name().equalsIgnoreCase(value)) {
                    return preset;
                }
            }
        }
        return WASD;
    }

    public void applyKeys(CustomControlItem item) {
        if (this == WASD) {
            item.upKeyCode = KeyEvent.KEYCODE_W;
            item.downKeyCode = KeyEvent.KEYCODE_S;
            item.leftKeyCode = KeyEvent.KEYCODE_A;
            item.rightKeyCode = KeyEvent.KEYCODE_D;
        } else if (this == ARROWS) {
            item.upKeyCode = KeyEvent.KEYCODE_DPAD_UP;
            item.downKeyCode = KeyEvent.KEYCODE_DPAD_DOWN;
            item.leftKeyCode = KeyEvent.KEYCODE_DPAD_LEFT;
            item.rightKeyCode = KeyEvent.KEYCODE_DPAD_RIGHT;
        }
    }
}
