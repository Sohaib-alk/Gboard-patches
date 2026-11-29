package dev.jason.gboardpatches.extension.arabicpc;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.inputmethodservice.InputMethodService;
import android.view.LayoutInflater;
import android.view.View;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

final class GboardArabicPcRuntimeSupport {
    private static final String SOFT_KEY_VIEW_CLASS =
            "com.google.android.libraries.inputmethod.widgets.SoftKeyView";
    private static final String ACTION_SET_CLASS =
            "com.google.android.libraries.inputmethod.metadata.SoftKeyDef";
    private static final String ACTION_DEF_CLASS =
            "com.google.android.libraries.inputmethod.metadata.ActionDef";
    private static final String ACTION_TYPE_CLASS = "qae";
    private static final String ACTION_ENTRY_CLASS = "qbc";
    private static final String ACTION_BUILDER_CLASS = "qaf";
    private static final String METADATA_BUILDER_CLASS = "qcv";
    private static final String INTENTION_CLASS = "qbb";
    private static final String KEYBOARD_TYPE_CLASS = "qch";
    private static final String KEYBOARD_TYPE_FACTORY_CLASS = "qaz";
    private static final String EVENT_CLASS = "ohe";
    private static final String INPUT_METHOD_SERVICE_CLASS = "phr";
    private static final String IME_DEF_CLASS =
            "com.google.android.libraries.inputmethod.metadata.ImeDef";
    private static final String SOFT_KEY_BIND_TOKEN_FIELD = "f";

    static final int SWITCH_KEYBOARD_KEYCODE = -0x2714;
    static final int SWITCH_TO_NEXT_LANGUAGE_KEYCODE = -0x271b;
    static final int PLAIN_TEXT_KEYCODE = -10009;
    static final int SPACE_KEYCODE = 62;

    private static final Map<ClassLoader, ReflectionHandles> HANDLES_BY_CLASS_LOADER =
            new WeakHashMap<>();

    private GboardArabicPcRuntimeSupport() {
    }

    static ReflectionHandles reflectionHandles(ClassLoader classLoader) throws Throwable {
        synchronized (HANDLES_BY_CLASS_LOADER) {
            ReflectionHandles cached = HANDLES_BY_CLASS_LOADER.get(classLoader);
            if (cached != null) {
                return cached;
            }
            ReflectionHandles created = new ReflectionHandles(classLoader);
            HANDLES_BY_CLASS_LOADER.put(classLoader, created);
            return created;
        }
    }

    static final class ReflectionHandles {
        final Field softKeyMetadataField;
        final Field softKeyBindTokenField;
        final Method bindSoftKeyMethod;
        final Field actionDefsField;
        final Field keyLabelsField;
        final Field keyLabelIdsField;
        final Method exactActionLookupMethod;
        final Field actionTypeField;
        final Field actionEntriesField;
        final Field entryKeycodeField;
        final Field entryIntentionField;
        final Field entryPayloadField;
        final Constructor<?> entryConstructor;
        final Method keyboardTypeFactory;
        final Field keyboardTypeNameField;
        final Constructor<?> actionBuilderConstructor;
        final Field actionBuilderTypeField;
        final Method setActionEntriesMethod;
        final Method setSingleActionMethod;
        final Method setPopupLabelsMethod;
        final Method copyActionMethod;
        final Method buildActionMethod;
        final Constructor<?> metadataBuilderConstructor;
        final Method putActionMethod;
        final Method setKeyLabelTextsMethod;
        final Method copyMetadataMethod;
        final Method buildMetadataMethod;
        final Object commitIntention;
        final Object pressActionType;
        final Object slideLeftActionType;
        final Object slideRightActionType;
        final Class<?> actionEntryClass;
        final Class<?> eventClass;
        final Method imeConsumeEventMethod;
        final Method eventFactoryFromKeyDataMethod;
        final Field eventActionTypeField;
        final Field eventEntriesField;
        final Field imeDelegateField;
        final Method imeDelegateGetImeDefMethod;
        final List<Field> imeDefStringFields;
        final Field imeDefKeyboardGroupField;
        final List<Field> keyboardGroupStringFields;
        final Method styledLayoutInflaterApplyMethod;

        ReflectionHandles(ClassLoader classLoader) throws Throwable {
            Class<?> softKeyViewClass = resolve(classLoader, SOFT_KEY_VIEW_CLASS);
            Class<?> actionSetClass = resolve(classLoader, ACTION_SET_CLASS);
            Class<?> actionTypeClass = resolve(classLoader, ACTION_TYPE_CLASS);
            Class<?> actionDefClass = resolve(classLoader, ACTION_DEF_CLASS);
            Class<?> actionEntryClass = resolve(classLoader, ACTION_ENTRY_CLASS);
            Class<?> actionBuilderClass = resolve(classLoader, ACTION_BUILDER_CLASS);
            Class<?> metadataBuilderClass = resolve(classLoader, METADATA_BUILDER_CLASS);
            Class<?> intentionClass = resolve(classLoader, INTENTION_CLASS);
            Class<?> keyboardTypeClass = resolve(classLoader, KEYBOARD_TYPE_CLASS);
            this.actionEntryClass = actionEntryClass;
            this.eventClass = resolve(classLoader, EVENT_CLASS);
            Class<?> imeClass = resolve(classLoader, INPUT_METHOD_SERVICE_CLASS);
            this.imeConsumeEventMethod = method(imeClass, "aw", this.eventClass);
            this.eventActionTypeField = field(this.eventClass, "a");
            this.eventEntriesField = field(this.eventClass, "b");
            this.eventFactoryFromKeyDataMethod = findEventFactoryFromKeyData(
                    this.eventClass, actionEntryClass);
            this.imeDelegateField = field(imeClass, "H");
            Class<?> imeDefClass = resolve(classLoader, IME_DEF_CLASS);
            this.imeDefStringFields = collectStringFields(imeDefClass);
            this.imeDefKeyboardGroupField = field(imeDefClass, "h");
            this.keyboardGroupStringFields = collectStringFields(
                    this.imeDefKeyboardGroupField.getType());
            Method getImeDef = null;
            for (Method m : this.imeDelegateField.getType().getDeclaredMethods()) {
                if (m.getParameterCount() == 0 && m.getReturnType() == imeDefClass) {
                    m.setAccessible(true);
                    getImeDef = m;
                    break;
                }
            }
            this.imeDelegateGetImeDefMethod = getImeDef;
            Method applyThemeMethod = null;
            try {
                Class<?> styledInflaterClass = resolve(classLoader, "rno");
                applyThemeMethod = method(styledInflaterClass, "j", View.class);
            } catch (Throwable ignored) {
                // resolved dynamically if class name differs
            }
            this.styledLayoutInflaterApplyMethod = applyThemeMethod;

            softKeyMetadataField = field(softKeyViewClass, "e");
            softKeyBindTokenField = field(softKeyViewClass, SOFT_KEY_BIND_TOKEN_FIELD);
            bindSoftKeyMethod = method(softKeyViewClass, "s", actionSetClass, long.class);
            actionDefsField = field(actionSetClass, "h");
            keyLabelsField = field(actionSetClass, "i");
            keyLabelIdsField = field(actionSetClass, "j");
            exactActionLookupMethod = method(actionSetClass, "g", actionTypeClass);
            actionTypeField = field(actionDefClass, "e");
            actionEntriesField = field(actionDefClass, "f");
            entryKeycodeField = field(actionEntryClass, "c");
            entryIntentionField = field(actionEntryClass, "d");
            entryPayloadField = field(actionEntryClass, "e");
            entryConstructor = constructor(
                    actionEntryClass, int.class, intentionClass, Object.class, int.class);
            keyboardTypeFactory = method(
                    resolve(classLoader, KEYBOARD_TYPE_FACTORY_CLASS), "ag", Object.class);
            keyboardTypeNameField = field(keyboardTypeClass, "m");
            actionBuilderConstructor = constructor(actionBuilderClass);
            actionBuilderTypeField = field(actionBuilderClass, "a");
            setActionEntriesMethod = method(actionBuilderClass, "n",
                    Array.newInstance(actionEntryClass, 0).getClass());
            setSingleActionMethod = method(
                    actionBuilderClass, "s", int.class, intentionClass, Object.class);
            setPopupLabelsMethod = method(actionBuilderClass, "t", String[].class);
            copyActionMethod = method(actionBuilderClass, "i", actionDefClass);
            buildActionMethod = method(actionBuilderClass, "c");
            metadataBuilderConstructor = constructor(metadataBuilderClass);
            putActionMethod = method(metadataBuilderClass, "t", actionDefClass);
            setKeyLabelTextsMethod = method(
                    metadataBuilderClass, "w", int[].class, List.class);
            copyMetadataMethod = method(metadataBuilderClass, "k", actionSetClass);
            buildMetadataMethod = method(metadataBuilderClass, "b");

            commitIntention = enumValue(intentionClass, "COMMIT");
            pressActionType = enumValue(actionTypeClass, "PRESS");
            slideLeftActionType = enumValue(actionTypeClass, "SLIDE_LEFT");
            slideRightActionType = enumValue(actionTypeClass, "SLIDE_RIGHT");
        }

        Object findExactAction(Object metadata, Object actionType) throws Throwable {
            if (metadata == null || actionType == null) {
                return null;
            }
            return exactActionLookupMethod.invoke(metadata, actionType);
        }

        Object[] extractEntries(Object action) throws IllegalAccessException {
            Object value = action == null ? null : actionEntriesField.get(action);
            return value instanceof List<?> items ? items.toArray() : new Object[0];
        }

        Integer entryKeycode(Object entry) throws IllegalAccessException {
            return entry == null ? null : Integer.valueOf(entryKeycodeField.getInt(entry));
        }

        String entryPayloadString(Object entry) throws IllegalAccessException {
            if (entry == null) {
                return null;
            }
            Object payload = entryPayloadField.get(entry);
            if (payload instanceof CharSequence sequence) {
                return sequence.toString();
            }
            if (payload != null && keyboardTypeNameField.getDeclaringClass().isInstance(payload)) {
                Object name = keyboardTypeNameField.get(payload);
                return name instanceof String str ? str : null;
            }
            return null;
        }

        Integer extractPressKeycode(Object metadata) throws Throwable {
            Object press = findExactAction(metadata, pressActionType);
            Object[] entries = extractEntries(press);
            return entries.length == 0 ? null : entryKeycode(entries[0]);
        }

        String extractPressPayload(Object metadata) throws Throwable {
            Object press = findExactAction(metadata, pressActionType);
            Object[] entries = extractEntries(press);
            return entries.length == 0 ? null : entryPayloadString(entries[0]);
        }

        String extractPrimaryLabel(Object metadata) throws IllegalAccessException {
            Object value = metadata == null ? null : keyLabelsField.get(metadata);
            if (!(value instanceof List<?> labels)) {
                return null;
            }
            for (Object label : labels) {
                if (label != null) {
                    String text = label.toString().trim();
                    if (!text.isEmpty()) {
                        return text;
                    }
                }
            }
            return null;
        }

        Object rewriteSwitchKeyboardToDigit(Object metadata) throws Throwable {
            if (metadata == null) {
                return null;
            }
            Object rawActions = actionDefsField.get(metadata);
            if (!(rawActions instanceof List<?> actions) || actions.isEmpty()) {
                return metadata;
            }
            Object longPressType = enumValue(
                    pressActionType.getClass(), "LONG_PRESS");
            Object metadataBuilder = null;
            boolean modified = false;

            for (Object action : actions) {
                if (action == null) {
                    continue;
                }
                Object actionType = actionTypeField.get(action);
                if (longPressType.equals(actionType)) {
                    continue;
                }
                Object[] entries = extractEntries(action);
                if (entries.length == 0 || entries[0] == null) {
                    continue;
                }
                Object firstEntry = entries[0];
                String payloadStr = entryPayloadString(firstEntry);
                if (!"symbol".equals(payloadStr)) {
                    continue;
                }
                int keycode = entryKeycodeField.getInt(firstEntry);
                Object intention = entryIntentionField.get(firstEntry);
                Object originalPayload = entryPayloadField.get(firstEntry);
                Object newPayload;
                if (originalPayload instanceof CharSequence) {
                    GboardArabicPcRuntime.noteSwitchKeyboardPayloadType(true);
                    newPayload = "digit";
                } else {
                    GboardArabicPcRuntime.noteSwitchKeyboardPayloadType(false);
                    newPayload = keyboardTypeFactory.invoke(null, "digit");
                    if (newPayload == null) {
                        newPayload = "digit";
                    }
                }

                Object actionBuilder = actionBuilderConstructor.newInstance();
                copyActionMethod.invoke(actionBuilder, action);
                actionBuilderTypeField.set(actionBuilder, actionType);
                Object updatedEntries = Array.newInstance(actionEntryClass, entries.length);
                System.arraycopy(entries, 0, updatedEntries, 0, entries.length);
                Array.set(updatedEntries, 0, entryConstructor.newInstance(
                        SWITCH_KEYBOARD_KEYCODE, intention, newPayload, Integer.MAX_VALUE));
                setActionEntriesMethod.invoke(actionBuilder, updatedEntries);
                Object patchedAction = buildActionMethod.invoke(actionBuilder);
                if (patchedAction != null) {
                    if (metadataBuilder == null) {
                        metadataBuilder = metadataBuilderConstructor.newInstance();
                        copyMetadataMethod.invoke(metadataBuilder, metadata);
                    }
                    putActionMethod.invoke(metadataBuilder, patchedAction);
                    modified = true;
                }
            }

            if (!modified || metadataBuilder == null) {
                return metadata;
            }
            Object patched = buildMetadataMethod.invoke(metadataBuilder);
            return patched != null ? patched : metadata;
        }

        Object rewriteDigitMetadata(Object metadata, String newDigit) throws Throwable {
            Object press = findExactAction(metadata, pressActionType);
            if (press == null || newDigit == null || newDigit.isEmpty()) {
                return metadata;
            }
            Object[] entries = extractEntries(press);
            if (entries.length == 0) {
                return metadata;
            }
            Integer keycode = entryKeycode(entries[0]);
            int effectiveKeycode = keycode != null ? keycode.intValue() : PLAIN_TEXT_KEYCODE;

            Object actionBuilder = actionBuilderConstructor.newInstance();
            copyActionMethod.invoke(actionBuilder, press);
            actionBuilderTypeField.set(actionBuilder, pressActionType);
            setSingleActionMethod.invoke(
                    actionBuilder, effectiveKeycode, commitIntention, newDigit);
            setPopupLabelsMethod.invoke(actionBuilder, (Object) new String[] { newDigit });
            Object patchedPress = buildActionMethod.invoke(actionBuilder);
            if (patchedPress == null) {
                return metadata;
            }

            Object metadataBuilder = metadataBuilderConstructor.newInstance();
            copyMetadataMethod.invoke(metadataBuilder, metadata);
            putActionMethod.invoke(metadataBuilder, patchedPress);

            Object labelIdsObj = keyLabelIdsField.get(metadata);
            Object labelsObj = keyLabelsField.get(metadata);
            if (labelIdsObj instanceof int[] labelIds && labelsObj instanceof List<?> oldLabels
                    && labelIds.length > 0 && labelIds.length == oldLabels.size()) {
                List<CharSequence> newLabels = new ArrayList<>(oldLabels.size());
                boolean replacedPrimary = false;
                for (Object item : oldLabels) {
                    String text = item == null ? "" : item.toString();
                    if (!replacedPrimary && !text.trim().isEmpty()) {
                        newLabels.add(newDigit);
                        replacedPrimary = true;
                    } else {
                        newLabels.add(item instanceof CharSequence cs ? cs : text);
                    }
                }
                if (replacedPrimary) {
                    setKeyLabelTextsMethod.invoke(metadataBuilder, labelIds, newLabels);
                }
            }

            Object patched = buildMetadataMethod.invoke(metadataBuilder);
            return patched != null ? patched : metadata;
        }

        Object addSpacebarLanguageSwipeActions(Object metadata) throws Throwable {
            if (metadata == null) {
                return null;
            }
            Object existingLeft = findExactAction(metadata, slideLeftActionType);
            Object existingRight = findExactAction(metadata, slideRightActionType);
            if (isSwitchLanguageAction(existingLeft) && isSwitchLanguageAction(existingRight)) {
                return metadata;
            }

            Object leftAction = buildSwitchLanguageAction(slideLeftActionType);
            Object rightAction = buildSwitchLanguageAction(slideRightActionType);
            if (leftAction == null || rightAction == null) {
                return metadata;
            }

            Object metadataBuilder = metadataBuilderConstructor.newInstance();
            copyMetadataMethod.invoke(metadataBuilder, metadata);
            putActionMethod.invoke(metadataBuilder, leftAction);
            putActionMethod.invoke(metadataBuilder, rightAction);
            Object patched = buildMetadataMethod.invoke(metadataBuilder);
            return patched != null ? patched : metadata;
        }

        private boolean isSwitchLanguageAction(Object action) throws IllegalAccessException {
            Object[] entries = extractEntries(action);
            if (entries.length == 0) {
                return false;
            }
            Integer code = entryKeycode(entries[0]);
            return code != null && code.intValue() == SWITCH_TO_NEXT_LANGUAGE_KEYCODE;
        }

        private Object buildSwitchLanguageAction(Object actionType) throws Throwable {
            Object actionBuilder = actionBuilderConstructor.newInstance();
            actionBuilderTypeField.set(actionBuilder, actionType);
            setSingleActionMethod.invoke(
                    actionBuilder, SWITCH_TO_NEXT_LANGUAGE_KEYCODE, null, null);
            return buildActionMethod.invoke(actionBuilder);
        }

        boolean isActiveVariant(InputMethodService ime, String targetVariant) {
            if (ime == null || targetVariant == null || imeDelegateGetImeDefMethod == null) {
                return false;
            }
            try {
                Object delegate = imeDelegateField.get(ime);
                if (delegate == null) {
                    return false;
                }
                Object imeDef = imeDelegateGetImeDefMethod.invoke(delegate);
                if (imeDef == null) {
                    return false;
                }
                for (Field f : imeDefStringFields) {
                    if (targetVariant.equals(f.get(imeDef))) {
                        return true;
                    }
                }
                Object group = imeDefKeyboardGroupField.get(imeDef);
                if (group != null) {
                    for (Field f : keyboardGroupStringFields) {
                        if (targetVariant.equals(f.get(group))) {
                            return true;
                        }
                    }
                }
                return false;
            } catch (Throwable ignored) {
                return false;
            }
        }

        void rebindSoftKeyView(Object softKeyView, Object keyMetadata) throws Throwable {
            if (softKeyView == null || keyMetadata == null) {
                return;
            }
            Object token = softKeyBindTokenField.get(softKeyView);
            long bindToken = token instanceof Long value ? value.longValue() : 0L;
            bindSoftKeyMethod.invoke(softKeyView, keyMetadata, bindToken);
        }

        boolean dispatchSwitchToNextLanguage(InputMethodService ime) throws Throwable {
            return dispatchKeyDataEvent(ime, SWITCH_TO_NEXT_LANGUAGE_KEYCODE, null);
        }

        boolean applyNativeThemeStyle(View view, Context context) {
            if (view == null || context == null) {
                return false;
            }
            try {
                LayoutInflater inflater = LayoutInflater.from(context);
                if (inflater == null) {
                    return false;
                }
                if (styledLayoutInflaterApplyMethod != null
                        && styledLayoutInflaterApplyMethod.getDeclaringClass().isInstance(inflater)) {
                    styledLayoutInflaterApplyMethod.invoke(inflater, view);
                    return view.getBackground() != null;
                }
                for (Method m : inflater.getClass().getDeclaredMethods()) {
                    if (m.getParameterCount() == 1
                            && m.getParameterTypes()[0] == View.class
                            && m.getReturnType() == void.class) {
                        m.setAccessible(true);
                        m.invoke(inflater, view);
                        if (view.getBackground() != null) {
                            return true;
                        }
                    }
                }
            } catch (Throwable ignored) {
                // fall back to cloning drawable
            }
            return false;
        }

        static Drawable cloneKeytopDrawable(Drawable source, Context context) {
            if (source == null || context == null) {
                return null;
            }
            try {
                if (source.getConstantState() != null) {
                    return source.getConstantState().newDrawable(context.getResources()).mutate();
                }
            } catch (Throwable ignored) {
                // fall through to reflective clone
            }
            try {
                return cloneThemeDrawableReflectively(source, context);
            } catch (Throwable ignored) {
                return null;
            }
        }

        private static Drawable cloneThemeDrawableReflectively(
                Drawable source, Context context) throws Throwable {
            if (source instanceof android.graphics.drawable.InsetDrawable inset) {
                Drawable inner = inset.getDrawable();
                Drawable clonedInner = cloneThemeDrawableReflectively(inner, context);
                if (clonedInner == null) {
                    return null;
                }
                android.graphics.Rect pad = new android.graphics.Rect();
                inset.getPadding(pad);
                return new android.graphics.drawable.InsetDrawable(
                        clonedInner, pad.left, pad.top, pad.right, pad.bottom);
            }
            Class<?> cls = source.getClass();
            String name = cls.getName();
            if ("roq".equals(name)) {
                Field aField = field(cls, "a");
                Field bField = field(cls, "b");
                Method getDrawable = Drawable.class.isAssignableFrom(cls)
                        ? android.graphics.drawable.DrawableWrapper.class.getMethod("getDrawable")
                        : null;
                Drawable inner = getDrawable != null ? (Drawable) getDrawable.invoke(source) : null;
                Drawable clonedInner = cloneThemeDrawableReflectively(inner, context);
                if (clonedInner == null) {
                    return null;
                }
                Constructor<?> ctor = constructor(cls, Drawable.class, int.class, int.class);
                return (Drawable) ctor.newInstance(
                        clonedInner, aField.getInt(source), bField.getInt(source));
            }
            if ("rqj".equals(name)) {
                Constructor<?> ctor = constructor(cls);
                Drawable copy = (Drawable) ctor.newInstance();
                for (String fieldName : new String[] { "b", "c", "d", "e", "f", "g" }) {
                    Field f = field(cls, fieldName);
                    f.set(copy, f.get(source));
                }
                Field hField = field(cls, "h");
                hField.setBoolean(copy, true);
                return copy;
            }
            if ("rom".equals(name)) {
                Field kField = field(cls, "k");
                android.graphics.Rect rect = (android.graphics.Rect) kField.get(source);
                Constructor<?> ctor = constructor(
                        cls, Context.class, android.graphics.Rect.class, boolean.class);
                Drawable copy = (Drawable) ctor.newInstance(
                        context, new android.graphics.Rect(rect), false);
                for (String fieldName : new String[] { "g", "h", "i" }) {
                    Field f = field(cls, fieldName);
                    f.set(copy, f.get(source));
                }
                Field bField = field(cls, "b");
                Object srcGrad = bField.get(source);
                Object dstGrad = bField.get(copy);
                if (srcGrad instanceof android.graphics.drawable.GradientDrawable sg
                        && dstGrad instanceof android.graphics.drawable.GradientDrawable dg
                        && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                    dg.setColor(sg.getColor());
                }
                Field jField = field(cls, "j");
                jField.setBoolean(copy, true);
                return copy;
            }
            if (source.getConstantState() != null) {
                return source.getConstantState().newDrawable(context.getResources()).mutate();
            }
            return null;
        }

        boolean dispatchSwitchToDigitKeyboard(InputMethodService ime, boolean useStringPayload)
                throws Throwable {
            Object payload = useStringPayload
                    ? "digit"
                    : keyboardTypeFactory.invoke(null, "digit");
            if (payload == null) {
                payload = "digit";
            }
            return dispatchKeyDataEvent(ime, SWITCH_KEYBOARD_KEYCODE, payload);
        }

        private boolean dispatchKeyDataEvent(InputMethodService ime, int keycode, Object payload)
                throws Throwable {
            if (ime == null) {
                return false;
            }
            Object keyData = entryConstructor.newInstance(
                    keycode, null, payload, Integer.MAX_VALUE);
            Object event = null;
            if (eventFactoryFromKeyDataMethod != null) {
                event = eventFactoryFromKeyDataMethod.invoke(null, keyData);
            }
            if (event == null) {
                Constructor<?> noArg = eventClass.getDeclaredConstructor();
                noArg.setAccessible(true);
                event = noArg.newInstance();
                eventActionTypeField.set(event, pressActionType);
                Object entries = Array.newInstance(actionEntryClass, 1);
                Array.set(entries, 0, keyData);
                eventEntriesField.set(event, entries);
            }
            Object result = imeConsumeEventMethod.invoke(ime, event);
            return Boolean.TRUE.equals(result);
        }
    }

    private static Method findEventFactoryFromKeyData(Class<?> eventClass, Class<?> keyDataClass) {
        for (Method m : eventClass.getDeclaredMethods()) {
            if (Modifier.isStatic(m.getModifiers())
                    && m.getReturnType() == eventClass
                    && m.getParameterCount() == 1
                    && m.getParameterTypes()[0] == keyDataClass) {
                m.setAccessible(true);
                return m;
            }
        }
        return null;
    }

    private static List<Field> collectStringFields(Class<?> owner) {
        List<Field> fields = new ArrayList<>();
        if (owner == null) {
            return fields;
        }
        for (Field f : owner.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && f.getType() == String.class) {
                f.setAccessible(true);
                fields.add(f);
            }
        }
        return fields;
    }

    private static Class<?> resolve(ClassLoader classLoader, String name)
            throws ClassNotFoundException {
        return Class.forName(name, false, classLoader);
    }

    private static Method method(Class<?> owner, String name, Class<?>... parameterTypes)
            throws NoSuchMethodException {
        Method method = owner.getDeclaredMethod(name, parameterTypes);
        method.setAccessible(true);
        return method;
    }

    private static Field field(Class<?> owner, String name) throws NoSuchFieldException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static Constructor<?> constructor(Class<?> owner, Class<?>... parameterTypes)
            throws NoSuchMethodException {
        Constructor<?> constructor = owner.getDeclaredConstructor(parameterTypes);
        constructor.setAccessible(true);
        return constructor;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Object enumValue(Class<?> enumClass, String name) {
        return Enum.valueOf((Class<? extends Enum>) enumClass.asSubclass(Enum.class), name);
    }
}
