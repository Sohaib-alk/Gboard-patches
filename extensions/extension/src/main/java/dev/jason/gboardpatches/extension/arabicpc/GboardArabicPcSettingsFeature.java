package dev.jason.gboardpatches.extension.arabicpc;

import android.content.Context;
import android.util.Log;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import dev.jason.gboardpatches.extension.R;
import dev.jason.gboardpatches.extension.settings.GboardPatchesFeatureAvailability;
import dev.jason.gboardpatches.extension.settings.GboardPatchesSettingsContract;
import dev.jason.gboardpatches.extension.settings.GboardSettingsText;

public final class GboardArabicPcSettingsFeature
        implements GboardPatchesSettingsContract.Feature {
    private static final String TAG = "GboardPatches";

    private final String entryTitle;
    private final String headerBadge;
    private final String entrySummary;
    private final String headerSummary;
    private final String sectionBehavior;
    private final String sectionLayout;
    private final String sectionAdvanced;
    private final String enabledTitle;
    private final String enabledSummary;
    private final String pcLayoutTitle;
    private final String pcLayoutSummary;
    private final String spacebarSwipeTitle;
    private final String spacebarSwipeSummary;
    private final String hideGlobeTitle;
    private final String hideGlobeSummary;
    private final String directNumpadTitle;
    private final String directNumpadSummary;
    private final String numeralModeTitle;
    private final String numeralModeSummary;
    private final String numeralWesternLabel;
    private final String numeralEasternLabel;
    private final String numeralSystemLabel;
    private final String resetTitle;
    private final String resetSummary;
    private final String resetConfirmTitle;
    private final String resetConfirmMessage;

    public GboardArabicPcSettingsFeature(Context context) {
        entryTitle = GboardSettingsText.get(context, R.string.gboard_patches_arabic_pc_title);
        headerBadge = GboardSettingsText.get(context, R.string.gboard_patches_header_badge);
        entrySummary = GboardSettingsText.get(context, R.string.gboard_patches_arabic_pc_summary);
        headerSummary = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_header_summary);
        sectionBehavior = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_section_behavior);
        sectionLayout = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_section_layout);
        sectionAdvanced = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_section_advanced);
        enabledTitle = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_enabled_title);
        enabledSummary = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_enabled_summary);
        pcLayoutTitle = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_layout_title);
        pcLayoutSummary = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_layout_summary);
        spacebarSwipeTitle = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_spacebar_swipe_title);
        spacebarSwipeSummary = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_spacebar_swipe_summary);
        hideGlobeTitle = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_hide_globe_title);
        hideGlobeSummary = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_hide_globe_summary);
        directNumpadTitle = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_direct_numpad_title);
        directNumpadSummary = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_direct_numpad_summary);
        numeralModeTitle = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_numeral_mode_title);
        numeralModeSummary = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_numeral_mode_summary);
        numeralWesternLabel = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_numeral_western);
        numeralEasternLabel = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_numeral_eastern);
        numeralSystemLabel = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_numeral_system);
        resetTitle = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_reset_title);
        resetSummary = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_reset_summary);
        resetConfirmTitle = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_reset_confirm_title);
        resetConfirmMessage = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_reset_confirm_message);
    }

    @Override
    public String getEntryTitle() {
        return entryTitle;
    }

    @Override
    public String getEntrySummary() {
        return entrySummary;
    }

    @Override
    public boolean isAvailable(Context context) {
        return GboardPatchesFeatureAvailability.hasFeature(
                context, GboardPatchesFeatureAvailability.FEATURE_ARABIC_PC_LAYOUT);
    }

    @Override
    public GboardPatchesSettingsContract.Screen buildScreen(
            GboardPatchesSettingsContract.FeatureHost host) {
        try {
            if (host == null || host.getContext() == null) {
                return buildErrorScreen();
            }
            Context context = host.getContext();
            GboardArabicPcSettings.SettingsSnapshot snapshot =
                    GboardArabicPcSettings.readSnapshot(context);
            boolean subEnabled = snapshot.enabled;

            List<GboardPatchesSettingsContract.Row> behaviorRows = new ArrayList<>();
            behaviorRows.add(new GboardPatchesSettingsContract.ToggleRow(
                    enabledTitle,
                    enabledSummary,
                    true,
                    snapshot.enabled,
                    value -> {
                        GboardArabicPcSettings.writeEnabled(context, value);
                        GboardPatchesSettingsContract.refresh(host);
                    }));

            List<GboardPatchesSettingsContract.Row> layoutRows = Arrays.asList(
                    new GboardPatchesSettingsContract.ToggleRow(
                            pcLayoutTitle,
                            pcLayoutSummary,
                            subEnabled,
                            snapshot.pcLayout,
                            value -> {
                                GboardArabicPcSettings.writePcLayout(context, value);
                                GboardPatchesSettingsContract.refresh(host);
                            }),
                    new GboardPatchesSettingsContract.ToggleRow(
                            spacebarSwipeTitle,
                            spacebarSwipeSummary,
                            subEnabled,
                            snapshot.spacebarLanguageSwipe,
                            value -> {
                                GboardArabicPcSettings.writeSpacebarLanguageSwipe(context, value);
                                GboardPatchesSettingsContract.refresh(host);
                            }),
                    new GboardPatchesSettingsContract.ToggleRow(
                            hideGlobeTitle,
                            hideGlobeSummary,
                            subEnabled,
                            snapshot.hideGlobeKey,
                            value -> {
                                GboardArabicPcSettings.writeHideGlobeKey(context, value);
                                GboardPatchesSettingsContract.refresh(host);
                            }),
                    new GboardPatchesSettingsContract.ToggleRow(
                            directNumpadTitle,
                            directNumpadSummary,
                            subEnabled,
                            snapshot.directNumpad,
                            value -> {
                                GboardArabicPcSettings.writeDirectNumpad(context, value);
                                GboardPatchesSettingsContract.refresh(host);
                            }),
                    new GboardPatchesSettingsContract.SelectorRow(
                            numeralModeTitle,
                            numeralModeSummary,
                            numeralModeDisplayLabel(snapshot.numeralMode),
                            subEnabled,
                            () -> showNumeralModeDialog(host, context, snapshot.numeralMode)));

            List<GboardPatchesSettingsContract.Row> advancedRows = Collections.singletonList(
                    new GboardPatchesSettingsContract.DangerRow(
                            resetTitle,
                            resetSummary,
                            subEnabled,
                            () -> {
                                GboardArabicPcSettings.resetDefaults(context);
                                GboardPatchesSettingsContract.refresh(host);
                            },
                            resetConfirmTitle,
                            resetConfirmMessage));

            return new GboardPatchesSettingsContract.Screen(
                    entryTitle,
                    headerBadge,
                    entryTitle,
                    headerSummary,
                    Collections.emptyList(),
                    Arrays.asList(
                            new GboardPatchesSettingsContract.Section(
                                    sectionBehavior, behaviorRows),
                            new GboardPatchesSettingsContract.Section(
                                    sectionLayout, layoutRows),
                            new GboardPatchesSettingsContract.Section(
                                    sectionAdvanced,
                                    null,
                                    GboardPatchesSettingsContract.SectionStyle.ADVANCED,
                                    advancedRows)),
                    GboardPatchesSettingsContract.RefreshPolicy.none(),
                    GboardPatchesSettingsContract.PanelStyle.FLAT);
        } catch (Throwable throwable) {
            Log.w(TAG, "Failed to render Arabic PC settings screen", throwable);
            return buildErrorScreen();
        }
    }

    private void showNumeralModeDialog(
            GboardPatchesSettingsContract.FeatureHost host,
            Context context,
            String currentValue) {
        String[] labels = new String[] {
                numeralWesternLabel,
                numeralEasternLabel,
                numeralSystemLabel
        };
        String[] values = new String[] {
                GboardArabicPcSettings.NUMERAL_MODE_WESTERN,
                GboardArabicPcSettings.NUMERAL_MODE_EASTERN,
                GboardArabicPcSettings.NUMERAL_MODE_SYSTEM
        };
        GboardPatchesSettingsContract.showChoiceDialog(
                host,
                numeralModeTitle,
                labels,
                values,
                currentValue,
                null,
                null,
                selected -> {
                    GboardArabicPcSettings.writeNumeralMode(context, selected);
                    GboardPatchesSettingsContract.refresh(host);
                });
    }

    private String numeralModeDisplayLabel(String value) {
        if (GboardArabicPcSettings.NUMERAL_MODE_EASTERN.equals(value)) {
            return numeralEasternLabel;
        }
        if (GboardArabicPcSettings.NUMERAL_MODE_SYSTEM.equals(value)) {
            return numeralSystemLabel;
        }
        return numeralWesternLabel;
    }

    private GboardPatchesSettingsContract.Screen buildErrorScreen() {
        return new GboardPatchesSettingsContract.Screen(
                entryTitle,
                headerBadge,
                entryTitle,
                headerSummary,
                Collections.emptyList(),
                Collections.emptyList(),
                GboardPatchesSettingsContract.RefreshPolicy.none(),
                GboardPatchesSettingsContract.PanelStyle.FLAT);
    }
}
