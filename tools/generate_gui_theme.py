#!/usr/bin/env python3
"""Paint Origins GUI+ theme atlases and emit the matching theme.json files.

Usage:
    python3 tools/generate_gui_theme.py vanilla <resources_root>
    python3 tools/generate_gui_theme.py stoneborn <assets_root_parent>

`vanilla` writes the mod's built-in default into <resources_root>/assets/originsguiplus/.
`stoneborn` writes a conditional override (active only while the "Runecraft Textures"
resource pack is enabled) into <assets_root_parent>/assets/originsguiplus/, e.g. a
modpack's kubejs/ directory.

Every sprite is drawn procedurally so the art is reproducible. UVs are written into
theme.json by the same run, so the atlas and its sprite table never drift apart.
"""
import json
import os
import sys

from PIL import Image

ATLAS = 256
NAMESPACE = "originsguiplus"


def hexc(value, alpha=255):
    value = value.lstrip("#")
    return (int(value[0:2], 16), int(value[2:4], 16), int(value[4:6], 16), alpha)


CLEAR = (0, 0, 0, 0)


class Sprite:
    def __init__(self, w, h, border, tile=False):
        self.img = Image.new("RGBA", (w, h), CLEAR)
        self.border = border
        self.tile = tile

    def px(self, x, y, c):
        if 0 <= x < self.img.width and 0 <= y < self.img.height:
            self.img.putpixel((x, y), c)

    def fill(self, x0, y0, x1, y1, c):
        for y in range(y0, y1):
            for x in range(x0, x1):
                self.px(x, y, c)


def window(w, h, outline, light, fill, shadow, bevel=2):
    """Vanilla-structured window: rounded 1px outline, `bevel`-px light/shadow rims."""
    s = Sprite(w, h, bevel + 2)
    s.fill(0, 0, w, h, fill)
    for i in range(bevel):
        s.fill(1 + i, 1, 2 + i, h - 2 - i, light)
        s.fill(1, 1 + i, w - 2 - i, 2 + i, light)
        s.fill(w - 2 - i, 2 + i, w - 1 - i, h - 1, shadow)
        s.fill(2 + i, h - 2 - i, w - 1, h - 1 - i, shadow)
    # light/shadow diagonal corners, like vanilla's inventory window
    s.px(w - 2, 1, fill)
    s.px(1, h - 2, fill)
    s.fill(2, 0, w - 2, 1, outline)
    s.fill(2, h - 1, w - 2, h, outline)
    s.fill(0, 2, 1, h - 2, outline)
    s.fill(w - 1, 2, w, h - 2, outline)
    s.px(1, 1, outline)
    s.px(w - 2, 1, outline)
    s.px(1, h - 2, outline)
    s.px(w - 2, h - 2, outline)
    return s


def bevel_box(w, h, top_left, bottom_right, fill, border=1, corner=None):
    s = Sprite(w, h, border)
    s.fill(0, 0, w, h, fill)
    s.fill(0, 0, w, 1, top_left)
    s.fill(0, 0, 1, h, top_left)
    s.fill(0, h - 1, w, h, bottom_right)
    s.fill(w - 1, 0, w, h, bottom_right)
    c = corner if corner is not None else fill
    s.px(w - 1, 0, c)
    s.px(0, h - 1, c)
    return s


def outline_box(w, h, edge, fill, border=1):
    s = Sprite(w, h, border)
    s.fill(0, 0, w, h, fill)
    s.fill(0, 0, w, 1, edge)
    s.fill(0, h - 1, w, h, edge)
    s.fill(0, 0, 1, h, edge)
    s.fill(w - 1, 0, w, h, edge)
    return s


def gradient_well(w, h, top, bottom, edge_tl, edge_br, border=1):
    s = Sprite(w, h, border)
    t, b = hexc(top), hexc(bottom)
    for y in range(h):
        f = y / max(1, h - 1)
        c = tuple(round(t[i] + (b[i] - t[i]) * f) for i in range(3)) + (255,)
        s.fill(0, y, w, y + 1, c)
    s.fill(0, 0, w, 1, edge_tl)
    s.fill(0, 0, 1, h, edge_tl)
    s.fill(0, h - 1, w, h, edge_br)
    s.fill(w - 1, 0, w, h, edge_br)
    return s


def frame(w, h, outer, inner, border, dark=None):
    """Hollow selection frame: transparent centre, two-tone rim."""
    s = Sprite(w, h, border)
    rings = [dark, outer, inner] if dark else [outer, inner]
    for i, c in enumerate(rings):
        if c is None:
            continue
        s.fill(i, i, w - i, i + 1, c)
        s.fill(i, h - 1 - i, w - i, h - i, c)
        s.fill(i, i, i + 1, h - i, c)
        s.fill(w - 1 - i, i, w - i, h - i, c)
    return s


def pedestal(w, h, color, max_alpha):
    s = Sprite(w, h, 0)
    cx, cy = (w - 1) / 2, (h - 1) / 2
    for y in range(h):
        for x in range(w):
            d = ((x - cx) / (w / 2)) ** 2 + ((y - cy) / (h / 2)) ** 2
            if d < 1.0:
                a = round(max_alpha * (1.0 - d) ** 0.8)
                s.px(x, y, hexc(color, a))
    return s


CHEVRON = [
    "...##",
    "..##.",
    ".##..",
    "##...",
    ".##..",
    "..##.",
    "...##",
]


def glyph(mirror, light, shade):
    """White chevron with a 1px drop shadow; buttons tint it through the shader colour."""
    s = Sprite(7, 9, 0)
    rows = [r[::-1] for r in CHEVRON] if mirror else CHEVRON
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == "#":
                s.px(x + 2, y + 2, shade)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == "#":
                s.px(x + 1, y + 1, light)
    return s


def corner_flourish(s, gold, gold_mid, gold_dark, inset):
    """Small mirrored L-bracket in each corner (Stoneborn's gilded frame accent)."""
    w, h = s.img.width, s.img.height
    pts = [(0, 0, gold), (1, 0, gold), (2, 0, gold), (3, 0, gold_mid), (0, 1, gold), (0, 2, gold),
           (0, 3, gold_mid), (1, 1, gold_dark), (4, 0, gold_dark), (0, 4, gold_dark)]
    for dx, dy, c in pts:
        s.px(inset + dx, inset + dy, c)
        s.px(w - 1 - inset - dx, inset + dy, c)
        s.px(inset + dx, h - 1 - inset - dy, c)
        s.px(w - 1 - inset - dx, h - 1 - inset - dy, c)


def vanilla():
    black, white = hexc("000000"), hexc("FFFFFF")
    g37, g55, g8b, gc6 = hexc("373737"), hexc("555555"), hexc("8B8B8B"), hexc("C6C6C6")
    sprites = {
        "panel": window(16, 16, black, white, gc6, g55),
        "slot": bevel_box(8, 8, g37, white, g8b),
        "stage": gradient_well(16, 64, "3A3A3A", "121212", g37, white),
        "field": outline_box(8, 8, hexc("A0A0A0"), black),
        "field_focused": outline_box(8, 8, white, black),
        "card": bevel_box(8, 8, white, g8b, hexc("D6D6D6"), corner=hexc("D6D6D6")),
        "divider": Sprite(8, 2, 0, tile=True),
        "scroll_track": bevel_box(8, 8, g37, white, g8b),
        "scroll_thumb": bevel_box(8, 16, white, g55, gc6, border=2),
        "scroll_thumb_hover": bevel_box(8, 16, white, g55, hexc("DADADA"), border=2),
        "tile": bevel_box(8, 8, g37, white, g8b),
        "tile_hover": bevel_box(8, 8, g37, white, hexc("C5C5C5")),
        "tile_selected": frame(9, 9, white, hexc("E0E0E0"), 3, dark=black),
        "badge": outline_box(8, 8, hexc("5000FF", 0x90), hexc("100010", 0xF0), border=2),
        "pedestal": pedestal(48, 10, "000000", 150),
        "glyph_left": glyph(False, white, hexc("3F3F3F")),
        "glyph_right": glyph(True, white, hexc("3F3F3F")),
    }
    d = sprites["divider"]
    d.fill(0, 0, 8, 1, g8b)
    d.fill(0, 1, 8, 2, white)
    # badge needs a 1px solid rim inside the 2px slice so it reads at 12px tall
    b = sprites["badge"]
    b.border = 1
    colors = {
        "title": "#404040", "text": "#404040", "text_muted": "#6B6B6B", "heading": "#2B2B2B",
        "namespace": "#6B6B6B", "power_title": "#2B2B2B", "power_text": "#4A4A4A",
        "empty_title": "#404040", "empty_text": "#6B6B6B", "counter": "#404040",
        "random_pool": "#404040", "random_mark": "#FFD84A",
        "stage_text": "#E0E0E0", "stage_hint": "#A0A0A0",
        "badge_text": "#FFFFFF", "badge_scale": "#AED4FF", "badge_wings": "#B8F5DC", "badge_ghost": "#D9CCFF",
        "field_text": "#E0E0E0", "field_hint": "#707070",
    }
    return sprites, colors, {"text_shadow": False, "stage_text_shadow": True}, None


def stoneborn():
    black = hexc("000000")
    hi, fill, shadow = hexc("675D4E"), hexc("4F473C"), hexc("221E19")
    line, slot = hexc("151310"), hexc("37322A")
    gold, gold_mid, gold_dark, gold_deep = hexc("E0B230"), hexc("BD862B"), hexc("8C6420"), hexc("5C3912")
    well = hexc("0C0B09")
    panel = window(32, 32, black, hi, fill, shadow)
    panel.border = 8
    corner_flourish(panel, gold, gold_mid, gold_dark, 3)
    stage = gradient_well(32, 64, "2A251F", "0C0B09", line, hi, border=3)
    corner_flourish(stage, gold_mid, gold_dark, gold_deep, 1)
    stage.border = 7
    card = bevel_box(16, 16, hexc("4A4337"), shadow, hexc("332E26"), border=3)
    for i in range(16):
        card.px(i, 0, line)
        card.px(i, 15, line)
        card.px(0, i, line)
        card.px(15, i, line)
    card.px(1, 1, gold)
    card.px(2, 1, gold_mid)
    card.px(1, 2, gold_mid)
    sprites = {
        "panel": panel,
        "slot": bevel_box(8, 8, line, hi, slot),
        "stage": stage,
        "field": outline_box(8, 8, gold_dark, well),
        "field_focused": outline_box(8, 8, gold, well),
        "card": card,
        "divider": Sprite(8, 2, 0, tile=True),
        "scroll_track": bevel_box(8, 8, line, hi, well),
        "scroll_thumb": bevel_box(8, 16, gold, gold_deep, gold_dark, border=2),
        "scroll_thumb_hover": bevel_box(8, 16, hexc("F4D46A"), gold_deep, gold_mid, border=2),
        "tile": bevel_box(8, 8, line, hi, slot),
        "tile_hover": bevel_box(8, 8, line, hi, fill),
        "tile_selected": frame(9, 9, gold, gold_mid, 3, dark=black),
        "badge": outline_box(8, 8, gold_dark, hexc("0C0B09", 0xE6)),
        "pedestal": pedestal(48, 10, "000000", 170),
        "glyph_left": glyph(False, hexc("FFFFFF"), hexc("1A1712")),
        "glyph_right": glyph(True, hexc("FFFFFF"), hexc("1A1712")),
    }
    d = sprites["divider"]
    d.fill(0, 0, 8, 1, line)
    d.fill(0, 1, 8, 2, gold_dark)
    # Explicit non-neutral or bright colours: Runecraft Textures' GUI ink shader only
    # rewrites dark neutral greys, so these reach the screen unchanged.
    colors = {
        "title": "#F2D27A", "text": "#EAE2D0", "text_muted": "#B8AC94", "heading": "#E0B230",
        "namespace": "#B8AC94", "power_title": "#F4E7C4", "power_text": "#D8CFBC",
        "empty_title": "#F2D27A", "empty_text": "#B8AC94", "counter": "#EAE2D0",
        "random_pool": "#D8CFBC", "random_mark": "#E0B230",
        "stage_text": "#EAE2D0", "stage_hint": "#B8AC94",
        "badge_text": "#F4E7C4", "badge_scale": "#F2D27A", "badge_wings": "#C9E8B0", "badge_ghost": "#D9CCFF",
        "field_text": "#EAE2D0", "field_hint": "#8E846F",
    }
    conditions = {"packs_enabled": ["file/Runecraft Textures"]}
    return sprites, colors, {"text_shadow": True, "stage_text_shadow": True}, conditions


IMPACT = {
    "impact_pip_empty": [176, 16, 8, 8],
    "impact_pip_low": [184, 16, 8, 8],
    "impact_pip_medium": [192, 16, 8, 8],
    "impact_pip_high": [200, 16, 8, 8],
}


def pack(sprites):
    atlas = Image.new("RGBA", (ATLAS, ATLAS), CLEAR)
    x = y = row_h = 0
    uvs = {}
    for name, s in sprites.items():
        w, h = s.img.size
        if x + w > ATLAS:
            x, y, row_h = 0, y + row_h + 1, 0
        if y + h > ATLAS:
            raise SystemExit("atlas overflow at " + name)
        atlas.paste(s.img, (x, y))
        uvs[name] = [x, y, w, h]
        x += w + 1
        row_h = max(row_h, h)
    return atlas, uvs


def main():
    if len(sys.argv) != 3 or sys.argv[1] not in ("vanilla", "stoneborn"):
        raise SystemExit(__doc__)
    style, root = sys.argv[1], sys.argv[2]
    sprites, colors, flags, conditions = vanilla() if style == "vanilla" else stoneborn()
    atlas, uvs = pack(sprites)

    tex_rel = "textures/gui/theme/%s.png" % style
    out_dir = os.path.join(root, "assets", NAMESPACE)
    os.makedirs(os.path.join(out_dir, "textures", "gui", "theme"), exist_ok=True)
    os.makedirs(os.path.join(out_dir, "gui"), exist_ok=True)
    atlas.save(os.path.join(out_dir, tex_rel))

    theme = {}
    if conditions:
        theme["conditions"] = conditions
    theme["texture"] = "%s:%s" % (NAMESPACE, tex_rel)
    theme["texture_size"] = [ATLAS, ATLAS]
    theme["sprites"] = {}
    for name, s in sprites.items():
        entry = {"uv": uvs[name], "border": s.border}
        if s.tile:
            entry["tile"] = True
        theme["sprites"][name] = entry
    for name, uv in IMPACT.items():
        theme["sprites"][name] = {"texture": "origins:textures/gui/choose_origin.png", "uv": uv, "border": 0}
    theme["colors"] = colors
    theme.update(flags)
    with open(os.path.join(out_dir, "gui", "theme.json"), "w") as fh:
        json.dump(theme, fh, indent=2)
        fh.write("\n")
    print("wrote", os.path.join(out_dir, tex_rel), "and gui/theme.json with", len(theme["sprites"]), "sprites")


if __name__ == "__main__":
    main()
