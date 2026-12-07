package com.limelight.binding.input.custom_controls.input;

import com.limelight.binding.input.custom_controls.model.ControlAction;

public interface CustomControlInputSink {
    short translateKeyCode(int androidKeyCode);

    boolean hasNormalizedMapping(int androidKeyCode);

    byte getExternalModifierState();

    void sendKeyEvent(short keyMap, byte keyDirection, byte modifier, byte flags);

    void sendMouseButton(byte button, boolean down);

    void sendMouseScroll(byte scrollAmount);

    void performSystemAction(ControlAction.SystemAction action);
}
