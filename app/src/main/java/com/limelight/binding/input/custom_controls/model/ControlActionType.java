package com.limelight.binding.input.custom_controls.model;

public enum ControlActionType {
    KEY,
    MOUSE_BUTTON,
    MOUSE_SCROLL,
    SYSTEM;

    public static ControlActionType fromString(String value) {
        if (value != null) {
            for (ControlActionType type : values()) {
                if (type.name().equalsIgnoreCase(value)) {
                    return type;
                }
            }
        }
        return KEY;
    }
}
