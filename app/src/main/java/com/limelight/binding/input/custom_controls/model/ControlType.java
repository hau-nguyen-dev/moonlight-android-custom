package com.limelight.binding.input.custom_controls.model;

public enum ControlType {
    BUTTON,
    DRAWER,
    JOYSTICK;

    public static ControlType fromString(String value) {
        if (value != null) {
            for (ControlType type : values()) {
                if (type.name().equalsIgnoreCase(value)) {
                    return type;
                }
            }
        }
        return BUTTON;
    }
}
