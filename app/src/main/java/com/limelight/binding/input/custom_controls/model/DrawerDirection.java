package com.limelight.binding.input.custom_controls.model;

public enum DrawerDirection {
    RIGHT,
    LEFT,
    UP,
    DOWN,
    GRID;

    public static DrawerDirection fromString(String value) {
        if (value != null) {
            for (DrawerDirection dir : values()) {
                if (dir.name().equalsIgnoreCase(value)) {
                    return dir;
                }
            }
        }
        return RIGHT;
    }
}
