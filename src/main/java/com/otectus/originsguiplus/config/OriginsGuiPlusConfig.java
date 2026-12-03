package com.otectus.originsguiplus.config;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Client-side configuration options for Origins GUI+.
 */
public final class OriginsGuiPlusConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue ENABLE_CUSTOM_SELECTION_GUI;
    public static final ForgeConfigSpec.BooleanValue ENABLE_SEARCH_AND_FILTERS;
    public static final ForgeConfigSpec.BooleanValue WRAP_AROUND_NAVIGATION;
    public static final ForgeConfigSpec.BooleanValue AUTO_ROTATE_PREVIEW;
    public static final ForgeConfigSpec.BooleanValue HIDE_ARMOR_IN_PREVIEW_BY_DEFAULT;
    public static final ForgeConfigSpec.BooleanValue APPLY_TO_VIEW_ORIGIN_SCREEN;
    public static final ForgeConfigSpec.EnumValue<PreviewRenderMode> PREVIEW_RENDER_MODE;

    /** How the 3D preview draws the player. */
    public enum PreviewRenderMode {
        /** Entity renderer, except for origins whose look needs the model renderer (translucency, texture overlays). */
        AUTO,
        /** Always the game's entity renderer: MCA bodies, Townstead race attachments, capes and other mods' layers. */
        ENTITY,
        /** Always the isolated vanilla player model (no third-party render layers). */
        MODEL
    }

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("general");
        ENABLE_CUSTOM_SELECTION_GUI = builder
                .comment("Replace Origins' default ChooseOriginScreen with Origins GUI+. Set false to fall back to vanilla Origins GUI.")
                .define("enableCustomSelectionGui", true);

        ENABLE_SEARCH_AND_FILTERS = builder
                .comment("Show the real-time search box and Impact filter toggle in the header bar.")
                .define("enableSearchAndFilters", true);

        WRAP_AROUND_NAVIGATION = builder
                .comment("Wrap around from the last origin to the first (and vice versa) when navigating with arrows or keys.")
                .define("wrapAroundNavigation", true);

        AUTO_ROTATE_PREVIEW = builder
                .comment("Slowly rotate the 3D player preview automatically when idle (the Spin button toggles it per screen).")
                .define("autoRotatePreview", true);

        HIDE_ARMOR_IN_PREVIEW_BY_DEFAULT = builder
                .comment("Hide equipped armor in the 3D preview by default so skin tints, overlays, and wings remain clearly visible.")
                .define("hideArmorInPreviewByDefault", true);

        APPLY_TO_VIEW_ORIGIN_SCREEN = builder
                .comment("Also replace the in-game View Origin (O) screen with Origins GUI+'s 3D preview layout.")
                .define("applyToViewOriginScreen", false);

        PREVIEW_RENDER_MODE = builder
                .comment("How the 3D preview draws the player.",
                        "AUTO: the game's entity renderer, so MCA player bodies, Townstead race features (ears, horns, tails, skin) and other mods' layers appear;",
                        "      origins that need translucency or Apugli texture overlays use the isolated model renderer instead.",
                        "ENTITY: always the entity renderer. MODEL: always the isolated vanilla player model.",
                        "If the entity renderer throws, the preview switches to MODEL for the rest of the session.")
                .defineEnum("previewRenderMode", PreviewRenderMode.AUTO);
        builder.pop();

        SPEC = builder.build();
    }

    private OriginsGuiPlusConfig() {}
}
