package com.limelight.binding.input.custom_controls.model;

public enum ControlAnchor {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    CENTER;

    public static ControlAnchor fromString(String value) {
        if (value != null) {
            for (ControlAnchor anchor : values()) {
                if (anchor.name().equalsIgnoreCase(value)) {
                    return anchor;
                }
            }
        }
        return TOP_LEFT;
    }
}
