# Origins GUI+

**See what you are choosing.** Origins GUI+ is a purely client-side overhaul of the **Origins (Forge)** selection screen for **Minecraft 1.20.1**, replacing the cramped vanilla book interface with a modern three-zone layout featuring a live 3D character preview, real-time search and Impact filters, styled power cards, and a scrollable bottom icon dock.

Designed to feel crisp whether a pack has 9 vanilla origins or 50+ origins across multiple layers.

## What It Changes

- **Top Header Bar:** Displays the active layer and your progress across multi-layer setups (e.g. `Choose your Origin (1/2)` → `Choose your Class (2/2)`), alongside a real-time search box (searches origin names, descriptions, packs, and power names/descriptions), an **Impact** filter cycle button (`All` / `None` / `Low` / `Medium` / `High`), and a quick **Random** button when the layer permits random selection.
- **Scrollable Power Cards:** Cleanly separates the origin's summary from its powers, renders full **Origins/Apoli Badges** with hover tooltips, and supports smooth mouse-wheel scrolling, `Up`/`Down` keys, and a draggable scrollbar.
- **Bottom Origin Icon Dock:** Shows every matching origin along the bottom of the screen (including a distinct `?` tile for Random), highlights and auto-centers the active pick, scrolls smoothly with the mouse wheel or dock arrows when overflowing, and displays non-clipping **Name + Impact + Description** tooltips on hover.
- **Optional View Origin Overhaul:** Can also enhance the in-game View Origin (`O`) screen via client config (`applyToViewOriginScreen = true`).

## Interactive 3D Visual Preview

Browse origins with a live 3D preview of your own character—drawn by the game's own renderer, so modded bodies, race features and cosmetics show, without ever touching your real player's attributes, inventory, or gameplay state:

- **Rotate & Inspect:** Click and drag 360° around your character (with subtle cursor-following head tilt when idle), toggle **Spin** (auto-rotate, on by default), toggle **Armor** visibility on or off to inspect skins and wings underneath your gear (layers providing starter gear via `PreviewEquipment` start with Armor on automatically), or hit **Reset** camera.
- **Multi-Layer Inherited Preview:** Choosing a later layer (such as a Class after picking a Race) retains your previously chosen layers' appearance—Townstead Roots, wings, scale, tint, overlays, and particles—underneath the currently previewed origin.
- **Origins / Apoli Effects:** Previews `model_color` skin tints and translucency, `elytra_flight` wings, `self_glow` auras, ghosted `invisibility` (rendered semi-transparent so you can still see your character), and ambient `particle` effects inside the preview frame.
- **Modded Visual Soft-Compat (zero extra dependencies required):**
  - **Pehkui:** Scales the preview proportionally, and displays a height badge (e.g. `Height: 1.1 blocks (0.60x)`).
  - **Runic Races:** Previews racial body scales and, when Runic Races' wings are enabled, its articulated 3D racial wings.
  - **Townstead Roots & MCA Reborn:** Shows each race's ears, horns, tails, wings, skin overlays, and ambient root particles (`pheno:particle`) on your MCA body before you pick it.
  - **Apugli:** Previews `entity_texture_overlay`, `energy_swirl`, and scale powers.

## Built for Large Modpacks & Runecraft RPG

- **Purely Client-Side:** Needs to be installed only on the client. Connects smoothly to any Forge 1.20.1 Origins server and submits all selections through Origins' standard packets.
- **Preserves Vanilla & Modded Selection Flows:** Respects mandatory first-join selection (cannot be bypassed with `Esc`), Orb of Origin re-selection, smooth between-layer confirmation handoffs without blank flicker, **Runic Races**' `< Back` button, **Runic Classes** starter-gear previews (`PreviewEquipment`), and **RunecraftCore**'s selection bridge.
- **Renderer Fallback:** If another mod's render layer fails in the preview, it switches to an isolated player model for the session; `previewRenderMode = "MODEL"` forces that model everywhere.
- **Resource-Pack Themeable:** Texture-based, vanilla-styled panels by default; packs restyle every surface and text colour through `assets/originsguiplus/gui/theme.json`.

## Keyboard Shortcuts

- `Left` / `Right` (or `A` / `D` when search is unfocused): Switch to previous / next origin
- `Up` / `Down`: Scroll the powers list
- `Enter` (when search is unfocused): Choose the highlighted origin (when search is focused: unfocus search without submitting)
- `Ctrl+F` or `/`: Focus the search bar
- `Esc`: Clears search first if focused or non-empty; otherwise follows vanilla Origins close rules

## Client Configuration (`config/originsguiplus-client.toml`)

- `enableCustomSelectionGui` (default `true`) — Toggle back to the vanilla Origins GUI anytime
- `enableSearchAndFilters` (default `true`) — Show or hide the search box and Impact filter
- `wrapAroundNavigation` (default `true`) — Wrap around at the start/end of the origin list
- `autoRotatePreview` (default `true`) — Slowly spin the 3D preview when idle
- `hideArmorInPreviewByDefault` (default `true`) — Hide worn armor in the preview by default (layers with `PreviewEquipment` starter gear still open with Armor on)
- `applyToViewOriginScreen` (default `false`) — Apply the 3D preview layout to the View Origin (`O`) screen
- `previewRenderMode` (default `"AUTO"`, values `AUTO` / `ENTITY` / `MODEL`) — Control whether the 3D preview uses Minecraft's entity renderer, the isolated player model, or automatic selection with session fallback

---

**Requires:** Minecraft `1.20.1` · Java `17` · Forge `47+` · **Origins (Forge) `1.10+`** (client-side only).  
**Optional Visual Support:** Pehkui · Runic Races · Townstead Roots · MCA Reborn · Apugli.
