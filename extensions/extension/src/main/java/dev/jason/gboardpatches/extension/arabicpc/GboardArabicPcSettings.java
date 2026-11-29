package dev.jason.gboardpatches.extension.arabicpc;

import android.content.Context;
import android.content.SharedPreferences;

public final class GboardArabicPcSettings {
    public static final String PREF_FILE = "gboard_arabic_pc_settings";
    public static final String PREF_KEY_ENABLED = "pref_arabic_pc_enabled";
    public static final String PREF_KEY_PC_LAYOUT = "pref_arabic_pc_layout_enabled";
    public static final String PREF_KEY_SPACEBAR_LANGUAGE_SWIPE =
            "pref_arabic_pc_spacebar_language_swipe";
    public static final String PREF_KEY_HIDE_GLOBE_KEY = "pref_arabic_pc_hide_globe_key";
    public static final String PREF_KEY_DIRECT_NUMPAD = "pref_arabic_pc_direct_numpad";
    public static final String PREF_KEY_NUMERAL_MODE = "pref_arabic_pc_numeral_mode";

    public static final String NUMERAL_MODE_WESTERN = "western";
    public static final String NUMERAL_MODE_EASTERN = "eastern";
    public static final String NUMERAL_MODE_SYSTEM = "system";

    public static final boolean DEFAULT_ENABLED = true;
    public static final boolean DEFAULT_PC_LAYOUT = true;
    public static final boolean DEFAULT_SPACEBAR_LANGUAGE_SWIPE = true;
    public static final boolean DEFAULT_HIDE_GLOBE_KEY = true;
    public static final boolean DEFAULT_DIRECT_NUMPAD = true;
    public static final String DEFAULT_NUMERAL_MODE = NUMERAL_MODE_WESTERN;

    private GboardArabicPcSettings() {
    }

    public static SharedPreferences preferences(Context context) {
        Context applicationContext = context == null ? null : context.getApplicationContext();
        Context lookupContext = applicationContext != null ? applicationContext : context;
        if (lookupContext == null) {
            return null;
        }
        return lookupContext.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE);
    }

    public static void ensureDefaults(Context context) {
        if (context == null) {
            return;
        }
        ensureDefaults(preferences(context));
    }

    public static void ensureDefaults(SharedPreferences preferences) {
        if (preferences == null) {
            return;
        }
        SharedPreferences.Editor editor = null;
        editor = putBooleanIfMissing(editor, preferences, PREF_KEY_ENABLED, DEFAULT_ENABLED);
        editor = putBooleanIfMissing(editor, preferences, PREF_KEY_PC_LAYOUT, DEFAULT_PC_LAYOUT);
        editor = putBooleanIfMissing(editor, preferences, PREF_KEY_SPACEBAR_LANGUAGE_SWIPE,
                DEFAULT_SPACEBAR_LANGUAGE_SWIPE);
        editor = putBooleanIfMissing(editor, preferences, PREF_KEY_HIDE_GLOBE_KEY,
                DEFAULT_HIDE_GLOBE_KEY);
        editor = putBooleanIfMissing(editor, preferences, PREF_KEY_DIRECT_NUMPAD,
                DEFAULT_DIRECT_NUMPAD);
        editor = putStringIfMissing(editor, preferences, PREF_KEY_NUMERAL_MODE,
                DEFAULT_NUMERAL_MODE);
        if (editor != null) {
            editor.apply();
        }
    }

    public static boolean readEnabled(SharedPreferences preferences) {
        return readBoolean(preferences, PREF_KEY_ENABLED, DEFAULT_ENABLED);
    }

    public static boolean readPcLayout(SharedPreferences preferences) {
        return readBoolean(preferences, PREF_KEY_PC_LAYOUT, DEFAULT_PC_LAYOUT);
    }

    public static boolean readSpacebarLanguageSwipe(SharedPreferences preferences) {
        return readBoolean(preferences, PREF_KEY_SPACEBAR_LANGUAGE_SWIPE,
                DEFAULT_SPACEBAR_LANGUAGE_SWIPE);
    }

    public static boolean readHideGlobeKey(SharedPreferences preferences) {
        return readBoolean(preferences, PREF_KEY_HIDE_GLOBE_KEY, DEFAULT_HIDE_GLOBE_KEY);
    }

    public static boolean readDirectNumpad(SharedPreferences preferences) {
        return readBoolean(preferences, PREF_KEY_DIRECT_NUMPAD, DEFAULT_DIRECT_NUMPAD);
    }

    public static String readNumeralMode(SharedPreferences preferences) {
        if (preferences == null) {
            return DEFAULT_NUMERAL_MODE;
        }
        try {
            return normalizeNumeralMode(
                    preferences.getString(PREF_KEY_NUMERAL_MODE, DEFAULT_NUMERAL_MODE));
        } catch (ClassCastException ignored) {
            return DEFAULT_NUMERAL_MODE;
        }
    }

    public static String normalizeNumeralMode(String value) {
        if (NUMERAL_MODE_EASTERN.equals(value)) {
            return NUMERAL_MODE_EASTERN;
        }
        if (NUMERAL_MODE_SYSTEM.equals(value)) {
            return NUMERAL_MODE_SYSTEM;
        }
        return NUMERAL_MODE_WESTERN;
    }

    public static void writeEnabled(Context context, boolean value) {
        writeBoolean(context, PREF_KEY_ENABLED, value);
    }

    public static void writePcLayout(Context context, boolean value) {
        writeBoolean(context, PREF_KEY_PC_LAYOUT, value);
    }

    public static void writeSpacebarLanguageSwipe(Context context, boolean value) {
        writeBoolean(context, PREF_KEY_SPACEBAR_LANGUAGE_SWIPE, value);
    }

    public static void writeHideGlobeKey(Context context, boolean value) {
        writeBoolean(context, PREF_KEY_HIDE_GLOBE_KEY, value);
    }

    public static void writeDirectNumpad(Context context, boolean value) {
        writeBoolean(context, PREF_KEY_DIRECT_NUMPAD, value);
    }

    public static void writeNumeralMode(Context context, String value) {
        SharedPreferences preferences = preferences(context);
        if (preferences == null) {
            return;
        }
        preferences.edit()
                .putString(PREF_KEY_NUMERAL_MODE, normalizeNumeralMode(value))
                .apply();
        GboardArabicPcRuntime.invalidateSettingsCache();
    }

    public static void resetDefaults(Context context) {
        SharedPreferences preferences = preferences(context);
        if (preferences == null) {
            return;
        }
        preferences.edit()
                .putBoolean(PREF_KEY_ENABLED, DEFAULT_ENABLED)
                .putBoolean(PREF_KEY_PC_LAYOUT, DEFAULT_PC_LAYOUT)
                .putBoolean(PREF_KEY_SPACEBAR_LANGUAGE_SWIPE, DEFAULT_SPACEBAR_LANGUAGE_SWIPE)
                .putBoolean(PREF_KEY_HIDE_GLOBE_KEY, DEFAULT_HIDE_GLOBE_KEY)
                .putBoolean(PREF_KEY_DIRECT_NUMPAD, DEFAULT_DIRECT_NUMPAD)
                .putString(PREF_KEY_NUMERAL_MODE, DEFAULT_NUMERAL_MODE)
                .apply();
        GboardArabicPcRuntime.invalidateSettingsCache();
    }

    public static SettingsSnapshot readSnapshot(Context context) {
        SharedPreferences preferences = preferences(context);
        ensureDefaults(preferences);
        return readSnapshot(preferences, 0L);
    }

    static SettingsSnapshot readSnapshot(SharedPreferences preferences, long loadedAtElapsedMs) {
        if (preferences == null) {
            return new SettingsSnapshot(
                    loadedAtElapsedMs,
                    DEFAULT_ENABLED,
                    DEFAULT_PC_LAYOUT,
                    DEFAULT_SPACEBAR_LANGUAGE_SWIPE,
                    DEFAULT_HIDE_GLOBE_KEY,
                    DEFAULT_DIRECT_NUMPAD,
                    DEFAULT_NUMERAL_MODE);
        }
        return new SettingsSnapshot(
                loadedAtElapsedMs,
                readEnabled(preferences),
                readPcLayout(preferences),
                readSpacebarLanguageSwipe(preferences),
                readHideGlobeKey(preferences),
                readDirectNumpad(preferences),
                readNumeralMode(preferences));
    }

    private static boolean readBoolean(SharedPreferences preferences, String key,
            boolean defaultValue) {
        if (preferences == null) {
            return defaultValue;
        }
        try {
            return preferences.getBoolean(key, defaultValue);
        } catch (ClassCastException ignored) {
            return defaultValue;
        }
    }

    private static void writeBoolean(Context context, String key, boolean value) {
        SharedPreferences preferences = preferences(context);
        if (preferences == null) {
            return;
        }
        preferences.edit().putBoolean(key, value).apply();
        GboardArabicPcRuntime.invalidateSettingsCache();
    }

    private static SharedPreferences.Editor putBooleanIfMissing(SharedPreferences.Editor editor,
            SharedPreferences preferences, String key, boolean value) {
        if (preferences.contains(key)) {
            return editor;
        }
        SharedPreferences.Editor target = editor != null ? editor : preferences.edit();
        target.putBoolean(key, value);
        return target;
    }

    private static SharedPreferences.Editor putStringIfMissing(SharedPreferences.Editor editor,
            SharedPreferences preferences, String key, String value) {
        if (preferences.contains(key)) {
            return editor;
        }
        SharedPreferences.Editor target = editor != null ? editor : preferences.edit();
        target.putString(key, value);
        return target;
    }

    public static final class SettingsSnapshot {
        public final long loadedAtElapsedMs;
        public final boolean enabled;
        public final boolean pcLayout;
        public final boolean spacebarLanguageSwipe;
        public final boolean hideGlobeKey;
        public final boolean directNumpad;
        public final String numeralMode;

        public SettingsSnapshot(
                long loadedAtElapsedMs,
                boolean enabled,
                boolean pcLayout,
                boolean spacebarLanguageSwipe,
                boolean hideGlobeKey,
                boolean directNumpad,
                String numeralMode) {
            this.loadedAtElapsedMs = loadedAtElapsedMs;
            this.enabled = enabled;
            this.pcLayout = pcLayout;
            this.spacebarLanguageSwipe = spacebarLanguageSwipe;
            this.hideGlobeKey = hideGlobeKey;
            this.directNumpad = directNumpad;
            this.numeralMode = normalizeNumeralMode(numeralMode);
        }
    }
}
