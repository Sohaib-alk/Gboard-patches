package dev.jason.gboardpatches.extension.arabicpc;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.InputMethodSubtype;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowSwipeRuntime;

@SuppressWarnings("unused")
public final class GboardArabicPcRuntime {
    private static final String TAG = "GboardArabicPc";
    private static final long SETTINGS_CACHE_WINDOW_MS = 250L;
    private static final long INJECTED_LONG_PRESS_MS = 420L;
    private static final float SPACEBAR_SWIPE_THRESHOLD_DP = 24f;

    private static final String SOFT_KEY_VIEW_CLASS =
            "com.google.android.libraries.inputmethod.widgets.SoftKeyView";
    private static final String SOFT_KEYBOARD_VIEW_CLASS =
            "com.google.android.libraries.inputmethod.widgets.SoftKeyboardView";

    private static final String VIEW_NAME_SWITCH_TO_NEXT_LANGUAGE =
            "key_pos_switch_to_next_language";
    private static final String VIEW_NAME_SWITCH_TO_SYMBOL = "key_pos_switch_to_symbol";
    private static final String VIEW_NAME_QWERTY_GLOBE = "key_pos_qwerty_globe";
    private static final String VIEW_NAME_SPACE = "key_pos_space";
    private static final String VIEW_NAME_DEL = "key_pos_del";

    private static final String TAG_INJECTED_THAL = "gboard-patches:arabic-pc-key-thal";
    private static final String TAG_INJECTED_DAL = "gboard-patches:arabic-pc-key-dal";
    private static final String TAG_INJECTED_YEH_HAMZA = "gboard-patches:arabic-pc-key-yeh-hamza";
    private static final String TAG_INJECTED_LAM_ALEF = "gboard-patches:arabic-pc-key-lam-alef";
    private static final String[] ALL_INJECTED_TAGS = new String[] {
            TAG_INJECTED_THAL,
            TAG_INJECTED_DAL,
            TAG_INJECTED_YEH_HAMZA,
            TAG_INJECTED_LAM_ALEF
    };
    private static final String TAG_SPACE_ARROW_LEFT = "gboard-patches:arabic-pc-space-arrow-left";
    private static final String TAG_SPACE_ARROW_RIGHT = "gboard-patches:arabic-pc-space-arrow-right";

    private static final Object SETTINGS_LOCK = new Object();
    private static volatile GboardArabicPcSettings.SettingsSnapshot cachedSettingsSnapshot;

    private static final Map<View, SavedViewState> HIDDEN_VIEWS = new WeakHashMap<>();
    private static final Map<View, InjectedKeySpec> INJECTED_SPECS = new WeakHashMap<>();
    private static final Map<Object, Object> ORIGINAL_METADATA_BY_PATCHED =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile WeakReference<InputMethodService> activeImeRef =
            new WeakReference<>(null);
    private static volatile WeakReference<ViewGroup> activeKeyboardRootRef =
            new WeakReference<>(null);
    private static final AtomicBoolean NUMBER_ROW_PREF_ENSURED = new AtomicBoolean(false);
    private static boolean rebindingInProgress;

    // Active touch tracking state (main UI thread only)
    private static View activeInjectedKey;
    private static long injectedDownTimeMs;
    private static boolean spaceTracking;
    private static boolean spaceSwiped;
    private static float spaceDownX;
    private static float spaceDownY;
    private static boolean dispatchingSyntheticCancel;
    private static boolean directNumpadTouchActive;
    private static volatile boolean switchKeyboardUsesStringPayload;

    private GboardArabicPcRuntime() {
    }

    static void noteSwitchKeyboardPayloadType(boolean usesString) {
        switchKeyboardUsesStringPayload = usesString;
    }

    public static void invalidateSettingsCache() {
        cachedSettingsSnapshot = null;
    }

    public static void refreshActiveKeyboardNow() {
        invalidateSettingsCache();
        ViewGroup root = activeKeyboardRootRef.get();
        if (root != null) {
            root.post(() -> refreshKeyboardRoot(root));
        }
    }

    public static void onInputViewStarted(Object receiver) {
        if (receiver instanceof InputMethodService ime) {
            activeImeRef = new WeakReference<>(ime);
        }
        invalidateSettingsCache();
        ViewGroup root = activeKeyboardRootRef.get();
        if (root != null) {
            root.post(() -> refreshKeyboardRoot(root));
        }
    }

    private static void refreshKeyboardRoot(ViewGroup root) {
        if (root == null || rebindingInProgress) {
            return;
        }
        rebindingInProgress = true;
        try {
            ClassLoader cl = root.getClass().getClassLoader();
            if (cl == null) {
                return;
            }
            GboardArabicPcRuntimeSupport.ReflectionHandles handles =
                    GboardArabicPcRuntimeSupport.reflectionHandles(cl);
            List<View> softKeys = new ArrayList<>();
            collectAllSoftKeyViews(root, softKeys);
            for (View softKey : softKeys) {
                Object bound = handles.softKeyMetadataField.get(softKey);
                if (bound == null) {
                    continue;
                }
                Object original = ORIGINAL_METADATA_BY_PATCHED.get(bound);
                if (original == null) {
                    original = bound;
                }
                handles.rebindSoftKeyView(softKey, original);
            }
        } catch (Throwable throwable) {
            Log.w(TAG, "refreshKeyboardRoot failed", throwable);
        } finally {
            rebindingInProgress = false;
        }
    }

    private static void collectAllSoftKeyViews(ViewGroup parent, List<View> out) {
        int count = parent.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = parent.getChildAt(i);
            if (isSoftKeyView(child)) {
                out.add(child);
            } else if (child instanceof ViewGroup sub) {
                collectAllSoftKeyViews(sub, out);
            }
        }
    }

    public static void onInputViewEnded() {
        activeImeRef.clear();
        resetTouchState();
    }

    public static boolean interceptKeyboardTouch(View keyboardView, MotionEvent event) {
        if (keyboardView == null || event == null || dispatchingSyntheticCancel) {
            return false;
        }
        try {
            GboardArabicPcSettings.SettingsSnapshot settings = settingsSnapshot(keyboardView);
            int action = event.getActionMasked();

            // 1. Intercept touches on visible injected keys (only visible on 'العربية PC' layout)
            if (action == MotionEvent.ACTION_DOWN) {
                View hit = findHitInjectedKey(keyboardView, event);
                if (hit != null) {
                    activeInjectedKey = hit;
                    injectedDownTimeMs = event.getEventTime();
                    hit.setPressed(true);
                    hit.setAlpha(0.75f);
                    return true;
                }
            } else if (activeInjectedKey != null) {
                View target = activeInjectedKey;
                if (action == MotionEvent.ACTION_MOVE) {
                    boolean stillInside = isPointInsideView(keyboardView, target,
                            event.getX(), event.getY());
                    target.setPressed(stillInside);
                    target.setAlpha(stillInside ? 0.75f : 1f);
                    return true;
                }
                if (action == MotionEvent.ACTION_UP) {
                    target.setPressed(false);
                    target.setAlpha(1f);
                    activeInjectedKey = null;
                    boolean inside = isPointInsideView(keyboardView, target,
                            event.getX(), event.getY());
                    if (inside) {
                        InjectedKeySpec spec = INJECTED_SPECS.get(target);
                        if (spec != null) {
                            boolean longPress = (event.getEventTime() - injectedDownTimeMs)
                                    >= INJECTED_LONG_PRESS_MS
                                    && spec.longPressText != null
                                    && !spec.longPressText.isEmpty();
                            target.performHapticFeedback(longPress
                                    ? HapticFeedbackConstants.LONG_PRESS
                                    : HapticFeedbackConstants.KEYBOARD_TAP);
                            commitTextToActiveIme(longPress
                                    ? spec.longPressText
                                    : spec.primaryText);
                        }
                    }
                    return true;
                }
                if (action == MotionEvent.ACTION_CANCEL) {
                    target.setPressed(false);
                    target.setAlpha(1f);
                    activeInjectedKey = null;
                    return true;
                }
            }

            // 1.5. Optional: direct 3-row numpad from bottom-left ?123/؟٣٢١ (always opens 'digit',
            // never depends on Gboard's last-selected symbol/digit memory!)
            if (settings != null && settings.directNumpad) {
                if (action == MotionEvent.ACTION_DOWN) {
                    View switchKey = findHitAlphabetNumbersSwitchKey(keyboardView, event);
                    if (switchKey != null) {
                        directNumpadTouchActive = true;
                        keyboardView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        dispatchDirectDigitKeyboard(keyboardView);
                        return true;
                    }
                } else if (directNumpadTouchActive) {
                    if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                        directNumpadTouchActive = false;
                    }
                    return true;
                }
            }

            // 2. Optional: horizontal swipe on spacebar to switch language (works on ANY layout)
            if (settings != null && settings.spacebarLanguageSwipe) {
                if (action == MotionEvent.ACTION_DOWN) {
                    View spacebar = findSpacebarView(keyboardView);
                    if (spacebar != null && isPointInsideView(keyboardView, spacebar,
                            event.getX(), event.getY())) {
                        spaceTracking = true;
                        spaceSwiped = false;
                        spaceDownX = event.getX();
                        spaceDownY = event.getY();
                    } else {
                        spaceTracking = false;
                        spaceSwiped = false;
                    }
                    return false;
                }
                if (spaceTracking) {
                    if (action == MotionEvent.ACTION_MOVE && !spaceSwiped) {
                        float dx = event.getX() - spaceDownX;
                        float dy = event.getY() - spaceDownY;
                        float thresholdPx = TypedValue.applyDimension(
                                TypedValue.COMPLEX_UNIT_DIP,
                                SPACEBAR_SWIPE_THRESHOLD_DP,
                                keyboardView.getResources().getDisplayMetrics());
                        if (Math.abs(dx) >= thresholdPx
                                && Math.abs(dx) > Math.abs(dy) * 1.25f) {
                            spaceSwiped = true;
                            cancelGboardTouch(keyboardView, event);
                            keyboardView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                            dispatchLanguageSwitch(keyboardView);
                            return true;
                        }
                        return false;
                    }
                    if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                        boolean consumed = spaceSwiped;
                        spaceTracking = false;
                        spaceSwiped = false;
                        return consumed;
                    }
                    if (spaceSwiped) {
                        return true;
                    }
                }
            }
            return false;
        } catch (Throwable throwable) {
            Log.w(TAG, "interceptKeyboardTouch failed", throwable);
            resetTouchState();
            return false;
        }
    }

    public static Object beforeSoftKeyBound(Object softKeyView, Object metadata) {
        if (!(softKeyView instanceof View view) || metadata == null) {
            return metadata;
        }
        try {
            GboardArabicPcSettings.SettingsSnapshot settings = settingsSnapshot(view);
            if (settings == null) {
                return metadata;
            }
            ClassLoader classLoader = softKeyView.getClass().getClassLoader();
            if (classLoader == null) {
                return metadata;
            }
            GboardArabicPcRuntimeSupport.ReflectionHandles handles =
                    GboardArabicPcRuntimeSupport.reflectionHandles(classLoader);
            String viewEntryName = safeResourceEntryName(view);
            Object original = ORIGINAL_METADATA_BY_PATCHED.get(metadata);
            Object base = original != null ? original : metadata;
            Object current = base;

            if (settings.directNumpad) {
                String primaryLabel = handles.extractPrimaryLabel(current);
                if (!isNumpadToSymbolsSwitchLabel(primaryLabel) && isFirstChildInRow(view)) {
                    current = handles.rewriteSwitchKeyboardToDigit(current);
                }
            }

            if (!GboardArabicPcSettings.NUMERAL_MODE_SYSTEM.equals(settings.numeralMode)) {
                String pressPayload = handles.extractPressPayload(current);
                String converted = convertSingleDigit(pressPayload, settings.numeralMode);
                if (converted != null && !converted.equals(pressPayload)) {
                    current = handles.rewriteDigitMetadata(current, converted);
                }
            }

            if (current != null && current != base) {
                ORIGINAL_METADATA_BY_PATCHED.put(current, base);
                GboardTopRowSwipeRuntime.inheritPatchedMetadataForPatchInterop(base, current);
                return current;
            }
            return base;
        } catch (Throwable throwable) {
            Log.w(TAG, "beforeSoftKeyBound failed", throwable);
            return metadata;
        }
    }

    public static void afterSoftKeyBound(Object receiver) {
        if (!(receiver instanceof View softKeyView)) {
            return;
        }
        try {
            GboardArabicPcSettings.SettingsSnapshot settings = settingsSnapshot(softKeyView);
            String viewEntryName = safeResourceEntryName(softKeyView);
            ClassLoader classLoader = receiver.getClass().getClassLoader();
            GboardArabicPcRuntimeSupport.ReflectionHandles handles = classLoader == null
                    ? null
                    : GboardArabicPcRuntimeSupport.reflectionHandles(classLoader);

            // 1. Always keep spacebar visible; globe key visibility is handled natively via Gboard's
            //    own 'show_language_switch_key' preference (no manual View.GONE conflict!)
            if (VIEW_NAME_SPACE.equals(viewEntryName)) {
                restoreHiddenView(softKeyView);
                ensureSpacebarAndClustersVisible(softKeyView);
            }

            // 2. Optional: Spacebar swipe arrows (works on ANY layout)
            if (VIEW_NAME_SPACE.equals(viewEntryName)) {
                if (settings != null && settings.spacebarLanguageSwipe) {
                    ensureSpacebarArrows(softKeyView);
                } else {
                    removeSpacebarArrows(softKeyView);
                }
            }

            // 3. Dedicated 'العربية PC' layout ONLY (leaves stock Arabic layouts 100% untouched!)
            if (handles != null && settings != null) {
                applyArabicPcLayoutIfActive(softKeyView, handles, settings);
            }
        } catch (Throwable throwable) {
            Log.w(TAG, "afterSoftKeyBound failed", throwable);
        }
    }

    static boolean isNumpadToSymbolsSwitchLabel(String label) {
        if (label == null || label.isEmpty()) {
            return false;
        }
        for (int i = 0; i < label.length(); i++) {
            char ch = label.charAt(i);
            if (ch == '#' || ch == '!' || ch == '=' || ch == '<' || ch == '~' || ch == '\\') {
                return true;
            }
        }
        return false;
    }

    private static boolean isFirstChildInRow(View view) {
        if (view == null) {
            return false;
        }
        ViewParent parent = view.getParent();
        if (parent instanceof ViewGroup group) {
            return group.indexOfChild(view) == 0;
        }
        return true;
    }

    static String convertSingleDigit(String text, String numeralMode) {
        if (text == null || text.length() != 1) {
            return null;
        }
        char ch = text.charAt(0);
        int digitValue = -1;
        if (ch >= '0' && ch <= '9') {
            digitValue = ch - '0';
        } else if (ch >= '\u0660' && ch <= '\u0669') {
            digitValue = ch - '\u0660';
        } else {
            return null;
        }
        if (GboardArabicPcSettings.NUMERAL_MODE_WESTERN.equals(numeralMode)) {
            return String.valueOf((char) ('0' + digitValue));
        }
        if (GboardArabicPcSettings.NUMERAL_MODE_EASTERN.equals(numeralMode)) {
            return String.valueOf((char) ('\u0660' + digitValue));
        }
        return null;
    }

    private static void resetTouchState() {
        if (activeInjectedKey != null) {
            activeInjectedKey.setPressed(false);
            activeInjectedKey.setAlpha(1f);
            activeInjectedKey = null;
        }
        spaceTracking = false;
        spaceSwiped = false;
        directNumpadTouchActive = false;
    }

    private static View findHitAlphabetNumbersSwitchKey(View keyboardView, MotionEvent event) {
        if (!(keyboardView instanceof ViewGroup group)) {
            return null;
        }
        // Only intercept on alphabet keyboards (must have a spacebar in bottom row)
        View spacebar = findSpacebarView(keyboardView);
        if (spacebar == null) {
            return null;
        }
        View switchKey = findViewByEntryName(group, VIEW_NAME_SWITCH_TO_SYMBOL);
        if (switchKey == null || switchKey.getVisibility() != View.VISIBLE) {
            return null;
        }
        if (!isFirstChildInRow(switchKey)) {
            return null;
        }
        if (!isPointInsideView(keyboardView, switchKey, event.getX(), event.getY())) {
            return null;
        }
        // Exclude if label is a numpad/symbols label (#, !, =, <) or ABC/أبج return key
        try {
            ClassLoader cl = keyboardView.getClass().getClassLoader();
            if (cl != null) {
                GboardArabicPcRuntimeSupport.ReflectionHandles handles =
                        GboardArabicPcRuntimeSupport.reflectionHandles(cl);
                Object metadata = handles.softKeyMetadataField.get(switchKey);
                String label = handles.extractPrimaryLabel(metadata);
                if (isNumpadToSymbolsSwitchLabel(label) || isReturnToAlphabetLabel(label)) {
                    return null;
                }
            }
        } catch (Throwable ignored) {
            // proceed with hit
        }
        return switchKey;
    }

    private static boolean isReturnToAlphabetLabel(String label) {
        if (label == null || label.isEmpty()) {
            return false;
        }
        String trimmed = label.trim();
        return "ABC".equalsIgnoreCase(trimmed)
                || "أبج".equals(trimmed)
                || "ابج".equals(trimmed);
    }

    private static void dispatchDirectDigitKeyboard(View keyboardView) {
        InputMethodService ime = activeImeRef.get();
        if (ime == null) {
            return;
        }
        try {
            ClassLoader classLoader = keyboardView.getClass().getClassLoader();
            if (classLoader != null) {
                GboardArabicPcRuntimeSupport.ReflectionHandles handles =
                        GboardArabicPcRuntimeSupport.reflectionHandles(classLoader);
                if (!handles.dispatchSwitchToDigitKeyboard(ime, switchKeyboardUsesStringPayload)) {
                    handles.dispatchSwitchToDigitKeyboard(ime, !switchKeyboardUsesStringPayload);
                }
            }
        } catch (Throwable throwable) {
            Log.w(TAG, "Direct digit keyboard dispatch failed", throwable);
        }
    }

    private static void cancelGboardTouch(View keyboardView, MotionEvent source) {
        MotionEvent cancel = MotionEvent.obtain(source);
        cancel.setAction(MotionEvent.ACTION_CANCEL);
        dispatchingSyntheticCancel = true;
        try {
            keyboardView.dispatchTouchEvent(cancel);
        } finally {
            dispatchingSyntheticCancel = false;
            cancel.recycle();
        }
    }

    private static void dispatchLanguageSwitch(View keyboardView) {
        InputMethodService ime = activeImeRef.get();
        if (ime == null) {
            return;
        }
        try {
            ClassLoader classLoader = keyboardView.getClass().getClassLoader();
            if (classLoader != null) {
                GboardArabicPcRuntimeSupport.ReflectionHandles handles =
                        GboardArabicPcRuntimeSupport.reflectionHandles(classLoader);
                if (handles.dispatchSwitchToNextLanguage(ime)) {
                    return;
                }
            }
        } catch (Throwable throwable) {
            Log.w(TAG, "Native Gboard language switch dispatch failed, falling back", throwable);
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                ime.switchToNextInputMethod(false);
            }
        } catch (Throwable ignored) {
            // best effort
        }
    }

    private static View findHitInjectedKey(View keyboardView, MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        for (String tag : ALL_INJECTED_TAGS) {
            View candidate = keyboardView.findViewWithTag(tag);
            if (candidate != null && candidate.getVisibility() == View.VISIBLE
                    && isPointInsideView(keyboardView, candidate, x, y)) {
                return candidate;
            }
        }
        return null;
    }

    private static View findSpacebarView(View keyboardView) {
        if (!(keyboardView instanceof ViewGroup group)) {
            return null;
        }
        return findViewByEntryName(group, VIEW_NAME_SPACE);
    }

    private static View findViewByEntryName(ViewGroup parent, String targetEntryName) {
        int count = parent.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = parent.getChildAt(i);
            if (targetEntryName.equals(safeResourceEntryName(child))) {
                return child;
            }
            if (child instanceof ViewGroup sub) {
                View found = findViewByEntryName(sub, targetEntryName);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static boolean isPointInsideView(View root, View target, float rootX, float rootY) {
        if (target == null || target.getVisibility() != View.VISIBLE
                || target.getWidth() <= 0 || target.getHeight() <= 0) {
            return false;
        }
        int[] rootLoc = new int[2];
        int[] targetLoc = new int[2];
        root.getLocationInWindow(rootLoc);
        target.getLocationInWindow(targetLoc);
        float relX = rootX + rootLoc[0] - targetLoc[0];
        float relY = rootY + rootLoc[1] - targetLoc[1];
        return relX >= 0f && relX <= target.getWidth()
                && relY >= 0f && relY <= target.getHeight();
    }

    private static boolean isGlobeSoftKey(String viewEntryName) {
        return VIEW_NAME_SWITCH_TO_NEXT_LANGUAGE.equals(viewEntryName)
                || VIEW_NAME_QWERTY_GLOBE.equals(viewEntryName);
    }

    private static void hideGlobeViewSafely(View globeView) {
        if (globeView == null) {
            return;
        }
        synchronized (HIDDEN_VIEWS) {
            if (!HIDDEN_VIEWS.containsKey(globeView)) {
                float origWeight = -1f;
                int origWidth = globeView.getLayoutParams() != null
                        ? globeView.getLayoutParams().width : 0;
                if (globeView.getLayoutParams() instanceof LinearLayout.LayoutParams lp) {
                    origWeight = lp.weight;
                }
                HIDDEN_VIEWS.put(globeView, new SavedViewState(
                        globeView.getVisibility(), origWeight, origWidth));
            }
        }
        if (globeView.getVisibility() != View.GONE) {
            globeView.setVisibility(View.GONE);
            if (globeView.getParent() instanceof View parent) {
                parent.requestLayout();
            }
        }
    }

    private static void ensureSpacebarAndClustersVisible(View spacebarView) {
        if (spacebarView == null) {
            return;
        }
        if (spacebarView.getVisibility() != View.VISIBLE) {
            spacebarView.setVisibility(View.VISIBLE);
        }
        ViewParent p1 = spacebarView.getParent();
        if (p1 instanceof View v1 && v1.getVisibility() != View.VISIBLE) {
            v1.setVisibility(View.VISIBLE);
        }
        if (p1 != null) {
            ViewParent p2 = p1.getParent();
            if (p2 instanceof View v2 && v2.getVisibility() != View.VISIBLE) {
                v2.setVisibility(View.VISIBLE);
            }
        }
    }

    private static boolean isArabicPcLayoutActive(
            ViewGroup keyboardRoot,
            List<LinearLayout> keyRows,
            GboardArabicPcRuntimeSupport.ReflectionHandles handles) {
        if (!isArabicAlphabetKeyboard(keyRows, handles)) {
            return false;
        }
        InputMethodService ime = activeImeRef.get();
        if (ime != null) {
            if (handles.isActiveVariant(ime, "arabic_pc_custom")) {
                return true;
            }
            try {
                InputMethodManager imm = (InputMethodManager) ime.getSystemService(
                        Context.INPUT_METHOD_SERVICE);
                InputMethodSubtype subtype = imm != null
                        ? imm.getCurrentInputMethodSubtype() : null;
                if (subtype != null) {
                    String extra = subtype.getExtraValue();
                    if (extra != null && extra.contains("arabic_pc_custom")) {
                        return true;
                    }
                }
            } catch (Throwable ignored) {
                // fall through
            }
        }
        View spacebar = findSpacebarView(keyboardRoot);
        if (spacebar == null) {
            return false;
        }
        try {
            Object metadata = handles.softKeyMetadataField.get(spacebar);
            String primaryLabel = handles.extractPrimaryLabel(metadata);
            if (primaryLabel != null && primaryLabel.contains("PC")) {
                return true;
            }
        } catch (Throwable ignored) {
            // fall through
        }
        if (spacebar instanceof ViewGroup group) {
            TextView tv = findFirstNonTaggedTextView(group);
            if (tv != null && tv.getText() != null && tv.getText().toString().contains("PC")) {
                return true;
            }
        }
        return false;
    }

    private static void applyArabicPcLayoutIfActive(
            View softKeyView,
            GboardArabicPcRuntimeSupport.ReflectionHandles handles,
            GboardArabicPcSettings.SettingsSnapshot settings) throws Throwable {
        ViewGroup keyboardRoot = findEnclosingKeyboardView(softKeyView);
        if (keyboardRoot == null) {
            return;
        }
        activeKeyboardRootRef = new WeakReference<>(keyboardRoot);

        List<LinearLayout> keyRows = new ArrayList<>();
        collectKeyRows(keyboardRoot, keyRows);
        if (keyRows.isEmpty()) {
            return;
        }

        boolean isArabicPc = isArabicPcLayoutActive(keyboardRoot, keyRows, handles);
        if (!isArabicPc) {
            cleanupInjectedKeysInRoot(keyboardRoot);
            restoreHiddenAlphaKeysInRows(keyRows, handles);
            return;
        }

        ensureNumberRowEnabledOnce(softKeyView.getContext());

        LinearLayout numberRow = null;
        LinearLayout bottomAlphaRow = null;
        for (LinearLayout row : keyRows) {
            if (numberRow == null && isNumberRow(row, handles)) {
                numberRow = row;
            } else if (bottomAlphaRow == null && isBottomArabicAlphaRow(row, handles)) {
                bottomAlphaRow = row;
            }
        }

        if (numberRow != null) {
            ensurePinnedThalAndDalKeys(numberRow);
        }

        // Hide duplicate 'د' on Row 2 and duplicate 'ذ' on Row 4 when pinned on top number row
        for (LinearLayout row : keyRows) {
            if (row == numberRow) {
                continue;
            }
            boolean rowModified = false;
            int childCount = row.getChildCount();
            for (int i = 0; i < childCount; i++) {
                View child = row.getChildAt(i);
                if (!isSoftKeyView(child)) {
                    continue;
                }
                Object metadata = handles.softKeyMetadataField.get(child);
                String pressText = handles.extractPressPayload(metadata);
                if (pressText == null) {
                    pressText = handles.extractPrimaryLabel(metadata);
                }
                if ("د".equals(pressText) || "ذ".equals(pressText)) {
                    if (numberRow != null) {
                        hideViewAndCollapseWeight(child);
                        rowModified = true;
                    } else {
                        restoreHiddenView(child);
                        rowModified = true;
                    }
                }
            }
            if (rowModified) {
                normalizeRowWeightSum(row);
            }
        }

        // Row 4 in 'العربية PC': individually toggleable لا / ئ / ؤ / ء (all ON by default)
        if (bottomAlphaRow != null) {
            applyArabicPcRow4KeyToggles(bottomAlphaRow, handles, settings);
        }
    }

    private static void restoreHiddenAlphaKeysInRows(
            List<LinearLayout> keyRows,
            GboardArabicPcRuntimeSupport.ReflectionHandles handles) {
        for (LinearLayout row : keyRows) {
            boolean restoredAny = false;
            for (int i = 0; i < row.getChildCount(); i++) {
                View child = row.getChildAt(i);
                if (!isSoftKeyView(child)) {
                    continue;
                }
                synchronized (HIDDEN_VIEWS) {
                    if (!HIDDEN_VIEWS.containsKey(child)) {
                        continue;
                    }
                }
                restoreHiddenView(child);
                restoredAny = true;
            }
            if (restoredAny) {
                normalizeRowWeightSum(row);
            }
        }
    }

    private static void applyArabicPcRow4KeyToggles(
            LinearLayout row,
            GboardArabicPcRuntimeSupport.ReflectionHandles handles,
            GboardArabicPcSettings.SettingsSnapshot settings) throws Throwable {
        View sampleKey = findFirstRealSoftKeyChild(row);
        if (sampleKey == null) {
            return;
        }

        boolean hasStockYehHamza = false;
        boolean hasStockLamAlef = false;
        int rehIndex = -1;

        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            if (!isSoftKeyView(child)) {
                continue;
            }
            Object metadata = handles.softKeyMetadataField.get(child);
            String text = handles.extractPressPayload(metadata);
            if (text == null) {
                text = handles.extractPrimaryLabel(metadata);
            }
            if ("ئ".equals(text)) {
                hasStockYehHamza = true;
                if (settings.showYehHamza) {
                    restoreHiddenView(child);
                } else {
                    hideViewAndCollapseWeight(child);
                }
            } else if ("لا".equals(text)) {
                hasStockLamAlef = true;
                if (settings.showLamAlef) {
                    restoreHiddenView(child);
                } else {
                    hideViewAndCollapseWeight(child);
                }
            } else if ("ؤ".equals(text)) {
                if (settings.showWawHamza) {
                    restoreHiddenView(child);
                } else {
                    hideViewAndCollapseWeight(child);
                }
            } else if ("ء".equals(text)) {
                if (settings.showHamza) {
                    restoreHiddenView(child);
                } else {
                    hideViewAndCollapseWeight(child);
                }
            } else if ("ر".equals(text)) {
                rehIndex = i;
            }
        }

        // Inject or hide 'ئ' at far left (index 0)
        if (!hasStockYehHamza) {
            if (settings.showYehHamza) {
                ensureInjectedKeyInRow(row, sampleKey, 0, "ئ", "ي", TAG_INJECTED_YEH_HAMZA);
                if (rehIndex >= 0) {
                    rehIndex = findTextChildIndex(row, handles, "ر");
                }
            } else {
                hideInjectedKeyInRow(row, TAG_INJECTED_YEH_HAMZA);
            }
        }

        // Inject or hide 'لا' right after 'ر'
        if (!hasStockLamAlef) {
            if (settings.showLamAlef && rehIndex >= 0) {
                int insertIndex = Math.min(rehIndex + 1, row.getChildCount());
                ensureInjectedKeyInRow(row, sampleKey, insertIndex, "لا", "لأ",
                        TAG_INJECTED_LAM_ALEF);
            } else {
                hideInjectedKeyInRow(row, TAG_INJECTED_LAM_ALEF);
            }
        }

        normalizeRowWeightSum(row);
    }

    private static int findTextChildIndex(
            LinearLayout row,
            GboardArabicPcRuntimeSupport.ReflectionHandles handles,
            String targetText) {
        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            if (!isSoftKeyView(child)) {
                continue;
            }
            try {
                Object metadata = handles.softKeyMetadataField.get(child);
                String text = handles.extractPressPayload(metadata);
                if (text == null) {
                    text = handles.extractPrimaryLabel(metadata);
                }
                if (targetText.equals(text)) {
                    return i;
                }
            } catch (Throwable ignored) {
                // ignore
            }
        }
        return -1;
    }

    private static void hideInjectedKeyInRow(LinearLayout row, String tag) {
        View existing = row.findViewWithTag(tag);
        if (existing != null && existing.getVisibility() != View.GONE) {
            existing.setVisibility(View.GONE);
            if (existing.getLayoutParams() instanceof LinearLayout.LayoutParams lp) {
                lp.weight = 0f;
                existing.setLayoutParams(lp);
            }
        }
    }

    private static void cleanupInjectedKeysInRoot(ViewGroup root) {
        for (String tag : ALL_INJECTED_TAGS) {
            View view = root.findViewWithTag(tag);
            if (view != null && view.getVisibility() != View.GONE) {
                view.setVisibility(View.GONE);
                if (view.getLayoutParams() instanceof LinearLayout.LayoutParams lp) {
                    lp.weight = 0f;
                    view.setLayoutParams(lp);
                }
                if (view.getParent() instanceof LinearLayout parentRow) {
                    normalizeRowWeightSum(parentRow);
                }
            }
        }
    }

    private static void ensurePinnedThalAndDalKeys(LinearLayout numberRow) {
        View sampleKey = findFirstRealSoftKeyChild(numberRow);
        if (sampleKey == null) {
            return;
        }
        ensureInjectedKeyInRow(numberRow, sampleKey, 0, "ذ", "ّ", TAG_INJECTED_THAL);
        ensureInjectedKeyInRow(numberRow, sampleKey, numberRow.getChildCount(), "د", "]",
                TAG_INJECTED_DAL);
        normalizeRowWeightSum(numberRow);
    }

    private static void ensureInjectedKeyInRow(
            LinearLayout row,
            View sampleKey,
            int desiredIndex,
            String primaryText,
            String longPressText,
            String tag) {
        View existing = row.findViewWithTag(tag);
        if (existing == null) {
            View created = buildInjectedKeyView(row.getContext(), sampleKey, primaryText,
                    longPressText, tag);
            int clamped = Math.max(0, Math.min(desiredIndex, row.getChildCount()));
            row.addView(created, clamped, createMatchingKeyLayoutParams(sampleKey));
        } else {
            INJECTED_SPECS.put(existing, new InjectedKeySpec(primaryText, longPressText));
            styleInjectedKeyFromSample(existing, sampleKey);
            restoreInjectedKeyVisibility(existing, sampleKey);
            int currentIndex = row.indexOfChild(existing);
            int clamped = Math.max(0, Math.min(desiredIndex, row.getChildCount() - 1));
            if (currentIndex >= 0 && currentIndex != clamped) {
                row.removeView(existing);
                row.addView(existing, Math.min(clamped, row.getChildCount()));
            }
        }
    }

    private static void normalizeRowWeightSum(LinearLayout row) {
        if (row == null) {
            return;
        }
        row.setWeightSum(-1f);
        row.setGravity(Gravity.CENTER_HORIZONTAL);
        row.requestLayout();
    }

    private static View buildInjectedKeyView(
            Context context,
            View sampleKey,
            String primaryText,
            String longPressText,
            String tag) {
        FrameLayout outer = new FrameLayout(context);
        outer.setTag(tag);
        outer.setClickable(false);
        outer.setFocusable(false);

        FrameLayout pill = new FrameLayout(context);
        FrameLayout.LayoutParams pillLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT);
        outer.addView(pill, pillLp);

        TextView label = new TextView(context);
        label.setText(primaryText);
        label.setGravity(Gravity.CENTER);
        label.setIncludeFontPadding(false);
        FrameLayout.LayoutParams textLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER);
        pill.addView(label, textLp);

        INJECTED_SPECS.put(outer, new InjectedKeySpec(primaryText, longPressText));
        styleInjectedKeyFromSample(outer, sampleKey);
        return outer;
    }

    private static void styleInjectedKeyFromSample(View injectedKey, View sampleKey) {
        if (!(injectedKey instanceof FrameLayout outer) || outer.getChildCount() == 0) {
            return;
        }
        View pillView = outer.getChildAt(0);
        if (!(pillView instanceof FrameLayout pill) || pill.getChildCount() == 0) {
            return;
        }
        View labelView = pill.getChildAt(0);
        if (!(labelView instanceof TextView targetLabel)) {
            return;
        }

        outer.setPadding(
                sampleKey.getPaddingLeft(),
                sampleKey.getPaddingTop(),
                sampleKey.getPaddingRight(),
                sampleKey.getPaddingBottom());

        View bgHost = findDeepKeyBackgroundHost(sampleKey);
        Drawable bg = bgHost != null ? bgHost.getBackground() : null;
        if (bg != null && bg.getConstantState() != null) {
            pill.setBackground(bg.getConstantState().newDrawable(
                    sampleKey.getResources()).mutate());
            if (bgHost != sampleKey
                    && bgHost.getLayoutParams() instanceof ViewGroup.MarginLayoutParams srcMargin
                    && pill.getLayoutParams() instanceof FrameLayout.LayoutParams dstMargin) {
                dstMargin.setMargins(srcMargin.leftMargin, srcMargin.topMargin,
                        srcMargin.rightMargin, srcMargin.bottomMargin);
                pill.setLayoutParams(dstMargin);
            } else if (pill.getLayoutParams() instanceof FrameLayout.LayoutParams dstMargin) {
                dstMargin.setMargins(0, 0, 0, 0);
                pill.setLayoutParams(dstMargin);
            }
            if (bgHost != sampleKey) {
                pill.setPadding(bgHost.getPaddingLeft(), bgHost.getPaddingTop(),
                        bgHost.getPaddingRight(), bgHost.getPaddingBottom());
            } else {
                pill.setPadding(0, 0, 0, 0);
            }
            pill.setAlpha(1f);
        } else {
            applySampledKeycapFallback(pill, sampleKey);
            sampleKey.post(() -> applySampledKeycapFallback(pill, sampleKey));
        }

        TextView sampleLabel = findPrimaryTextView(sampleKey);
        if (sampleLabel != null) {
            int color = sampleLabel.getCurrentTextColor();
            targetLabel.setTextColor(color);
            targetLabel.setAlpha(sampleLabel.getAlpha());
            targetLabel.setTextSize(TypedValue.COMPLEX_UNIT_PX, sampleLabel.getTextSize());
            Typeface tf = sampleLabel.getTypeface();
            if (tf != null) {
                targetLabel.setTypeface(tf);
            }
        } else {
            targetLabel.setTextColor(Color.WHITE);
            targetLabel.setAlpha(1f);
            targetLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
        }
    }

    private static void applySampledKeycapFallback(FrameLayout pill, View sampleKey) {
        if (pill == null || sampleKey == null) {
            return;
        }
        int w = sampleKey.getWidth();
        int h = sampleKey.getHeight();
        if (w >= 16 && h >= 16) {
            try {
                Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                Canvas canvas = new Canvas(bmp);
                sampleKey.draw(canvas);

                int midX = w / 2;
                int midY = h / 2;
                int topInset = 0;
                for (int y = 0; y < midY; y++) {
                    if (Color.alpha(bmp.getPixel(midX, y)) >= 180) {
                        topInset = y;
                        break;
                    }
                }
                int bottomInset = 0;
                for (int y = h - 1; y > midY; y--) {
                    if (Color.alpha(bmp.getPixel(midX, y)) >= 180) {
                        bottomInset = (h - 1) - y;
                        break;
                    }
                }
                int leftInset = 0;
                for (int x = 0; x < midX; x++) {
                    if (Color.alpha(bmp.getPixel(x, midY)) >= 180) {
                        leftInset = x;
                        break;
                    }
                }
                int rightInset = 0;
                for (int x = w - 1; x > midX; x--) {
                    if (Color.alpha(bmp.getPixel(x, midY)) >= 180) {
                        rightInset = (w - 1) - x;
                        break;
                    }
                }

                // Sample keycap fill color near top-left interior (away from centered label)
                int sampleX = Math.min(w - 1, leftInset + Math.max(6, (w - leftInset - rightInset) / 5));
                int sampleY = Math.min(h - 1, topInset + Math.max(6, (h - topInset - bottomInset) / 4));
                int sampledColor = bmp.getPixel(sampleX, sampleY);
                bmp.recycle();

                if (Color.alpha(sampledColor) >= 120) {
                    if (pill.getLayoutParams() instanceof FrameLayout.LayoutParams dstMargin) {
                        dstMargin.setMargins(leftInset, topInset, rightInset, bottomInset);
                        pill.setLayoutParams(dstMargin);
                    }
                    GradientDrawable drawable = new GradientDrawable();
                    drawable.setShape(GradientDrawable.RECTANGLE);
                    drawable.setCornerRadius(dpToPx(sampleKey.getContext(), 7f));
                    drawable.setColor(sampledColor);
                    pill.setBackground(drawable);
                    pill.setAlpha(1f);
                    return;
                }
            } catch (Throwable ignored) {
                // fall back to theme-luminance guess
            }
        }
        if (pill.getLayoutParams() instanceof FrameLayout.LayoutParams dstMargin) {
            int hMargin = dpToPx(sampleKey.getContext(), 2f);
            int vMargin = dpToPx(sampleKey.getContext(), 3f);
            dstMargin.setMargins(hMargin, vMargin, hMargin, vMargin);
            pill.setLayoutParams(dstMargin);
        }
        pill.setBackground(createFallbackKeyPillDrawable(sampleKey));
    }

    private static Drawable createFallbackKeyPillDrawable(View sampleKey) {
        TextView sampleLabel = findFirstTextView(sampleKey);
        boolean darkTheme = true;
        if (sampleLabel != null) {
            int color = sampleLabel.getCurrentTextColor();
            double luminance = 0.299 * Color.red(color)
                    + 0.587 * Color.green(color)
                    + 0.114 * Color.blue(color);
            darkTheme = luminance > 128.0;
        }
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(dpToPx(sampleKey.getContext(), 6f));
        drawable.setColor(darkTheme ? Color.parseColor("#2B2E36") : Color.WHITE);
        return drawable;
    }

    private static void restoreInjectedKeyVisibility(View injectedKey, View sampleKey) {
        if (injectedKey.getVisibility() != View.VISIBLE) {
            injectedKey.setVisibility(View.VISIBLE);
        }
        LinearLayout.LayoutParams desired = createMatchingKeyLayoutParams(sampleKey);
        ViewGroup.LayoutParams current = injectedKey.getLayoutParams();
        if (!(current instanceof LinearLayout.LayoutParams curLp)
                || curLp.weight != desired.weight
                || curLp.height != desired.height) {
            injectedKey.setLayoutParams(desired);
        }
    }

    private static LinearLayout.LayoutParams createMatchingKeyLayoutParams(View sampleKey) {
        ViewGroup.LayoutParams src = sampleKey.getLayoutParams();
        if (src instanceof LinearLayout.LayoutParams srcLp) {
            float weight = srcLp.weight > 0f ? srcLp.weight : 1f;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, srcLp.height, weight);
            lp.setMargins(srcLp.leftMargin, srcLp.topMargin, srcLp.rightMargin, srcLp.bottomMargin);
            lp.gravity = srcLp.gravity;
            return lp;
        }
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
    }

    private static void commitTextToActiveIme(String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        InputMethodService ime = activeImeRef.get();
        if (ime == null) {
            return;
        }
        try {
            InputConnection ic = ime.getCurrentInputConnection();
            if (ic != null) {
                ic.commitText(text, 1);
            }
        } catch (Throwable throwable) {
            Log.w(TAG, "Failed to commit text: " + text, throwable);
        }
    }

    private static void ensureSpacebarArrows(View spacebarView) {
        if (!(spacebarView instanceof ViewGroup group)) {
            return;
        }
        int arrowColor = resolveThemeLabelColor(group);
        int marginPx = dpToPx(group.getContext(), 12f);

        TextView leftArrow = group.findViewWithTag(TAG_SPACE_ARROW_LEFT);
        if (leftArrow == null) {
            leftArrow = createSpacebarArrowView(group.getContext(), "‹", TAG_SPACE_ARROW_LEFT);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.START | Gravity.CENTER_VERTICAL);
            lp.setMarginStart(marginPx);
            group.addView(leftArrow, lp);
        }
        leftArrow.setTextColor(arrowColor);
        leftArrow.setVisibility(View.VISIBLE);

        TextView rightArrow = group.findViewWithTag(TAG_SPACE_ARROW_RIGHT);
        if (rightArrow == null) {
            rightArrow = createSpacebarArrowView(group.getContext(), "›", TAG_SPACE_ARROW_RIGHT);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.END | Gravity.CENTER_VERTICAL);
            lp.setMarginEnd(marginPx);
            group.addView(rightArrow, lp);
        }
        rightArrow.setTextColor(arrowColor);
        rightArrow.setVisibility(View.VISIBLE);
    }

    private static void removeSpacebarArrows(View spacebarView) {
        if (!(spacebarView instanceof ViewGroup group)) {
            return;
        }
        View left = group.findViewWithTag(TAG_SPACE_ARROW_LEFT);
        if (left != null) {
            group.removeView(left);
        }
        View right = group.findViewWithTag(TAG_SPACE_ARROW_RIGHT);
        if (right != null) {
            group.removeView(right);
        }
    }

    private static TextView createSpacebarArrowView(Context context, String glyph, String tag) {
        TextView arrow = new TextView(context);
        arrow.setTag(tag);
        arrow.setText(glyph);
        arrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        arrow.setAlpha(0.65f);
        arrow.setClickable(false);
        arrow.setFocusable(false);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return arrow;
    }

    private static int resolveThemeLabelColor(ViewGroup root) {
        TextView tv = findFirstNonTaggedTextView(root);
        if (tv != null && Color.alpha(tv.getCurrentTextColor()) != 0) {
            return tv.getCurrentTextColor();
        }
        return Color.LTGRAY;
    }

    private static void hideViewAndCollapseWeight(View view) {
        if (view == null) {
            return;
        }
        synchronized (HIDDEN_VIEWS) {
            if (!HIDDEN_VIEWS.containsKey(view)) {
                float origWeight = -1f;
                int origWidth = view.getLayoutParams() != null ? view.getLayoutParams().width : 0;
                if (view.getLayoutParams() instanceof LinearLayout.LayoutParams lp) {
                    origWeight = lp.weight;
                }
                HIDDEN_VIEWS.put(view, new SavedViewState(view.getVisibility(), origWeight, origWidth));
            }
        }
        boolean changed = false;
        if (view.getVisibility() != View.GONE) {
            view.setVisibility(View.GONE);
            changed = true;
        }
        if (view.getLayoutParams() instanceof LinearLayout.LayoutParams lp) {
            if (lp.weight != 0f) {
                lp.weight = 0f;
                view.setLayoutParams(lp);
                changed = true;
            }
        }
        if (changed && view.getParent() instanceof View parent) {
            parent.requestLayout();
        }
    }

    private static void restoreHiddenView(View view) {
        if (view == null) {
            return;
        }
        SavedViewState saved;
        synchronized (HIDDEN_VIEWS) {
            saved = HIDDEN_VIEWS.remove(view);
        }
        if (saved == null) {
            return;
        }
        view.setVisibility(saved.visibility);
        if (view.getLayoutParams() instanceof LinearLayout.LayoutParams lp && saved.weight >= 0f) {
            lp.weight = saved.weight;
            lp.width = saved.width;
            view.setLayoutParams(lp);
        }
        if (view.getParent() instanceof View parent) {
            parent.requestLayout();
        }
    }

    private static boolean isArabicAlphabetKeyboard(
            List<LinearLayout> keyRows,
            GboardArabicPcRuntimeSupport.ReflectionHandles handles) {
        int arabicKeyHits = 0;
        for (LinearLayout row : keyRows) {
            int count = row.getChildCount();
            for (int i = 0; i < count; i++) {
                View child = row.getChildAt(i);
                if (!isSoftKeyView(child)) {
                    continue;
                }
                try {
                    Object metadata = handles.softKeyMetadataField.get(child);
                    String text = handles.extractPressPayload(metadata);
                    if (text == null) {
                        text = handles.extractPrimaryLabel(metadata);
                    }
                    if (isCoreArabicLetter(text)) {
                        arabicKeyHits++;
                        if (arabicKeyHits >= 4) {
                            return true;
                        }
                    }
                } catch (Throwable ignored) {
                    // ignore
                }
            }
        }
        return false;
    }

    private static boolean isNumberRow(
            LinearLayout row,
            GboardArabicPcRuntimeSupport.ReflectionHandles handles) {
        int digitCount = 0;
        int childCount = row.getChildCount();
        for (int i = 0; i < childCount; i++) {
            View child = row.getChildAt(i);
            if (!isSoftKeyView(child)) {
                continue;
            }
            try {
                Object metadata = handles.softKeyMetadataField.get(child);
                String text = handles.extractPressPayload(metadata);
                if (text == null) {
                    text = handles.extractPrimaryLabel(metadata);
                }
                if (isSingleDigit(text)) {
                    digitCount++;
                }
            } catch (Throwable ignored) {
                // ignore
            }
        }
        return digitCount >= 8;
    }

    private static boolean isBottomArabicAlphaRow(
            LinearLayout row,
            GboardArabicPcRuntimeSupport.ReflectionHandles handles) {
        int hits = 0;
        boolean hasDel = false;
        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            if (!isSoftKeyView(child)) {
                continue;
            }
            if (VIEW_NAME_DEL.equals(safeResourceEntryName(child))) {
                hasDel = true;
            }
            try {
                Object metadata = handles.softKeyMetadataField.get(child);
                String text = handles.extractPressPayload(metadata);
                if (text == null) {
                    text = handles.extractPrimaryLabel(metadata);
                }
                if ("ر".equals(text) || "و".equals(text) || "ز".equals(text) || "ظ".equals(text)) {
                    hits++;
                }
            } catch (Throwable ignored) {
                // ignore
            }
        }
        return hits >= 3 || (hasDel && hits >= 2);
    }

    private static boolean isSingleDigit(String text) {
        if (text == null || text.length() != 1) {
            return false;
        }
        char ch = text.charAt(0);
        return (ch >= '0' && ch <= '9') || (ch >= '\u0660' && ch <= '\u0669');
    }

    private static boolean isCoreArabicLetter(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        char ch = text.charAt(0);
        return ch == 'ض' || ch == 'ص' || ch == 'ث' || ch == 'ق' || ch == 'ف'
                || ch == 'غ' || ch == 'ع' || ch == 'ش' || ch == 'س' || ch == 'ي'
                || ch == 'ب' || ch == 'ل' || ch == 'ت' || ch == 'ن' || ch == 'م';
    }

    private static void collectKeyRows(ViewGroup parent, List<LinearLayout> out) {
        int childCount = parent.getChildCount();
        int directSoftKeyCount = 0;
        for (int i = 0; i < childCount; i++) {
            View child = parent.getChildAt(i);
            if (isSoftKeyView(child)) {
                directSoftKeyCount++;
            }
        }
        if (parent instanceof LinearLayout linearLayout
                && linearLayout.getOrientation() == LinearLayout.HORIZONTAL
                && directSoftKeyCount >= 5) {
            out.add(linearLayout);
            return;
        }
        for (int i = 0; i < childCount; i++) {
            View child = parent.getChildAt(i);
            if (child instanceof ViewGroup childGroup && !isSoftKeyView(childGroup)) {
                collectKeyRows(childGroup, out);
            }
        }
    }

    private static View findFirstRealSoftKeyChild(LinearLayout row) {
        for (int i = 0; i < row.getChildCount(); i++) {
            View child = row.getChildAt(i);
            if (isSoftKeyView(child) && child.getVisibility() == View.VISIBLE) {
                return child;
            }
        }
        return null;
    }

    private static View findDeepKeyBackgroundHost(View view) {
        if (view == null) {
            return null;
        }
        if (view.getBackground() != null) {
            return view;
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findDeepKeyBackgroundHost(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static TextView findPrimaryTextView(View view) {
        TextView[] best = new TextView[1];
        collectLargestVisibleTextView(view, best);
        return best[0];
    }

    private static void collectLargestVisibleTextView(View view, TextView[] best) {
        if (view == null || view.getVisibility() != View.VISIBLE) {
            return;
        }
        if (view instanceof TextView tv) {
            CharSequence text = tv.getText();
            if (text != null && !text.toString().trim().isEmpty()) {
                if (best[0] == null || tv.getTextSize() > best[0].getTextSize()) {
                    best[0] = tv;
                }
            }
            return;
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                collectLargestVisibleTextView(group.getChildAt(i), best);
            }
        }
    }

    private static TextView findFirstTextView(View view) {
        if (view instanceof TextView tv) {
            return tv;
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = findFirstTextView(group.getChildAt(i));
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static TextView findFirstNonTaggedTextView(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            Object tag = child.getTag();
            if (TAG_SPACE_ARROW_LEFT.equals(tag) || TAG_SPACE_ARROW_RIGHT.equals(tag)) {
                continue;
            }
            if (child instanceof TextView tv) {
                return tv;
            }
            if (child instanceof ViewGroup sub) {
                TextView found = findFirstNonTaggedTextView(sub);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static ViewGroup findEnclosingKeyboardView(View view) {
        ViewParent current = view.getParent();
        while (current instanceof View parentView) {
            if (SOFT_KEYBOARD_VIEW_CLASS.equals(parentView.getClass().getName())
                    && parentView instanceof ViewGroup group) {
                return group;
            }
            current = parentView.getParent();
        }
        return null;
    }

    private static boolean isSoftKeyView(View view) {
        return view != null && SOFT_KEY_VIEW_CLASS.equals(view.getClass().getName());
    }

    private static String safeResourceEntryName(View view) {
        if (view == null || view.getId() == View.NO_ID) {
            return null;
        }
        try {
            return view.getResources().getResourceEntryName(view.getId());
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int dpToPx(Context context, float dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, context.getResources().getDisplayMetrics());
    }

    private static void ensureNumberRowEnabledOnce(Context context) {
        if (context == null || !NUMBER_ROW_PREF_ENSURED.compareAndSet(false, true)) {
            return;
        }
        GboardArabicPcSettings.syncNativeBoolPref(context, "enable_number_row", true);
    }

    private static GboardArabicPcSettings.SettingsSnapshot settingsSnapshot(View view) {
        long now = SystemClock.elapsedRealtime();
        GboardArabicPcSettings.SettingsSnapshot cached = cachedSettingsSnapshot;
        if (cached != null && now - cached.loadedAtElapsedMs <= SETTINGS_CACHE_WINDOW_MS) {
            return cached;
        }
        synchronized (SETTINGS_LOCK) {
            GboardArabicPcSettings.SettingsSnapshot current = cachedSettingsSnapshot;
            if (current != null && now - current.loadedAtElapsedMs <= SETTINGS_CACHE_WINDOW_MS) {
                return current;
            }
            SharedPreferences preferences = GboardArabicPcSettings.preferences(view.getContext());
            GboardArabicPcSettings.ensureDefaults(preferences);
            GboardArabicPcSettings.SettingsSnapshot loaded =
                    GboardArabicPcSettings.readSnapshot(view.getContext(), preferences, now);
            cachedSettingsSnapshot = loaded;
            return loaded;
        }
    }

    private static final class SavedViewState {
        final int visibility;
        final float weight;
        final int width;

        SavedViewState(int visibility, float weight, int width) {
            this.visibility = visibility;
            this.weight = weight;
            this.width = width;
        }
    }

    private static final class InjectedKeySpec {
        final String primaryText;
        final String longPressText;

        InjectedKeySpec(String primaryText, String longPressText) {
            this.primaryText = primaryText;
            this.longPressText = longPressText;
        }
    }
}
