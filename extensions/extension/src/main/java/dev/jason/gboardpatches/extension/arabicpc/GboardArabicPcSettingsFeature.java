package dev.jason.gboardpatches.extension.arabicpc;

import android.content.Context;
import android.util.Log;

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
    private final String sectionGeneral;
    private final String sectionPcKeys;
    private final String sectionAdvanced;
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
    private final String showLamAlefTitle;
    private final String showLamAlefSummary;
    private final String showYehHamzaTitle;
    private final String showYehHamzaSummary;
    private final String showWawHamzaTitle;
    private final String showWawHamzaSummary;
    private final String showHamzaTitle;
    private final String showHamzaSummary;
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
        sectionGeneral = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_section_behavior);
        sectionPcKeys = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_section_layout);
        sectionAdvanced = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_section_advanced);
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
        showLamAlefTitle = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_show_lam_alef_title);
        showLamAlefSummary = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_show_lam_alef_summary);
        showYehHamzaTitle = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_show_yeh_hamza_title);
        showYehHamzaSummary = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_show_yeh_hamza_summary);
        showWawHamzaTitle = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_show_waw_hamza_title);
        showWawHamzaSummary = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_show_waw_hamza_summary);
        showHamzaTitle = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_show_hamza_title);
        showHamzaSummary = GboardSettingsText.get(
                context, R.string.gboard_patches_arabic_pc_show_hamza_summary);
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

            List<GboardPatchesSettingsContract.Row> generalRows = Arrays.asList(
                    new GboardPatchesSettingsContract.ToggleRow(
                            spacebarSwipeTitle,
                            spacebarSwipeSummary,
                            true,
                            snapshot.spacebarLanguageSwipe,
                            value -> {
                                GboardArabicPcSettings.writeSpacebarLanguageSwipe(context, value);
                                GboardPatchesSettingsContract.refresh(host);
                            }),
                    new GboardPatchesSettingsContract.ToggleRow(
                            hideGlobeTitle,
                            hideGlobeSummary,
                            true,
                            snapshot.hideGlobeKey,
                            value -> {
                                GboardArabicPcSettings.writeHideGlobeKey(context, value);
                                GboardPatchesSettingsContract.refresh(host);
                            }),
                    new GboardPatchesSettingsContract.ToggleRow(
                            directNumpadTitle,
                            directNumpadSummary,
                            true,
                            snapshot.directNumpad,
                            value -> {
                                GboardArabicPcSettings.writeDirectNumpad(context, value);
                                GboardPatchesSettingsContract.refresh(host);
                            }),
                    new GboardPatchesSettingsContract.SelectorRow(
                            numeralModeTitle,
                            numeralModeSummary,
                            numeralModeDisplayLabel(snapshot.numeralMode),
                            true,
                            () -> showNumeralModeDialog(host, context, snapshot.numeralMode)));

            List<GboardPatchesSettingsContract.Row> pcKeyRows = Arrays.asList(
                    new GboardPatchesSettingsContract.ToggleRow(
                            showLamAlefTitle,
                            showLamAlefSummary,
                            true,
                            snapshot.showLamAlef,
                            value -> {
                                GboardArabicPcSettings.writeShowLamAlef(context, value);
                                GboardPatchesSettingsContract.refresh(host);
                            }),
                    new GboardPatchesSettingsContract.ToggleRow(
                            showYehHamzaTitle,
                            showYehHamzaSummary,
                            true,
                            snapshot.showYehHamza,
                            value -> {
                                GboardArabicPcSettings.writeShowYehHamza(context, value);
                                GboardPatchesSettingsContract.refresh(host);
                            }),
                    new GboardPatchesSettingsContract.ToggleRow(
                            showWawHamzaTitle,
                            showWawHamzaSummary,
                            true,
                            snapshot.showWawHamza,
                            value -> {
                                GboardArabicPcSettings.writeShowWawHamza(context, value);
                                GboardPatchesSettingsContract.refresh(host);
                            }),
                    new GboardPatchesSettingsContract.ToggleRow(
                            showHamzaTitle,
                            showHamzaSummary,
                            true,
                            snapshot.showHamza,
                            value -> {
                                GboardArabicPcSettings.writeShowHamza(context, value);
                                GboardPatchesSettingsContract.refresh(host);
                            }));

            List<GboardPatchesSettingsContract.Row> advancedRows = Collections.singletonList(
                    new GboardPatchesSettingsContract.DangerRow(
                            resetTitle,
                            resetSummary,
                            true,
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
                                    sectionGeneral, generalRows),
                            new GboardPatchesSettingsContract.Section(
                                    sectionPcKeys, pcKeyRows),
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
                numeralSystemLabel,
                numeralWesternLabel,
                numeralEasternLabel
        };
        String[] values = new String[] {
                GboardArabicPcSettings.NUMERAL_MODE_SYSTEM,
                GboardArabicPcSettings.NUMERAL_MODE_WESTERN,
                GboardArabicPcSettings.NUMERAL_MODE_EASTERN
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
        if (GboardArabicPcSettings.NUMERAL_MODE_WESTERN.equals(value)) {
            return numeralWesternLabel;
        }
        if (GboardArabicPcSettings.NUMERAL_MODE_EASTERN.equals(value)) {
            return numeralEasternLabel;
        }
        return numeralSystemLabel;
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
