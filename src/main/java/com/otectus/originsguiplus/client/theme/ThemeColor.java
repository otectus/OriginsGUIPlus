package com.otectus.originsguiplus.client.theme;

/**
 * Text colour slots a theme can set under {@code "colors"} in theme.json.
 * Fallbacks are the vanilla-style defaults used when a key is missing.
 */
public enum ThemeColor {
    TITLE("title", 0xFF404040),
    TEXT("text", 0xFF404040),
    TEXT_MUTED("text_muted", 0xFF6B6B6B),
    HEADING("heading", 0xFF2B2B2B),
    NAMESPACE("namespace", 0xFF6B6B6B),
    POWER_TITLE("power_title", 0xFF2B2B2B),
    POWER_TEXT("power_text", 0xFF4A4A4A),
    EMPTY_TITLE("empty_title", 0xFF404040),
    EMPTY_TEXT("empty_text", 0xFF6B6B6B),
    COUNTER("counter", 0xFF404040),
    RANDOM_POOL("random_pool", 0xFF404040),
    RANDOM_MARK("random_mark", 0xFFFFD84A),
    STAGE_TEXT("stage_text", 0xFFE0E0E0),
    STAGE_HINT("stage_hint", 0xFFA0A0A0),
    BADGE_TEXT("badge_text", 0xFFFFFFFF),
    BADGE_SCALE("badge_scale", 0xFFAED4FF),
    BADGE_WINGS("badge_wings", 0xFFB8F5DC),
    BADGE_GHOST("badge_ghost", 0xFFD9CCFF),
    FIELD_TEXT("field_text", 0xFFE0E0E0),
    FIELD_HINT("field_hint", 0xFF707070);

    private final String key;
    private final int fallback;

    ThemeColor(String key, int fallback) {
        this.key = key;
        this.fallback = fallback;
    }

    public String key() {
        return key;
    }

    public int fallback() {
        return fallback;
    }
}
