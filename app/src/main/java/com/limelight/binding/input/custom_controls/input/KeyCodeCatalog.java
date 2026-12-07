package com.limelight.binding.input.custom_controls.input;

import android.view.KeyEvent;

import com.limelight.binding.input.custom_controls.model.ControlAction;
import com.limelight.nvstream.input.MouseButtonPacket;

import java.util.ArrayList;
import java.util.List;

/**
 * Registry of all keyboard, mouse, and system actions supported by Moonlight's KeyboardTranslator
 * and NvConnection mouse/system APIs.
 */
public final class KeyCodeCatalog {
    public enum Category {
        COMMON("Common & Letters"),
        MODIFIERS_FUNCTION("Modifiers & F1-F12"),
        NUMBERS_SYMBOLS("Numbers, Symbols & Numpad"),
        NAVIGATION("Navigation & Editing"),
        MOUSE("Mouse & Scroll"),
        SYSTEM("System Shortcuts");

        public final String displayName;

        Category(String displayName) {
            this.displayName = displayName;
        }
    }

    public static class Entry {
        public final Category category;
        public final String displayName;
        public final String shortLabel;
        public final ControlAction action;

        public Entry(Category category, String displayName, String shortLabel, ControlAction action) {
            this.category = category;
            this.displayName = displayName;
            this.shortLabel = shortLabel;
            this.action = action;
        }
    }

    private static final List<Entry> ALL_ENTRIES = new ArrayList<>();

    static {
        // Common gaming & editing keys
        addKey(Category.COMMON, "Space", "Space", KeyEvent.KEYCODE_SPACE);
        addKey(Category.COMMON, "Escape (Esc)", "Esc", KeyEvent.KEYCODE_ESCAPE);
        addKey(Category.COMMON, "Enter / Return", "Enter", KeyEvent.KEYCODE_ENTER);
        addKey(Category.COMMON, "Tab", "Tab", KeyEvent.KEYCODE_TAB);
        addKey(Category.COMMON, "Backspace", "Bksp", KeyEvent.KEYCODE_DEL);

        for (char c = 'A'; c <= 'Z'; c++) {
            int keyCode = KeyEvent.KEYCODE_A + (c - 'A');
            String label = String.valueOf(c);
            addKey(Category.COMMON, "Key " + label, label, keyCode);
        }

        // Modifiers & Function keys
        addKey(Category.MODIFIERS_FUNCTION, "Left Shift", "LShift", KeyEvent.KEYCODE_SHIFT_LEFT);
        addKey(Category.MODIFIERS_FUNCTION, "Right Shift", "RShift", KeyEvent.KEYCODE_SHIFT_RIGHT);
        addKey(Category.MODIFIERS_FUNCTION, "Left Ctrl", "LCtrl", KeyEvent.KEYCODE_CTRL_LEFT);
        addKey(Category.MODIFIERS_FUNCTION, "Right Ctrl", "RCtrl", KeyEvent.KEYCODE_CTRL_RIGHT);
        addKey(Category.MODIFIERS_FUNCTION, "Left Alt", "LAlt", KeyEvent.KEYCODE_ALT_LEFT);
        addKey(Category.MODIFIERS_FUNCTION, "Right Alt", "RAlt", KeyEvent.KEYCODE_ALT_RIGHT);
        addKey(Category.MODIFIERS_FUNCTION, "Left Windows / Meta", "Win", KeyEvent.KEYCODE_META_LEFT);
        addKey(Category.MODIFIERS_FUNCTION, "Right Windows / Meta", "RWin", KeyEvent.KEYCODE_META_RIGHT);
        addKey(Category.MODIFIERS_FUNCTION, "Caps Lock", "Caps", KeyEvent.KEYCODE_CAPS_LOCK);

        for (int i = 1; i <= 12; i++) {
            int keyCode = KeyEvent.KEYCODE_F1 + (i - 1);
            String label = "F" + i;
            addKey(Category.MODIFIERS_FUNCTION, label, label, keyCode);
        }

        // Numbers, Symbols & Numpad
        for (int i = 0; i <= 9; i++) {
            int keyCode = KeyEvent.KEYCODE_0 + i;
            String label = String.valueOf(i);
            addKey(Category.NUMBERS_SYMBOLS, "Digit " + label, label, keyCode);
        }
        addKey(Category.NUMBERS_SYMBOLS, "Grave / Tilde (` ~)", "`", KeyEvent.KEYCODE_GRAVE);
        addKey(Category.NUMBERS_SYMBOLS, "Minus (- _)", "-", KeyEvent.KEYCODE_MINUS);
        addKey(Category.NUMBERS_SYMBOLS, "Equals (= +)", "=", KeyEvent.KEYCODE_EQUALS);
        addKey(Category.NUMBERS_SYMBOLS, "Left Bracket ([ {)", "[", KeyEvent.KEYCODE_LEFT_BRACKET);
        addKey(Category.NUMBERS_SYMBOLS, "Right Bracket (] })", "]", KeyEvent.KEYCODE_RIGHT_BRACKET);
        addKey(Category.NUMBERS_SYMBOLS, "Backslash (\\ |)", "\\", KeyEvent.KEYCODE_BACKSLASH);
        addKey(Category.NUMBERS_SYMBOLS, "Semicolon (; :)", ";", KeyEvent.KEYCODE_SEMICOLON);
        addKey(Category.NUMBERS_SYMBOLS, "Apostrophe (' \")", "'", KeyEvent.KEYCODE_APOSTROPHE);
        addKey(Category.NUMBERS_SYMBOLS, "Comma (, <)", ",", KeyEvent.KEYCODE_COMMA);
        addKey(Category.NUMBERS_SYMBOLS, "Period (. >)", ".", KeyEvent.KEYCODE_PERIOD);
        addKey(Category.NUMBERS_SYMBOLS, "Slash (/ ?)", "/", KeyEvent.KEYCODE_SLASH);

        for (int i = 0; i <= 9; i++) {
            int keyCode = KeyEvent.KEYCODE_NUMPAD_0 + i;
            addKey(Category.NUMBERS_SYMBOLS, "Numpad " + i, "Num" + i, keyCode);
        }
        addKey(Category.NUMBERS_SYMBOLS, "Numpad Divide (/)", "Num/", KeyEvent.KEYCODE_NUMPAD_DIVIDE);
        addKey(Category.NUMBERS_SYMBOLS, "Numpad Multiply (*)", "Num*", KeyEvent.KEYCODE_NUMPAD_MULTIPLY);
        addKey(Category.NUMBERS_SYMBOLS, "Numpad Subtract (-)", "Num-", KeyEvent.KEYCODE_NUMPAD_SUBTRACT);
        addKey(Category.NUMBERS_SYMBOLS, "Numpad Add (+)", "Num+", KeyEvent.KEYCODE_NUMPAD_ADD);
        addKey(Category.NUMBERS_SYMBOLS, "Numpad Dot (.)", "Num.", KeyEvent.KEYCODE_NUMPAD_DOT);
        addKey(Category.NUMBERS_SYMBOLS, "Num Lock", "NumLk", KeyEvent.KEYCODE_NUM_LOCK);

        // Navigation & Editing
        addKey(Category.NAVIGATION, "Arrow Up", "Up", KeyEvent.KEYCODE_DPAD_UP);
        addKey(Category.NAVIGATION, "Arrow Down", "Down", KeyEvent.KEYCODE_DPAD_DOWN);
        addKey(Category.NAVIGATION, "Arrow Left", "Left", KeyEvent.KEYCODE_DPAD_LEFT);
        addKey(Category.NAVIGATION, "Arrow Right", "Right", KeyEvent.KEYCODE_DPAD_RIGHT);
        addKey(Category.NAVIGATION, "Insert", "Ins", KeyEvent.KEYCODE_INSERT);
        addKey(Category.NAVIGATION, "Delete (Forward Del)", "Del", KeyEvent.KEYCODE_FORWARD_DEL);
        addKey(Category.NAVIGATION, "Home", "Home", KeyEvent.KEYCODE_MOVE_HOME);
        addKey(Category.NAVIGATION, "End", "End", KeyEvent.KEYCODE_MOVE_END);
        addKey(Category.NAVIGATION, "Page Up", "PgUp", KeyEvent.KEYCODE_PAGE_UP);
        addKey(Category.NAVIGATION, "Page Down", "PgDn", KeyEvent.KEYCODE_PAGE_DOWN);
        addKey(Category.NAVIGATION, "Print Screen", "PrtSc", KeyEvent.KEYCODE_SYSRQ);
        addKey(Category.NAVIGATION, "Scroll Lock", "ScrLk", KeyEvent.KEYCODE_SCROLL_LOCK);
        addKey(Category.NAVIGATION, "Pause / Break", "Pause", KeyEvent.KEYCODE_BREAK);
        addKey(Category.NAVIGATION, "Context Menu", "Menu", KeyEvent.KEYCODE_MENU);

        // Mouse & Scroll
        ALL_ENTRIES.add(new Entry(Category.MOUSE, "Mouse Left Click", "LMB",
                ControlAction.mouseButton(MouseButtonPacket.BUTTON_LEFT)));
        ALL_ENTRIES.add(new Entry(Category.MOUSE, "Mouse Right Click", "RMB",
                ControlAction.mouseButton(MouseButtonPacket.BUTTON_RIGHT)));
        ALL_ENTRIES.add(new Entry(Category.MOUSE, "Mouse Middle Click", "MMB",
                ControlAction.mouseButton(MouseButtonPacket.BUTTON_MIDDLE)));
        ALL_ENTRIES.add(new Entry(Category.MOUSE, "Mouse Side Button 4 (X1)", "MB4",
                ControlAction.mouseButton(MouseButtonPacket.BUTTON_X1)));
        ALL_ENTRIES.add(new Entry(Category.MOUSE, "Mouse Side Button 5 (X2)", "MB5",
                ControlAction.mouseButton(MouseButtonPacket.BUTTON_X2)));
        ALL_ENTRIES.add(new Entry(Category.MOUSE, "Mouse Scroll Up", "Scr+",
                ControlAction.mouseScroll(1)));
        ALL_ENTRIES.add(new Entry(Category.MOUSE, "Mouse Scroll Down", "Scr-",
                ControlAction.mouseScroll(-1)));

        // System Actions
        ALL_ENTRIES.add(new Entry(Category.SYSTEM, "Toggle Android Keyboard (IME)", "IME",
                ControlAction.system(ControlAction.SystemAction.TOGGLE_IME)));
        ALL_ENTRIES.add(new Entry(Category.SYSTEM, "Toggle Trackpad / Direct Mouse", "Mouse",
                ControlAction.system(ControlAction.SystemAction.TOGGLE_MOUSE_MODE)));
        ALL_ENTRIES.add(new Entry(Category.SYSTEM, "Hide / Show Custom Overlay", "Hide",
                ControlAction.system(ControlAction.SystemAction.TOGGLE_OVERLAY)));
        ALL_ENTRIES.add(new Entry(Category.SYSTEM, "Open Quick Menu", "Menu",
                ControlAction.system(ControlAction.SystemAction.OPEN_QUICK_MENU)));
    }

    private KeyCodeCatalog() {
    }

    private static void addKey(Category category, String displayName, String shortLabel, int keyCode) {
        ALL_ENTRIES.add(new Entry(category, displayName, shortLabel, ControlAction.key(keyCode)));
    }

    public static List<Entry> getAllEntries() {
        return ALL_ENTRIES;
    }

    public static List<Entry> getEntries(Category category, String query) {
        String lower = query == null ? "" : query.trim().toLowerCase();
        List<Entry> filtered = new ArrayList<>();
        for (Entry entry : ALL_ENTRIES) {
            if (category != null && entry.category != category) {
                continue;
            }
            if (!lower.isEmpty()
                    && !entry.displayName.toLowerCase().contains(lower)
                    && !entry.shortLabel.toLowerCase().contains(lower)) {
                continue;
            }
            filtered.add(entry);
        }
        return filtered;
    }

    public static List<Entry> getKeyboardOnlyEntries(String query) {
        String lower = query == null ? "" : query.trim().toLowerCase();
        List<Entry> filtered = new ArrayList<>();
        for (Entry entry : ALL_ENTRIES) {
            if (entry.action.actionType != com.limelight.binding.input.custom_controls.model.ControlActionType.KEY) {
                continue;
            }
            if (!lower.isEmpty()
                    && !entry.displayName.toLowerCase().contains(lower)
                    && !entry.shortLabel.toLowerCase().contains(lower)) {
                continue;
            }
            filtered.add(entry);
        }
        return filtered;
    }

    public static String describeKeyCode(int keyCode) {
        if (keyCode == KeyEvent.KEYCODE_UNKNOWN) {
            return "Unassigned";
        }
        for (Entry entry : ALL_ENTRIES) {
            if (entry.action.actionType == com.limelight.binding.input.custom_controls.model.ControlActionType.KEY
                    && entry.action.keyCode == keyCode) {
                return entry.shortLabel;
            }
        }
        String raw = KeyEvent.keyCodeToString(keyCode);
        return raw.startsWith("KEYCODE_") ? raw.substring("KEYCODE_".length()) : raw;
    }

    public static String describeAction(ControlAction action) {
        if (action == null) {
            return "?";
        }
        switch (action.actionType) {
            case KEY:
                return describeKeyCode(action.keyCode);
            case MOUSE_BUTTON:
                if (action.mouseButton == MouseButtonPacket.BUTTON_LEFT) return "LMB";
                if (action.mouseButton == MouseButtonPacket.BUTTON_RIGHT) return "RMB";
                if (action.mouseButton == MouseButtonPacket.BUTTON_MIDDLE) return "MMB";
                if (action.mouseButton == MouseButtonPacket.BUTTON_X1) return "MB4";
                if (action.mouseButton == MouseButtonPacket.BUTTON_X2) return "MB5";
                return "Mouse " + action.mouseButton;
            case MOUSE_SCROLL:
                return action.scrollDelta >= 0 ? "Scroll+" : "Scroll-";
            case SYSTEM:
                if (action.systemAction == ControlAction.SystemAction.TOGGLE_IME) return "IME";
                if (action.systemAction == ControlAction.SystemAction.TOGGLE_MOUSE_MODE) return "MouseMode";
                if (action.systemAction == ControlAction.SystemAction.TOGGLE_OVERLAY) return "Overlay";
                if (action.systemAction == ControlAction.SystemAction.OPEN_QUICK_MENU) return "QuickMenu";
                return "System";
            default:
                return "?";
        }
    }

    public static String describeActions(List<ControlAction> actions) {
        if (actions == null || actions.isEmpty()) {
            return "None";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < actions.size(); i++) {
            if (i > 0) {
                sb.append(" + ");
            }
            sb.append(describeAction(actions.get(i)));
        }
        return sb.toString();
    }
}
