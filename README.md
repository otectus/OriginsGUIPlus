# Origins GUI+

Client-side overhaul of the **Origins (Forge)** selection screen for **Minecraft 1.20.1 (Forge)**. Origins GUI+ replaces the narrow vanilla origin book window with a clean, responsive three-zone interface that scales from vanilla Origins up to large modpacks with 50+ origins and multiple selection layers.

It is purely client-side (`IGNORESERVERONLY`), submits selections through Origins' standard `C2SChooseOrigin` and `C2SChooseRandomOrigin` packets, and works on any Forge 1.20.1 Origins server without needing to be installed server-side.

## Layout & Features

- **Top Header Bar:** Displays the active layer title and multi-layer step progress (e.g. `Choose your Origin (1/2)`), a real-time search box matching origin names, descriptions, namespaces, and power names/descriptions, an **Impact** filter toggle (`All` / `None` / `Low` / `Medium` / `High`), and a **Random** jump button (when the layer allows random selection). Just like vanilla Origins, the selection screen has no Close button and cannot be escaped; the optional View Origin (`O`) screen includes a top-right `X` close button.
- **Interactive 3D Player Preview (Left Column):**
  - Renders a client-side `PreviewPlayer` stand-in (never added to the world; the real player is never mutated) that faces the camera in a three-quarter view. By default it goes through the game's entity renderer, so MCA player bodies, Townstead Roots race features and ambient root particles, capes, starter preview gear, and other mods' render layers appear as they do in-world; origins that need translucency or texture overlays use an isolated `PlayerModel` renderer instead (see `previewRenderMode`).
  - Supports 360° click-and-drag rotation, idle cursor head-tracking, **Spin** (auto-rotate toggle, on by default), **Armor** (show/hide equipped armor toggle, hidden by default so skin tints and wings stay clear—or automatically enabled on layers whose origins register starter gear via `PreviewEquipment`), and **Reset** camera.
  - Previews Apoli visual powers: `model_color` RGBA tints/translucency, `elytra_flight` wings, `self_glow` aura, ghosted `invisibility` (~30% opacity so the model stays legible), and scissor-clipped ambient `particle` emitters.
  - **Multi-Layer Inherited Preview:** When choosing a second or later layer (such as a Class after picking a Race), previously chosen layers stay on the preview figure (Townstead Root, wings, scale, tint, overlays, and particles) with the currently previewed origin layered on top.
- **Origin Details & Power Cards (Right Column):**
  - Shows the origin icon, name, optional pack/namespace label when multiple namespaces exist, and a 3-pip **Impact** meter with hover tooltip.
  - Separates the origin description from a scrollable list of power cards with full Origins/Apoli **Badge** rendering and hover tooltips, mouse-wheel scrolling and a draggable scrollbar.
  - Anchors a **Choose** button below the panel (disabled with an explanatory tooltip if unchoosable or if no origins match the current filter) and provides a one-click **Clear Filters** button on empty search results.
- **Bottom Origin Icon Dock:**
  - Displays a horizontal strip of all matching origins (plus a `?` Random tile when enabled) with active highlight framing, automatic scroll-centering on selection changes, horizontal wheel scrolling, `<` / `>` dock scroll buttons, a `current / total` counter, and screen-clamped tooltips showing **Origin Name**, colored **Impact** tag, and wrapped **Description**.
- **Smooth Between-Layer Handoff:** Keeps the completed chooser rendered as a non-interactive backdrop (`OriginsPlusWaitForNextLayerScreen`) while waiting for Origins' server confirmation packet, avoiding blank flicker between layers.
- **Responsive Scaling:** Clean non-overlapping layout across GUI scales (`1x`–`4x`, `Auto`) and resolutions from `854x480` windowed up to 4K/ultrawide.
- **Texture-Based, Resource-Pack Themeable:** Every panel, well, card, tile, scrollbar, field and badge is a nine-slice sprite in the vanilla Minecraft style by default; buttons are vanilla buttons, and the impact pips come from Origins' own `choose_origin.png`, so packs that restyle vanilla or Origins carry over. See [Theming](#theming).

## Controls

Origins GUI+ registers no custom keybinds and no commands (it uses Origins' own View Origin keybind, `O` by default).

| Input | Action |
|---|---|
| `Left` / `Right`, or `A` / `D` (search unfocused) | Previous / Next origin (or layer on View Origin screen) |
| `Up` / `Down` | Scroll powers panel |
| `Enter` (search unfocused, non-button focus) | Confirm / Choose highlighted origin |
| `Enter` (search focused) | Unfocus search box without submitting |
| `Ctrl+F`, or `/` (search unfocused) | Focus search box |
| `Esc` | Clear and unfocus search if active; otherwise follows vanilla Origins close rules |
| Drag on 3D preview | Rotate preview model 360° |
| Mouse wheel over powers or dock | Scroll powers list vertically / icon dock horizontally |

## Compatibility & Optional Integrations

- **Vanilla Origins Flows:** `OriginsPlusChooseScreen` subclasses `ChooseOriginScreen`, `OriginsPlusViewScreen` subclasses `ViewOriginScreen`, and `OriginsPlusWaitForNextLayerScreen` subclasses `WaitForNextLayerScreen`—preserving Orb of Origin re-selection, mandatory first-join locks, automatic skipping of empty layers, and multi-layer transitions.
- **Runecraft RPG Suite:**
  - Reserves top-left header space on `runic_races:race` so **Runic Races**' `< Back` button (`OriginBackButtonHandler`) fits cleanly without overlap.
  - Preserves **RunecraftCore**'s `SelectionBridgeClient` and **Runic Classes** multi-layer transitions, retaining chosen race visuals while browsing classes and rendering starter gear registered via `PreviewEquipment`.
  - Previews each race's look: the stand-in shares the player's profile, so **MCA Reborn** draws its villager-style player body, and its own entity id is mapped to the race's **Townstead Roots** Root (`runic_races:<race>` → a Root with the same path, e.g. `ultima:<race>`), so Townstead draws that race's ears, horns, tails, wings, skin overlays, and ambient root particles (`pheno:particle`). Previewing the Root the player already has shows their own customised look.
- **Soft-Compat Visual Previews (zero hard dependencies, guarded via `ModList.get().isLoaded(...)`):**
  - **Runic Races:** Previews racial Pehkui body scales (when Pehkui is installed) and, when Runic Races' own `wings.enabled` client option is on, its articulated 3D racial wings (`WingModel` / `WingType`).
  - **Townstead Roots:** Origin → Root preview mapping as above plus ambient `pheno:particle` root particles inside the 3D `ENTITY` stage. Packs can override or suppress the Root mapping per origin in `assets/<namespace>/originsguiplus/preview_roots.json`: `{"roots": {"mypack:family_elven": "mypack:high_elf", "mypack:some_class": null}}` (`null` disables path-matching so later layers inherit your chosen race's Root or your own live look).
  - **Pehkui:** Previews scale modifiers with a height badge (e.g. `Height: 1.1 blocks (0.60x)`).
  - **Apugli:** Previews `entity_texture_overlay`, `energy_swirl`, and scale powers.

## Configuration

Client config file: `config/originsguiplus-client.toml` (`[general]` section)

| Option | Default | Description |
|---|---|---|
| `enableCustomSelectionGui` | `true` | Replace `ChooseOriginScreen` with Origins GUI+ (`false` falls back to vanilla Origins GUI). |
| `enableSearchAndFilters` | `true` | Show the real-time search box and Impact filter button in the header bar. |
| `wrapAroundNavigation` | `true` | Wrap from the last origin to the first (and vice versa) when navigating. |
| `autoRotatePreview` | `true` | Slowly rotate the 3D preview automatically when idle. |
| `hideArmorInPreviewByDefault` | `true` | Hide equipped armor in the 3D preview by default (layers whose origins provide starter gear via `PreviewEquipment` still open with **Armor: On** automatically). |
| `applyToViewOriginScreen` | `false` | Also replace the in-game View Origin (`O`) screen with Origins GUI+'s 3D preview layout. |
| `previewRenderMode` | `AUTO` | `AUTO`: entity renderer, except origins needing translucency or texture overlays. `ENTITY`: always the entity renderer. `MODEL`: always the isolated player model. Applies immediately on the next frame; if the entity renderer throws, the preview switches to `MODEL` for the session. |

## Theming

The GUI is drawn from `assets/originsguiplus/gui/theme.json` plus its atlas (`textures/gui/theme/vanilla.png`). Every copy of `theme.json` in the resource stack is applied from lowest to highest priority, so a resource pack (or KubeJS `kubejs/assets/`) lists only the sprites and colours it changes:

```json
{
  "conditions": {"packs_enabled": ["file/My Pack"], "mods_loaded": ["somemod"]},
  "texture": "mypack:textures/gui/my_atlas.png",
  "texture_size": [256, 256],
  "sprites": {"panel": {"uv": [0, 0, 32, 32], "border": 8}, "divider": {"uv": [0, 40, 8, 2], "border": 0, "tile": true}},
  "colors": {"title": "#F2D27A", "text": "#EAE2D0"},
  "text_shadow": true,
  "stage_text_shadow": true
}
```

- `conditions` (optional): the layer is skipped unless every listed resource pack id is enabled and every listed mod is loaded.
- `text_shadow` (default `false`) and `stage_text_shadow` (default `true`): control drop shadows on panel text and 3D stage overlay text.
- Sprites: `uv` is `[u, v, width, height]`; `border` is one number or `[left, top, right, bottom]` (corners keep their size, edges and centre stretch, or repeat with `"tile": true`); a sprite may set its own `texture`/`texture_size`; `{"remove": true}` drops an inherited sprite.
- Sprite names: `panel` (fallback for `header`, `details`, `dock`), `stage`, `pedestal`, `slot`, `card`, `divider`, `tile`, `tile_hover`, `tile_selected`, `scroll_track`, `scroll_thumb`, `scroll_thumb_hover`, `field`, `field_focused`, `badge`, `glyph_left`, `glyph_right`, `impact_pip_empty|low|medium|high`, and optional `background` (replaces the vanilla screen background).
- Colours: `title`, `text`, `text_muted`, `heading`, `namespace`, `power_title`, `power_text`, `empty_title`, `empty_text`, `counter`, `random_pool`, `random_mark`, `stage_text`, `stage_hint`, `badge_text`, `badge_scale`, `badge_wings`, `badge_ghost`, `field_text`, `field_hint` (`#RRGGBB` or `#AARRGGBB`).

`tools/generate_gui_theme.py` paints the built-in vanilla atlas and the Stoneborn variant used by Runecraft RPG and writes the matching `theme.json`.

## Documentation

Full player and modpack guides live in [docs/README.md](docs/README.md):

- [Getting Started](docs/GETTING_STARTED.md) — requirements, controls, keyboard shortcuts, and first 10 minutes
- [Selection GUI & 3D Preview](docs/SELECTION_AND_PREVIEW.md) — three-zone layout, search & Impact filters, 3D preview controls, power cards, and dock
- [Configuration](docs/CONFIGURATION.md) — `originsguiplus-client.toml` options, `previewRenderMode`, reload timing, and zero-commands note
- [Compatibility](docs/COMPATIBILITY.md) — client-only server support, Origins flow preservation, and soft-compat visual integrations
- [Pack Authors](docs/PACK_AUTHORS.md) — `theme.json` schema, `preview_roots.json` overrides, language overrides, `PreviewEquipment` API, and modpack notes
- [FAQ & Troubleshooting](docs/FAQ.md) — common questions, renderer fallback messages, theme troubleshooting, and bug reports

## Requirements & Building

- **Latest Published Release:** `0.1.2` for Minecraft `1.20.1` (Forge).
- **Requires:** Minecraft `1.20.1`, Java `17`, Forge `47+`, **Origins (Forge)** `1.10+` (client-side only).
- **Local Build Setup:** Place the required dependency jars (`origins-forge-1.20.1-1.10.0.9-all.jar`, `apoli-forge-1.20.1-2.9.0.8.jar`, `calio-forge-1.20.1-1.11.0.5.jar`, `additionalentityattributes-forge-1.4.0.5+1.20.1.jar`) in `Dependencies/` and run:
  ```bash
  ./gradlew test build
  ```
  The reobfuscated output jar is written to `build/libs/originsguiplus-<version>.jar`.
