# FAQ & Troubleshooting

## Installation & multiplayer

**Do dedicated servers need Origins GUI+ installed?**
No. Origins GUI+ is strictly client-side (`IGNORESERVERONLY`). Only players who want the enhanced UI need it in their client `mods/` folder, and it submits choices using standard Origins packets.

**Can I add or remove Origins GUI+ on an existing world?**
Yes. Origins GUI+ stores no world, chunk, or player NBT data. Adding or removing the jar never affects saved worlds or existing origin choices.

**How do I temporarily go back to the vanilla Origins selection screen?**
Open `config/originsguiplus-client.toml` and set `enableCustomSelectionGui = false`. You do not need to uninstall the mod.

---

## Selection & View Origin screens

**Why doesn't `Esc` close the Origin selection screen?**
Vanilla Origins forbids escaping a mandatory origin choice (such as first join or after using an Orb of Origin). Inside Origins GUI+, pressing `Esc` first clears and unfocuses the search box if it is focused or has text; pressing `Esc` again hands off to Origins' default rule, which keeps mandatory screens open until you select an origin.

**Why isn't the `?` Random tile showing up when I search or filter?**
The Random tile is only displayed in the bottom dock when both the search bar is empty and the Impact filter is set to `Impact: All` (and only if the active layer enables `allow_random` with a non-empty pool). Click **Random** in the header bar anytime to clear active filters and jump straight to the Random tile.

**Why does my View Origin (`O`) screen still look like vanilla Origins?**
By default, `applyToViewOriginScreen` is `false`. Open `config/originsguiplus-client.toml`, set `applyToViewOriginScreen = true`, and reopen the View Origin screen (`O`).

**Why doesn't `Enter` immediately choose an origin while I'm typing in search?**
While the search box is focused, pressing `Enter` unfocuses the search bar first so you don't accidentally lock in an origin while finishing a search query. Press `Enter` a second time (or click **Choose**) to submit your choice.

---

## 3D preview & compatibility

**Why isn't my equipped armor showing in the 3D preview?**
`hideArmorInPreviewByDefault` defaults to `true` (**Armor: Off**) so skin tints, wings, and body features are easy to inspect. Click the **Armor: Off** button below the 3D stage (or set `hideArmorInPreviewByDefault = false` in `config/originsguiplus-client.toml`) to show worn armor. *(Exceptions: layers whose origins define starter gear via `PreviewEquipment` automatically open with **Armor: On**; origins with `apoli:invisibility` that disable `render_armor` still hide armor when invisible.)*

**Why are my MCA body, Townstead ears/horns/tails/root particles, starter class gear, or capes missing on certain origins?**
Under `previewRenderMode = "AUTO"` (the default), Origins GUI+ uses Minecraft's full `ENTITY` renderer for normal origins, and switches to the isolated `MODEL` renderer for origins that need translucency (`model_color` alpha `< 0.99`), `apoli:invisibility`, or Apugli texture overlays/swirls—because vanilla's entity renderer does not cleanly tint/ghost all third-party layers. Townstead ambient root particles (`pheno:particle` via `PreviewParticles#render`/`#clear`, cleared on Random `?` and screen close) and `PreviewEquipment` starter gear only apply on the `ENTITY` render path (`MODEL` fallback renders the real player's worn gear without root particles). You can test `previewRenderMode = "ENTITY"` in `config/originsguiplus-client.toml`, though translucent or overlay origins may lose their partial-alpha effect in `ENTITY` mode.

**My log says `Entity preview rendering failed; using the model preview for this session`. What happened?**
Another mod's entity render layer threw an exception while drawing the `PreviewPlayer` stand-in inside the GUI. Origins GUI+ caught the error to prevent a crash and automatically switched to the safe `MODEL` path for the rest of your game session. Check `logs/latest.log` for the stack trace right below that message, and set `previewRenderMode = "MODEL"` if you want to keep third-party render layers bypassed permanently.

**Why don't my Runic Races wings appear in the preview?**
Origins GUI+ checks Runic Races' own client setting (`[wings] enabled` in `config/runic_races/runic_races-client.toml`). When `enabled = false` (for example in modpacks where Townstead Roots provides wings instead), Runic Races' own wing model stays hidden in the preview to match in-world rendering. Runic Races wings are also hidden when the previewed origin renders an Elytra (`apoli:elytra_flight` with `render: true`, or wearing a chest Elytra) or has `apoli:invisibility`.

---

## Resource packs & theming

**My custom `theme.json` or `preview_roots.json` isn't taking effect.**
Check the following:
1. Reload resource packs in-game with `F3+T` (or ensure your pack is enabled in **Options → Resource Packs**).
2. If your `theme.json` uses `"conditions"`, verify every listed `mods_loaded` mod ID is loaded and every `packs_enabled` pack ID matches Minecraft's exact internal pack ID (typically `"file/<folder or zip name>"`).
3. Inspect `logs/latest.log` for `Skipping malformed Origins GUI+ theme layer` or `Skipping malformed ... preview_roots.json`. Common mistakes include invalid JSON syntax, missing `"texture"` on both the layer and a sprite, `uv` width/height `<= 0`, or horizontal/vertical borders (`left + right` / `top + bottom`) exceeding a sprite's UV width or height.
4. Remember that `theme.json` sprites with their own `"texture"` override default `texture_size` to `[256, 256]` unless `"texture_size"` is also specified on that sprite.

---

## Reporting a bug

When reporting an issue, please include:

1. Your **Minecraft** (`1.20.1`), **Forge**, **Origins**, and **Origins GUI+** (`0.1.2`) versions.
2. Whether any soft-compat mods (**Runic Races**, **Townstead**, **MCA Reborn**, **Pehkui**, **Apugli**) or shader mods (**Embeddium**, **Oculus**) are installed.
3. Your `config/originsguiplus-client.toml` file (and custom `theme.json` / `preview_roots.json` if using a resource pack).
4. Your `logs/latest.log` (especially any `[OriginsGUI+]` warnings or errors) and your GUI scale / window resolution if reporting a layout issue.
