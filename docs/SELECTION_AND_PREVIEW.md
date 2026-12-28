# Selection GUI & 3D Preview

Origins GUI+ replaces Origins' single 176-pixel book popup with a full-screen, three-zone layout while keeping Origins' underlying screen contracts intact.

## When Origins GUI+ appears

Origins GUI+ hooks into `ScreenEvent.Opening` for two Origins screens:

1. **Origin Selection (`ChooseOriginScreen` → `OriginsPlusChooseScreen`):** Enabled by default (`enableCustomSelectionGui = true`). Appears whenever you first join a world with open layers, use an **Orb of Origin**, or get sent a layer selection screen by a command or mod (when the layer has selectable options).
   - **Mandatory lock preserved:** Just like vanilla Origins (`ChooseOriginScreen.shouldCloseOnEsc() == false`), the selection screen has no Close button and cannot be closed with `Esc`. Pressing `Esc` only clears and unfocuses the search bar if active.
   - **Multi-layer handoff (`OriginsPlusWaitForNextLayerScreen`):** After you click **Choose** (or press `Enter`), Origins GUI+ keeps your completed chooser screen visible as a non-interactive backdrop while waiting for the server's confirmation packet—preventing double-submissions and avoiding blank flickering screens between layers.
   - **Live registry sync:** If Origins' client registry sync finishes slightly after the screen opens, Origins GUI+ checks a layer fingerprint every 20 ticks (`1 second`) and rebuilds the origin list automatically while keeping your current pick highlighted.
2. **View Origin (`ViewOriginScreen` → `OriginsPlusViewScreen`):** Opt-in via `applyToViewOriginScreen = true` in [Configuration](CONFIGURATION.md).
   - Displays one dock tile per origin layer along the bottom, with `(current/total)` in the header when you have multiple layers (or `Your Origins` if no layers are present).
   - Switch between layers with `<` / `>`, `Left` / `Right`, `A` / `D`, or by clicking a tile in the dock. Each layer previews its own chosen origin individually.
   - If a layer currently has no chosen origin (`No Origin Selected`, shown with a Barrier icon) and still offers selectable options, a **Choose Origin** button appears below the details panel so you can open the chooser for that layer directly.
   - Includes a top-right **X** close button (and `Esc` closes normally).

![Origins GUI Plus screenshot showing view origin screen in Minecraft](/screenshots/docs/origins-gui-plus/origins-view-origin-screen.webp "Optional View Origin screen layout with 3D preview, layer switcher, and power cards.")

## Zone 1: Top header bar

![Origins GUI Plus screenshot showing search filter screen in Minecraft](/screenshots/docs/origins-gui-plus/origins-search-filter-screen.webp "Real-time search box and Impact filter in the top header bar.")

The header spans the top of the screen and adapts cleanly to narrow or high-GUI-scale windows:

- **Reserved add-on slot (left):** On `runic_races:race`, Origins GUI+ reserves a top-left header slot and aligns **Runic Races'** `< Back` button inside the bar so it never collides with the title.
- **Layer title & progress:** Shows the active layer prompt (for example, `Choose your Origin`). When a selection flow has multiple layers, it displays `Title (1/2)`, `Title (2/2)`, and so on, truncating cleanly with `...` if the window is narrow.
- **Search bar (`enableSearchAndFilters`):** Real-time case-insensitive filter (up to 64 characters; shortcut `Ctrl+F` or `/`) matching:
  - Origin display name and description
  - Origin namespace ID (e.g. `runic_races`) and formatted pack label (e.g. `Runic Races`)
  - Origin path with underscores treated as spaces (e.g. `high elf` matches `high_elf`)
  - Every visible (non-hidden) power's title and description
- **Impact filter (`enableSearchAndFilters`):** Click **Impact: All** to cycle through `All` → `None` → `Low` → `Medium` → `High` → `All`.
- **Random jump button:** Shown whenever the active layer allows random selection (`allow_random` with a non-empty pool). Clicking **Random** clears any active search or impact filter and jumps straight to the `?` Random tile at the end of the dock.
- **Close (`X`) button:** Shown on the View Origin screen only (never on the Origin Selection screen).

> [!NOTE]
> **Random tile filtering:** The `?` Random entry is only included in the dock when both the search box is empty and the Impact filter is set to `All`. Use the header **Random** button anytime to reset filters and jump straight to it.

## Zone 2: Center stage

The center stage is flanked by `<` and `>` navigation buttons (wrapping around ends when `wrapAroundNavigation = true`, or disabling cleanly at the start/end when `false`) and splits into two columns:

### Left column: Interactive 3D player preview

- **Isolated `PreviewPlayer` stand-in:** Renders a client-only `RemotePlayer` stand-in with a synthetic entity ID (`-9001`). It shares your `GameProfile` (skin, slim/wide arm model, cape, and MCA body) while never being added to the world, never mutating your real player's inventory or attributes, and keeping its floating nametag hidden.
- **Camera & interaction:**
  - Starts at a three-quarter `-22°` yaw angle on a soft stage pedestal.
  - **Drag to rotate:** Click and drag left/right inside the stage for 360° inspection (the `Drag to rotate` footer hint hides after your first drag).
  - **Cursor head tracking:** When not dragging, the preview character's head gently follows your cursor (clamped to `±35°` yaw and `±25°` pitch).
  - **Controls below the stage:**
    - **Spin: On / Off** — Toggles smooth `28°/s` automatic rotation (`autoRotatePreview`).
    - **Armor: Off / On** — Shows or hides armor (`hideArmorInPreviewByDefault`). Hidden by default so skin tints, wings, and overlays are easy to see. *(Exception: on layers where any origin provides starter gear via the `PreviewEquipment` API—such as starter classes—Armor starts **On** automatically so you can see each class's kit.)*
    - **Reset** — Snaps the camera angle back to `-22°`.
- **Apoli & modded visual effects:**
  - **Skin color & translucency (`apoli:model_color`):** Multiplies RGB and alpha values cleanly on the preview model. Opaque RGB tints apply on the `ENTITY` path via shader tinting; translucent origins (`alpha < 0.99`) switch automatically to the `MODEL` path in `AUTO` mode so partial opacity renders cleanly.
  - **Invisibility (`apoli:invisibility`):** Renders ghosted at up to `30%` opacity (`effectiveAlpha`) instead of disappearing completely, respects `render_armor`, and shows a **Ghosted** badge in the top-right corner of the stage.
  - **Elytra wings (`apoli:elytra_flight`):** When `render` is enabled, equips/renders elytra wings (including custom elytra textures when defined) and shows an **Elytra** badge.
  - **Self-glow aura (`apoli:self_glow`):** Draws a tinted outer glow shell at `30%` opacity around the character (defaulting to warm gold when no color is specified; `apoli:entity_glow` is not previewed as a self-aura).
  - **Ambient particles (`apoli:particle` & Townstead `pheno:particle`):** Renders up to 28 scissor-clipped 2D `apoli:particle` motes matching `DustParticleOptions` RGB colors or built-in particle palettes (flame, soul fire, portal, witch, end rod, snowflake, water, heart, sculk, spores, sparks, and more). When Townstead is loaded, `PreviewParticles#render`/`#clear` also draws Townstead ambient root particles (`pheno:particle`) inside the 3D preview stage scissor bounds on the `ENTITY` path across Race, Class, and View Origin screens (cleared on Random `?` or screen close; omitted on `MODEL` fallback).
  - **Scale & height (`Pehkui` / `Runic Races` / `Apugli`):** Smoothly interpolates character size (`0.15x` to `4.0x` clamp), automatically refits extreme sizes (`> 1.35x` or `< 0.45x`) to stay inside the stage frame, and displays a **`Height: X.X blocks (Y.YYx)`** badge (based on a standard `1.8`-block player, compacting to **`Height: X.X blocks`** on narrow stages).
  - **Modded races, equipment & attachments (`Runic Races`, `Townstead Roots`, `MCA Reborn`, `Apugli`, `PreviewEquipment`):** Shows MCA bodies, Townstead race attachments and ambient root particles, Runic Races 3D wings (with a **Wings** badge), Apugli `entity_texture_overlay` / `energy_swirl` effects, and companion starter gear via `PreviewEquipment` (hand items always render on `ENTITY`; armor slots replace your worn armor when provided and obey the **Armor** toggle). See [Compatibility](COMPATIBILITY.md) for details on `AUTO` vs `ENTITY` vs `MODEL` rendering.
  - **Multi-layer inherited look:** When choosing a second or later layer (such as a Class after picking a Race), previously chosen layers remain on the 3D preview—scales multiply (clamped to `0.15x`–`4.0x`), particles and overlays accumulate, and the previewed origin overrides color, invisibility, elytra, self-glow, Runic wings, or Townstead Root when it defines them.
  - **Random preview:** Selecting the `?` Random tile renders a pulsing translucent silhouette behind a golden `?`.

### Right column: Origin details & power cards

![Dark-framed Origin screen inspecting the Phantom origin powers and bottom carousel strip](/screenshots/docs/origins-gui-plus/phantom-origin-powers-screen.webp "Browse every origin and scrollable power breakdown without overlapping text boxes.")

- **Header:** Shows the origin's item icon inside a themed slot (falling back to paper for empty stacks, or populating the local player's skull owner on blank player heads), the bold **Origin Name**, a formatted **Namespace/Pack** subtitle whenever multiple namespaces exist in the layer, and Origins' **3-pip Impact meter** with a hover tooltip (`Impact: None/Low/Medium/High`).
- **Scrollable body:**
  - Renders the origin description cleanly above a divider and a bold **Powers** section (or, for the Random tile, lists all origins currently in the random pool).
  - Lists every non-hidden power inside its own styled card with Origins/Apoli **Badges** (`9×9` icons) in the top-right corner of the card; hovering any badge renders its cycling Origins tooltip.
  - Supports mouse-wheel scrolling (`16 px` per notch), `Up`/`Down` arrow keys (`18 px` per step), clicking anywhere on the scrollbar track, and dragging the scrollbar thumb.
  - Displays a **No matching origins** message with a one-click **Clear Filters** button whenever your search query and Impact filter return zero matches.
- **Choose button:** Anchored below the details panel. Automatically disables with an explanatory tooltip if an unchoosable entry is shown or no origins match your current filters.

## Zone 3: Bottom origin dock

- Displays a horizontal strip of square icon tiles for every matching origin—sorted by **Impact ascending** (`None`, `Low`, `Medium`, `High`) and then **origin order ascending**, with the Random `?` tile at the end when unfiltered and enabled.
- Automatically centers and smoothly scrolls to keep the active selection visible, framed by a highlighted border (`tile_selected`).
- Supports `<` / `>` dock scroll arrows (jumping 3 tiles at a time), horizontal mouse-wheel scrolling anywhere over the dock bar (2 tiles per notch), a `current / total` counter on the right, and screen-clamped hover tooltips showing **Origin Name [Impact]** and the origin's description.

## Responsive layout & GUI scaling

`LayoutMetrics` computes every zone dynamically from the screen's logical dimensions (down to a minimum safe clamp of `360×220`, with the center stage capped at `920 px` wide on ultrawide displays), switching to tighter padding, bar heights, and button widths automatically when logical width `< 500` or height `< 280`. Automated layout tests verify zero overlapping widgets across:

- `427×240` (`854×480` windowed at GUI scale `2`)
- `480×270` (`1920×1080` at GUI scale `4`)
- `640×360` (`1920×1080` at GUI scale `3`)
- `960×540` (`1920×1080` at GUI scale `2`)
- `1920×1080` (4K at GUI scale `2`)
