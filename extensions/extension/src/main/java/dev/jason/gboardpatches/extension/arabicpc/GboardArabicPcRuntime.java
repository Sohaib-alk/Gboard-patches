package dev.jason.gboardpatches.extension.arabicpc;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.inputmethodservice.InputMethodService;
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
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowSwipeRuntime;

@SuppressWarnings("unused")
public final class GboardArabicPcRuntime {
    private static final String TAG = "GboardArabicPc";
    private static final long SETTINGS_CACHE_WINDOW_MS = 250L;

    private static final String SOFT_KEY_VIEW_CLASS =
            "com.google.android.libraries.inputmethod.widgets.SoftKeyView";
    private static final String SOFT_KEYBOARD_VIEW_CLASS =
            "com.google.android.libraries.inputmethod.widgets.SoftKeyboardView";

    private static final String VIEW_NAME_SWITCH_TO_SYMBOL = "key_pos_switch_to_symbol";
    private static final String VIEW_NAME_SWITCH_TO_NEXT_LANGUAGE =
            "key_pos_switch_to_next_language";
    private static final String VIEW_NAME_QWERTY_GLOBE = "key_pos_qwerty_globe";
    private static final String VIEW_NAME_SPACE = "key_pos_space";

    private static final String TAG_INJECTED_THAL = "gboard-patches:arabic-pc-key-thal";
    private static final String TAG_INJECTED_DAL = "gboard-patches:arabic-pc-key-dal";
    private static final String TAG_SPACE_ARROW_LEFT = "gboard-patches:arabic-pc-space-arrow-left";
    private static final String TAG_SPACE_ARROW_RIGHT = "gboard-patches:arabic-pc-space-arrow-right";

    private static final Object SETTINGS_LOCK = new Object();
    private static volatile GboardArabicPcSettings.SettingsSnapshot cachedSettingsSnapshot;

    private static final Map<View, SavedViewState> HIDDEN_VIEWS = new WeakHashMap<>();
    private static volatile WeakReference<InputMethodService> activeImeRef =
            new WeakReference<>(null);
    private static final AtomicBoolean NUMBER_ROW_PREF_ENSURED = new AtomicBoolean(false);

    private GboardArabicPcRuntime() {
    }

    public static void invalidateSettingsCache() {
        cachedSettingsSnapshot = null;
    }

    public static void onInputViewStarted(Object receiver) {
        if (receiver instanceof InputMethodService ime) {
            activeImeRef = new WeakReference<>(ime);
        }
    }

    public static void onInputViewEnded() {
        activeImeRef.clear();
    }

    public static Object beforeSoftKeyBound(Object softKeyView, Object metadata) {
        if (!(softKeyView instanceof View view) || metadata == null) {
            return metadata;
        }
        try {
            GboardArabicPcSettings.SettingsSnapshot settings = settingsSnapshot(view);
            if (settings == null || !settings.enabled) {
                return metadata;
            }
            ClassLoader classLoader = softKeyView.getClass().getClassLoader();
            if (classLoader == null) {
                return metadata;
            }
            GboardArabicPcRuntimeSupport.ReflectionHandles handles =
                    GboardArabicPcRuntimeSupport.reflectionHandles(classLoader);
            String viewEntryName = safeResourceEntryName(view);
            Object current = metadata;

            if (settings.directNumpad && VIEW_NAME_SWITCH_TO_SYMBOL.equals(viewEntryName)) {
                Integer pressKeycode = handles.extractPressKeycode(current);
                String pressPayload = handles.extractPressPayload(current);
                String primaryLabel = handles.extractPrimaryLabel(current);
                if (pressKeycode != null
                        && pressKeycode.intValue() == GboardArabicPcRuntimeSupport.SWITCH_KEYBOARD_KEYCODE
                        && "symbol".equals(pressPayload)
                        && isAlphabetToNumbersSwitchLabel(primaryLabel)) {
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

            if (settings.spacebarLanguageSwipe && VIEW_NAME_SPACE.equals(viewEntryName)) {
                current = handles.addSpacebarLanguageSwipeActions(current);
            }

            if (current != null && current != metadata) {
                GboardTopRowSwipeRuntime.inheritPatchedMetadataForPatchInterop(metadata, current);
                return current;
            }
            return metadata;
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

            if (settings == null || !settings.enabled) {
                restoreHiddenView(softKeyView);
                removeSpacebarArrows(softKeyView);
                restoreArabicPcLayoutForKeyboard(softKeyView);
                return;
            }

            // 1. Hide language switch (globe) key
            boolean isGlobeKey = isGlobeSoftKey(viewEntryName, softKeyView, handles);
            if (isGlobeKey) {
                if (settings.hideGlobeKey) {
                    hideViewAndCollapseWeight(softKeyView);
                } else {
                    restoreHiddenView(softKeyView);
                }
            }

            // 2. Spacebar swipe arrows (< العربية >)
            if (VIEW_NAME_SPACE.equals(viewEntryName)) {
                if (settings.spacebarLanguageSwipe) {
                    ensureSpacebarArrows(softKeyView);
                } else {
                    removeSpacebarArrows(softKeyView);
                }
            }

            // 3. Arabic Saudi PC layout (pinned top row ذ 1..0 د + 11-key Arabic rows)
            if (settings.pcLayout && handles != null) {
                ensureNumberRowEnabledOnce(softKeyView.getContext());
                applyArabicPcLayoutForKeyboard(softKeyView, handles);
            } else {
                restoreArabicPcLayoutForKeyboard(softKeyView);
            }
        } catch (Throwable throwable) {
            Log.w(TAG, "afterSoftKeyBound failed", throwable);
        }
    }

    static boolean isAlphabetToNumbersSwitchLabel(String label) {
        if (label == null || label.isEmpty()) {
            return false;
        }
        String trimmed = label.trim();
        if (trimmed.contains("!?#") || trimmed.contains("=\\<") || trimmed.contains("~\\<")) {
            return false;
        }
        return trimmed.contains("123")
                || trimmed.contains("٣٢١")
                || trimmed.contains("١٢٣");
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

    private static boolean isGlobeSoftKey(
            String viewEntryName,
            View softKeyView,
            GboardArabicPcRuntimeSupport.ReflectionHandles handles) {
        if (VIEW_NAME_SWITCH_TO_NEXT_LANGUAGE.equals(viewEntryName)
                || VIEW_NAME_QWERTY_GLOBE.equals(viewEntryName)) {
            return true;
        }
        if (handles == null) {
            return false;
        }
        try {
            Object metadata = handles.softKeyMetadataField.get(softKeyView);
            Integer code = handles.extractPressKeycode(metadata);
            return code != null
                    && code.intValue() == GboardArabicPcRuntimeSupport.SWITCH_TO_NEXT_LANGUAGE_KEYCODE;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void applyArabicPcLayoutForKeyboard(
            View softKeyView,
            GboardArabicPcRuntimeSupport.ReflectionHandles handles) throws Throwable {
        ViewGroup keyboardRoot = findEnclosingKeyboardView(softKeyView);
        if (keyboardRoot == null) {
            return;
        }

        List<LinearLayout> keyRows = new ArrayList<>();
        collectKeyRows(keyboardRoot, keyRows);
        if (keyRows.isEmpty()) {
            return;
        }

        boolean isArabicKeyboard = isArabicAlphabetKeyboard(keyRows, handles);
        if (!isArabicKeyboard) {
            cleanupInjectedKeysInRoot(keyboardRoot);
            return;
        }

        LinearLayout numberRow = null;
        for (LinearLayout row : keyRows) {
            if (isNumberRow(row, handles)) {
                numberRow = row;
                break;
            }
        }

        if (numberRow != null) {
            ensurePinnedThalAndDalKeys(numberRow);
        }

        // Hide duplicate 'د' on Row 2 (leaving exactly 11 keys: ض ص ث ق ف غ ع ه خ ح ج)
        // and hide duplicate 'ذ' on Row 4 (leaving exactly 11 keys: ئ ء ؤ ر لا ى ة و ز ظ ⌫)
        for (LinearLayout row : keyRows) {
            if (row == numberRow) {
                continue;
            }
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
                    } else {
                        restoreHiddenView(child);
                    }
                }
            }
        }
    }

    private static void restoreArabicPcLayoutForKeyboard(View softKeyView) {
        ViewGroup keyboardRoot = findEnclosingKeyboardView(softKeyView);
        if (keyboardRoot == null) {
            return;
        }
        cleanupInjectedKeysInRoot(keyboardRoot);
    }

    private static void cleanupInjectedKeysInRoot(ViewGroup root) {
        View thal = root.findViewWithTag(TAG_INJECTED_THAL);
        if (thal != null && thal.getVisibility() != View.GONE) {
            thal.setVisibility(View.GONE);
            if (thal.getLayoutParams() instanceof LinearLayout.LayoutParams lp) {
                lp.weight = 0f;
                thal.setLayoutParams(lp);
            }
        }
        View dal = root.findViewWithTag(TAG_INJECTED_DAL);
        if (dal != null && dal.getVisibility() != View.GONE) {
            dal.setVisibility(View.GONE);
            if (dal.getLayoutParams() instanceof LinearLayout.LayoutParams lp) {
                lp.weight = 0f;
                dal.setLayoutParams(lp);
            }
        }
    }

    private static void ensurePinnedThalAndDalKeys(LinearLayout numberRow) {
        View sampleKey = findFirstRealSoftKeyChild(numberRow);
        if (sampleKey == null) {
            return;
        }

        View existingThal = numberRow.findViewWithTag(TAG_INJECTED_THAL);
        if (existingThal == null) {
            View thalView = buildInjectedKeyView(numberRow.getContext(), sampleKey, "ذ", "ّ",
                    TAG_INJECTED_THAL);
            numberRow.addView(thalView, 0, createMatchingKeyLayoutParams(sampleKey));
        } else {
            styleInjectedKeyFromSample(existingThal, sampleKey);
            restoreInjectedKeyVisibility(existingThal, sampleKey);
            if (numberRow.indexOfChild(existingThal) != 0) {
                numberRow.removeView(existingThal);
                numberRow.addView(existingThal, 0);
            }
        }

        View existingDal = numberRow.findViewWithTag(TAG_INJECTED_DAL);
        if (existingDal == null) {
            View dalView = buildInjectedKeyView(numberRow.getContext(), sampleKey, "د", "]",
                    TAG_INJECTED_DAL);
            numberRow.addView(dalView, createMatchingKeyLayoutParams(sampleKey));
        } else {
            styleInjectedKeyFromSample(existingDal, sampleKey);
            restoreInjectedKeyVisibility(existingDal, sampleKey);
            if (numberRow.indexOfChild(existingDal) != numberRow.getChildCount() - 1) {
                numberRow.removeView(existingDal);
                numberRow.addView(existingDal);
            }
        }
        numberRow.requestLayout();
    }

    private static View buildInjectedKeyView(
            Context context,
            View sampleKey,
            String primaryText,
            String longPressText,
            String tag) {
        FrameLayout container = new FrameLayout(context);
        container.setTag(tag);
        container.setClickable(true);
        container.setFocusable(false);

        TextView label = new TextView(context);
        label.setText(primaryText);
        label.setGravity(Gravity.CENTER);
        label.setIncludeFontPadding(false);
        FrameLayout.LayoutParams textLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER);
        container.addView(label, textLp);

        styleInjectedKeyFromSample(container, sampleKey);

        container.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            commitTextToActiveIme(primaryText);
        });
        container.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            commitTextToActiveIme(longPressText);
            return true;
        });
        container.setOnTouchListener((v, event) -> {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                v.setPressed(true);
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                v.setPressed(false);
            }
            return false;
        });
        return container;
    }

    private static void styleInjectedKeyFromSample(View injectedKey, View sampleKey) {
        if (!(injectedKey instanceof FrameLayout container) || container.getChildCount() == 0) {
            return;
        }
        View firstChild = container.getChildAt(0);
        if (!(firstChild instanceof TextView targetLabel)) {
            return;
        }

        // Copy background from sample key or its inner key-background child
        Drawable bg = findKeyBackgroundDrawable(sampleKey);
        if (bg != null && bg.getConstantState() != null) {
            container.setBackground(bg.getConstantState().newDrawable(
                    sampleKey.getResources()).mutate());
        }
        container.setPadding(
                sampleKey.getPaddingLeft(),
                sampleKey.getPaddingTop(),
                sampleKey.getPaddingRight(),
                sampleKey.getPaddingBottom());

        TextView sampleLabel = findFirstTextView(sampleKey);
        if (sampleLabel != null) {
            targetLabel.setTextColor(sampleLabel.getCurrentTextColor());
            targetLabel.setTextSize(TypedValue.COMPLEX_UNIT_PX, sampleLabel.getTextSize());
            Typeface tf = sampleLabel.getTypeface();
            if (tf != null) {
                targetLabel.setTypeface(tf);
            }
        } else {
            targetLabel.setTextColor(Color.WHITE);
            targetLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f);
        }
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
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    srcLp.width == 0 ? 0 : 0,
                    srcLp.height,
                    weight);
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
        int marginPx = (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 12f, group.getResources().getDisplayMetrics());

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
                    // ignore individual key inspection failures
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

    private static Drawable findKeyBackgroundDrawable(View view) {
        if (view.getBackground() != null) {
            return view.getBackground();
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (child.getBackground() != null) {
                    return child.getBackground();
                }
            }
        }
        return null;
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

    private static void ensureNumberRowEnabledOnce(Context context) {
        if (context == null || !NUMBER_ROW_PREF_ENSURED.compareAndSet(false, true)) {
            return;
        }
        try {
            Context appContext = context.getApplicationContext();
            Context target = appContext != null ? appContext : context;
            SharedPreferences defaultPrefs = target.getSharedPreferences(
                    target.getPackageName() + "_preferences", Context.MODE_PRIVATE);
            if (defaultPrefs != null && !defaultPrefs.getBoolean("enable_number_row", false)) {
                defaultPrefs.edit().putBoolean("enable_number_row", true).apply();
            }
        } catch (Throwable ignored) {
            // best-effort only
        }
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
                    GboardArabicPcSettings.readSnapshot(preferences, now);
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
}
