package dev.jason.gboardpatches.extension.arabicpc;

import android.content.Context;
import android.content.SharedPreferences;

public final class GboardArabicPcSettings {
    public static final String PREF_FILE = "gboard_arabic_pc_settings_v2";
    public static final String PREF_KEY_SPACEBAR_LANGUAGE_SWIPE =
            "pref_arabic_pc_spacebar_language_swipe";
    public static final String PREF_KEY_HIDE_GLOBE_KEY = "pref_arabic_pc_hide_globe_key";
    public static final String PREF_KEY_DIRECT_NUMPAD = "pref_arabic_pc_direct_numpad";
    public static final String PREF_KEY_NUMERAL_MODE = "pref_arabic_pc_numeral_mode";

    public static final String PREF_KEY_SHOW_LAM_ALEF = "pref_arabic_pc_show_lam_alef";
    public static final String PREF_KEY_SHOW_YEH_HAMZA = "pref_arabic_pc_show_yeh_hamza";
    public static final String PREF_KEY_SHOW_WAW_HAMZA = "pref_arabic_pc_show_waw_hamza";
    public static final String PREF_KEY_SHOW_HAMZA = "pref_arabic_pc_show_hamza";

    public static final String NUMERAL_MODE_SYSTEM = "system";
    public static final String NUMERAL_MODE_WESTERN = "western";
    public static final String NUMERAL_MODE_EASTERN = "eastern";

    // General enhancements are OFF by default and apply to any layout when enabled.
    public static final boolean DEFAULT_SPACEBAR_LANGUAGE_SWIPE = false;
    public static final boolean DEFAULT_HIDE_GLOBE_KEY = false;
    public static final boolean DEFAULT_DIRECT_NUMPAD = false;
    public static final String DEFAULT_NUMERAL_MODE = NUMERAL_MODE_SYSTEM;

    // Arabic PC layout Row-4 optional keys are ON by default in 'العربية PC' and individually toggleable.
    public static final boolean DEFAULT_SHOW_LAM_ALEF = true;
    public static final boolean DEFAULT_SHOW_YEH_HAMZA = true;
    public static final boolean DEFAULT_SHOW_WAW_HAMZA = true;
    public static final boolean DEFAULT_SHOW_HAMZA = true;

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
        editor = putBooleanIfMissing(editor, preferences, PREF_KEY_SPACEBAR_LANGUAGE_SWIPE,
                DEFAULT_SPACEBAR_LANGUAGE_SWIPE);
        editor = putBooleanIfMissing(editor, preferences, PREF_KEY_HIDE_GLOBE_KEY,
                DEFAULT_HIDE_GLOBE_KEY);
        editor = putBooleanIfMissing(editor, preferences, PREF_KEY_DIRECT_NUMPAD,
                DEFAULT_DIRECT_NUMPAD);
        editor = putStringIfMissing(editor, preferences, PREF_KEY_NUMERAL_MODE,
                DEFAULT_NUMERAL_MODE);
        editor = putBooleanIfMissing(editor, preferences, PREF_KEY_SHOW_LAM_ALEF,
                DEFAULT_SHOW_LAM_ALEF);
        editor = putBooleanIfMissing(editor, preferences, PREF_KEY_SHOW_YEH_HAMZA,
                DEFAULT_SHOW_YEH_HAMZA);
        editor = putBooleanIfMissing(editor, preferences, PREF_KEY_SHOW_WAW_HAMZA,
                DEFAULT_SHOW_WAW_HAMZA);
        editor = putBooleanIfMissing(editor, preferences, PREF_KEY_SHOW_HAMZA,
                DEFAULT_SHOW_HAMZA);
        if (editor != null) {
            editor.apply();
        }
    }

    public static boolean readSpacebarLanguageSwipe(SharedPreferences preferences) {
        return readBoolean(preferences, PREF_KEY_SPACEBAR_LANGUAGE_SWIPE,
                DEFAULT_SPACEBAR_LANGUAGE_SWIPE);
    }

    public static boolean readHideGlobeKey(Context context) {
        return !readNativeLanguageSwitchKeyPref(context);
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

    public static boolean readShowLamAlef(SharedPreferences preferences) {
        return readBoolean(preferences, PREF_KEY_SHOW_LAM_ALEF, DEFAULT_SHOW_LAM_ALEF);
    }

    public static boolean readShowYehHamza(SharedPreferences preferences) {
        return readBoolean(preferences, PREF_KEY_SHOW_YEH_HAMZA, DEFAULT_SHOW_YEH_HAMZA);
    }

    public static boolean readShowWawHamza(SharedPreferences preferences) {
        return readBoolean(preferences, PREF_KEY_SHOW_WAW_HAMZA, DEFAULT_SHOW_WAW_HAMZA);
    }

    public static boolean readShowHamza(SharedPreferences preferences) {
        return readBoolean(preferences, PREF_KEY_SHOW_HAMZA, DEFAULT_SHOW_HAMZA);
    }

    public static String normalizeNumeralMode(String value) {
        if (NUMERAL_MODE_WESTERN.equals(value)) {
            return NUMERAL_MODE_WESTERN;
        }
        if (NUMERAL_MODE_EASTERN.equals(value)) {
            return NUMERAL_MODE_EASTERN;
        }
        return NUMERAL_MODE_SYSTEM;
    }

    public static void writeSpacebarLanguageSwipe(Context context, boolean value) {
        writeBoolean(context, PREF_KEY_SPACEBAR_LANGUAGE_SWIPE, value);
    }

    public static void writeHideGlobeKey(Context context, boolean value) {
        writeBoolean(context, PREF_KEY_HIDE_GLOBE_KEY, value);
        syncNativeLanguageSwitchKeyPref(context, !value);
    }

    private static boolean readNativeLanguageSwitchKeyPref(Context context) {
        if (context == null) {
            return true;
        }
        try {
            Context appContext = context.getApplicationContext();
            Context target = appContext != null ? appContext : context;
            SharedPreferences defaultPrefs = target.getSharedPreferences(
                    target.getPackageName() + "_preferences", Context.MODE_PRIVATE);
            if (defaultPrefs != null) {
                return defaultPrefs.getBoolean("show_language_switch_key", true);
            }
        } catch (Throwable ignored) {
            // fall through
        }
        return true;
    }

    private static void syncNativeLanguageSwitchKeyPref(Context context, boolean showGlobeKey) {
        syncNativeBoolPref(context, "show_language_switch_key", showGlobeKey);
    }

    static void syncNativeBoolPref(Context context, String key, boolean value) {
        if (context == null || key == null) {
            return;
        }
        try {
            Context appContext = context.getApplicationContext();
            Context target = appContext != null ? appContext : context;
            // First try Gboard's live Preferences singleton (qvt.I(ctx).f(key, bool)) so listeners update immediately
            try {
                ClassLoader cl = target.getClassLoader();
                if (cl != null) {
                    Class<?> prefsClass = Class.forName("qvt", false, cl);
                    Object prefsInstance = prefsClass.getDeclaredMethod("I", Context.class)
                            .invoke(null, target);
                    if (prefsInstance != null) {
                        prefsClass.getDeclaredMethod("f", String.class, boolean.class)
                                .invoke(prefsInstance, key, value);
                        return;
                    }
                }
            } catch (Throwable ignored) {
                // fall back to direct SharedPreferences write
            }
            SharedPreferences defaultPrefs = target.getSharedPreferences(
                    target.getPackageName() + "_preferences", Context.MODE_PRIVATE);
            if (defaultPrefs != null) {
                defaultPrefs.edit().putBoolean(key, value).apply();
            }
        } catch (Throwable ignored) {
            // best effort
        }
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
        GboardArabicPcRuntime.refreshActiveKeyboardNow();
    }

    public static void writeShowLamAlef(Context context, boolean value) {
        writeBoolean(context, PREF_KEY_SHOW_LAM_ALEF, value);
    }

    public static void writeShowYehHamza(Context context, boolean value) {
        writeBoolean(context, PREF_KEY_SHOW_YEH_HAMZA, value);
    }

    public static void writeShowWawHamza(Context context, boolean value) {
        writeBoolean(context, PREF_KEY_SHOW_WAW_HAMZA, value);
    }

    public static void writeShowHamza(Context context, boolean value) {
        writeBoolean(context, PREF_KEY_SHOW_HAMZA, value);
    }

    public static void resetDefaults(Context context) {
        SharedPreferences preferences = preferences(context);
        if (preferences == null) {
            return;
        }
        preferences.edit()
                .putBoolean(PREF_KEY_SPACEBAR_LANGUAGE_SWIPE, DEFAULT_SPACEBAR_LANGUAGE_SWIPE)
                .putBoolean(PREF_KEY_HIDE_GLOBE_KEY, DEFAULT_HIDE_GLOBE_KEY)
                .putBoolean(PREF_KEY_DIRECT_NUMPAD, DEFAULT_DIRECT_NUMPAD)
                .putString(PREF_KEY_NUMERAL_MODE, DEFAULT_NUMERAL_MODE)
                .putBoolean(PREF_KEY_SHOW_LAM_ALEF, DEFAULT_SHOW_LAM_ALEF)
                .putBoolean(PREF_KEY_SHOW_YEH_HAMZA, DEFAULT_SHOW_YEH_HAMZA)
                .putBoolean(PREF_KEY_SHOW_WAW_HAMZA, DEFAULT_SHOW_WAW_HAMZA)
                .putBoolean(PREF_KEY_SHOW_HAMZA, DEFAULT_SHOW_HAMZA)
                .apply();
        syncNativeLanguageSwitchKeyPref(context, !DEFAULT_HIDE_GLOBE_KEY);
        GboardArabicPcRuntime.refreshActiveKeyboardNow();
    }

    public static SettingsSnapshot readSnapshot(Context context) {
        SharedPreferences preferences = preferences(context);
        ensureDefaults(preferences);
        return readSnapshot(context, preferences, 0L);
    }

    static SettingsSnapshot readSnapshot(Context context, SharedPreferences preferences,
            long loadedAtElapsedMs) {
        boolean hideGlobe = readHideGlobeKey(context);
        if (preferences == null) {
            return new SettingsSnapshot(
                    loadedAtElapsedMs,
                    DEFAULT_SPACEBAR_LANGUAGE_SWIPE,
                    hideGlobe,
                    DEFAULT_DIRECT_NUMPAD,
                    DEFAULT_NUMERAL_MODE,
                    DEFAULT_SHOW_LAM_ALEF,
                    DEFAULT_SHOW_YEH_HAMZA,
                    DEFAULT_SHOW_WAW_HAMZA,
                    DEFAULT_SHOW_HAMZA);
        }
        return new SettingsSnapshot(
                loadedAtElapsedMs,
                readSpacebarLanguageSwipe(preferences),
                hideGlobe,
                readDirectNumpad(preferences),
                readNumeralMode(preferences),
                readShowLamAlef(preferences),
                readShowYehHamza(preferences),
                readShowWawHamza(preferences),
                readShowHamza(preferences));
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
        GboardArabicPcRuntime.refreshActiveKeyboardNow();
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
        public final boolean spacebarLanguageSwipe;
        public final boolean hideGlobeKey;
        public final boolean directNumpad;
        public final String numeralMode;
        public final boolean showLamAlef;
        public final boolean showYehHamza;
        public final boolean showWawHamza;
        public final boolean showHamza;

        public SettingsSnapshot(
                long loadedAtElapsedMs,
                boolean spacebarLanguageSwipe,
                boolean hideGlobeKey,
                boolean directNumpad,
                String numeralMode,
                boolean showLamAlef,
                boolean showYehHamza,
                boolean showWawHamza,
                boolean showHamza) {
            this.loadedAtElapsedMs = loadedAtElapsedMs;
            this.spacebarLanguageSwipe = spacebarLanguageSwipe;
            this.hideGlobeKey = hideGlobeKey;
            this.directNumpad = directNumpad;
            this.numeralMode = normalizeNumeralMode(numeralMode);
            this.showLamAlef = showLamAlef;
            this.showYehHamza = showYehHamza;
            this.showWawHamza = showWawHamza;
            this.showHamza = showHamza;
        }
    }
}
