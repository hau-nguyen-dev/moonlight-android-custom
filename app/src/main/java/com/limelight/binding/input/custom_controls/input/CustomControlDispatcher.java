package com.limelight.binding.input.custom_controls.input;

import android.view.KeyEvent;

import com.limelight.binding.input.custom_controls.model.ControlAction;
import com.limelight.nvstream.input.KeyboardPacket;
import com.limelight.nvstream.jni.MoonBridge;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reference-counted key/modifier/mouse dispatcher for virtual keyboard controls.
 * Ensures overlapping combos, toggles, and directional joystick keys never prematurely
 * release a shared key or leave stuck modifiers when the overlay hides or pauses.
 */
public class CustomControlDispatcher {
    private final CustomControlInputSink sink;
    private final Map<Integer, Integer> activeKeyRefCounts = new HashMap<>();
    private final Map<Byte, Integer> activeMouseRefCounts = new HashMap<>();

    public CustomControlDispatcher(CustomControlInputSink sink) {
        this.sink = sink;
    }

    public synchronized void pressActions(List<ControlAction> actions) {
        if (actions == null || actions.isEmpty()) {
            return;
        }
        for (int i = 0; i < actions.size(); i++) {
            pressSingleAction(actions.get(i));
        }
    }

    public synchronized void releaseActions(List<ControlAction> actions) {
        if (actions == null || actions.isEmpty()) {
            return;
        }
        // Release in reverse order so primary keys come up before modifiers (e.g. C before Ctrl)
        for (int i = actions.size() - 1; i >= 0; i--) {
            releaseSingleAction(actions.get(i));
        }
    }

    public synchronized void pressKey(int androidKeyCode) {
        if (androidKeyCode == KeyEvent.KEYCODE_UNKNOWN) {
            return;
        }
        Integer current = activeKeyRefCounts.get(androidKeyCode);
        int next = (current == null ? 0 : current) + 1;
        activeKeyRefCounts.put(androidKeyCode, next);
        if (next == 1) {
            dispatchKey(androidKeyCode, KeyboardPacket.KEY_DOWN);
        }
    }

    public synchronized void releaseKey(int androidKeyCode) {
        if (androidKeyCode == KeyEvent.KEYCODE_UNKNOWN) {
            return;
        }
        Integer current = activeKeyRefCounts.get(androidKeyCode);
        if (current == null || current <= 0) {
            return;
        }
        if (current == 1) {
            activeKeyRefCounts.remove(androidKeyCode);
            dispatchKey(androidKeyCode, KeyboardPacket.KEY_UP);
        } else {
            activeKeyRefCounts.put(androidKeyCode, current - 1);
        }
    }

    public synchronized void pressMouseButton(byte button) {
        Integer current = activeMouseRefCounts.get(button);
        int next = (current == null ? 0 : current) + 1;
        activeMouseRefCounts.put(button, next);
        if (next == 1 && sink != null) {
            sink.sendMouseButton(button, true);
        }
    }

    public synchronized void releaseMouseButton(byte button) {
        Integer current = activeMouseRefCounts.get(button);
        if (current == null || current <= 0) {
            return;
        }
        if (current == 1) {
            activeMouseRefCounts.remove(button);
            if (sink != null) {
                sink.sendMouseButton(button, false);
            }
        } else {
            activeMouseRefCounts.put(button, current - 1);
        }
    }

    public synchronized void releaseAll() {
        List<Integer> nonModifiers = new ArrayList<>();
        List<Integer> modifiers = new ArrayList<>();
        for (Integer keyCode : activeKeyRefCounts.keySet()) {
            if (isModifierKey(keyCode)) {
                modifiers.add(keyCode);
            } else {
                nonModifiers.add(keyCode);
            }
        }
        activeKeyRefCounts.clear();

        for (Integer keyCode : nonModifiers) {
            dispatchKey(keyCode, KeyboardPacket.KEY_UP);
        }
        for (Integer keyCode : modifiers) {
            dispatchKey(keyCode, KeyboardPacket.KEY_UP);
        }

        List<Byte> heldMouse = new ArrayList<>(activeMouseRefCounts.keySet());
        activeMouseRefCounts.clear();
        if (sink != null) {
            for (Byte button : heldMouse) {
                sink.sendMouseButton(button, false);
            }
        }
    }

    private void pressSingleAction(ControlAction action) {
        if (action == null || action.actionType == null) {
            return;
        }
        switch (action.actionType) {
            case KEY:
                pressKey(action.keyCode);
                break;
            case MOUSE_BUTTON:
                pressMouseButton(action.mouseButton);
                break;
            case MOUSE_SCROLL:
                if (sink != null) {
                    sink.sendMouseScroll((byte) action.scrollDelta);
                }
                break;
            case SYSTEM:
                if (sink != null && action.systemAction != null) {
                    sink.performSystemAction(action.systemAction);
                }
                break;
        }
    }

    private void releaseSingleAction(ControlAction action) {
        if (action == null || action.actionType == null) {
            return;
        }
        switch (action.actionType) {
            case KEY:
                releaseKey(action.keyCode);
                break;
            case MOUSE_BUTTON:
                releaseMouseButton(action.mouseButton);
                break;
            case MOUSE_SCROLL:
            case SYSTEM:
                // Instantaneous one-shot actions on press
                break;
        }
    }

    private void dispatchKey(int androidKeyCode, byte direction) {
        if (sink == null) {
            return;
        }
        short translated = sink.translateKeyCode(androidKeyCode);
        if (translated == 0) {
            return;
        }
        byte modifier = computeEffectiveModifiers(androidKeyCode);
        byte flags = sink.hasNormalizedMapping(androidKeyCode) ? 0 : (byte) MoonBridge.SS_KBE_FLAG_NON_NORMALIZED;
        sink.sendKeyEvent(translated, direction, modifier, flags);
    }

    private byte computeEffectiveModifiers(int targetKeyCode) {
        byte mask = sink != null ? sink.getExternalModifierState() : 0;
        if (isKeyHeld(KeyEvent.KEYCODE_SHIFT_LEFT) || isKeyHeld(KeyEvent.KEYCODE_SHIFT_RIGHT)
                || targetKeyCode == KeyEvent.KEYCODE_PLUS) {
            mask |= KeyboardPacket.MODIFIER_SHIFT;
        }
        if (isKeyHeld(KeyEvent.KEYCODE_CTRL_LEFT) || isKeyHeld(KeyEvent.KEYCODE_CTRL_RIGHT)) {
            mask |= KeyboardPacket.MODIFIER_CTRL;
        }
        if (isKeyHeld(KeyEvent.KEYCODE_ALT_LEFT) || isKeyHeld(KeyEvent.KEYCODE_ALT_RIGHT)) {
            mask |= KeyboardPacket.MODIFIER_ALT;
        }
        if (isKeyHeld(KeyEvent.KEYCODE_META_LEFT) || isKeyHeld(KeyEvent.KEYCODE_META_RIGHT)) {
            mask |= KeyboardPacket.MODIFIER_META;
        }
        return mask;
    }

    private boolean isKeyHeld(int keyCode) {
        Integer count = activeKeyRefCounts.get(keyCode);
        return count != null && count > 0;
    }

    private static boolean isModifierKey(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_SHIFT_LEFT
                || keyCode == KeyEvent.KEYCODE_SHIFT_RIGHT
                || keyCode == KeyEvent.KEYCODE_CTRL_LEFT
                || keyCode == KeyEvent.KEYCODE_CTRL_RIGHT
                || keyCode == KeyEvent.KEYCODE_ALT_LEFT
                || keyCode == KeyEvent.KEYCODE_ALT_RIGHT
                || keyCode == KeyEvent.KEYCODE_META_LEFT
                || keyCode == KeyEvent.KEYCODE_META_RIGHT;
    }
}
