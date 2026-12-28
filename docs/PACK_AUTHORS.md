# Pack Authors

Origins GUI+ is **client-side only**, ships **zero datapack files**, and lets modpack authors and resource-pack creators restyle every UI surface, customize Townstead Root preview mappings, override text strings, or register starter-gear previews for custom layers.

## Modpack integration

- **Distribution:** Include `originsguiplus` in client modpack exports. Dedicated server packs do not need it (though keeping it on a server is harmless due to `IGNORESERVERONLY`).
- **Pre-configured client defaults:** Because `originsguiplus-client.toml` is a `CLIENT` config (`ModConfig.Type.CLIENT`), Forge does not read it from `defaultconfigs/`. Place your customized `originsguiplus-client.toml` directly inside your modpack's `config/` directory (for example, to enable `applyToViewOriginScreen = true` by default).
- **Datapacks:** Origins GUI+ ships no recipes, tags, advancements, loot tables, or origin JSONs. Every Origins/Apoli datapack works automatically, and Origins GUI+ inspects non-hidden powers, Badges, and visual powers dynamically on the client.
- **Live resource reload (`F3+T`):** Both GUI themes (`theme.json`) and Townstead Root mappings (`preview_roots.json`) reload live in-game when pressing `F3+T`.

---

## Resource-pack GUI theming (`theme.json`)

Every panel, well, card, dock tile, scrollbar, text field, badge plate, pedestal, and chevron glyph is drawn from `assets/originsguiplus/gui/theme.json` using nine-slice sprites.

- **Resource pack format:** Use `"pack_format": 15` for Minecraft `1.20.1`.
- **Layered stacking (partial overrides):** `GuiThemeLoader` reads **every** `assets/originsguiplus/gui/theme.json` across the resource stack from lowest priority (built-in mod defaults) to highest priority (top resource packs / KubeJS `kubejs/assets/`). A pack only needs to specify the keys it overrides—omitted sprites and colors inherit from lower layers.
- **Vanilla & Origins pack inheritance:** Standard buttons (`Choose`, `Random`, `Impact`, `Spin`, `Armor`, `Reset`, `Clear Filters`, `X`, and arrow button frames) use Minecraft's vanilla `Button` widget (`widgets.png`), and `impact_pip_*` sprites point to `origins:textures/gui/choose_origin.png` by default—so resource packs that restyle vanilla Minecraft or Origins apply automatically unless overridden.

### `theme.json` schema

| Key | Type | Notes |
|---|---|---|
| `conditions` | Object *(optional)* | Skips this layer unless **all** conditions pass:<br>- `packs_enabled`: list of pack IDs (e.g. `["file/My Pack.zip"]` or `["file/My Pack"]`)<br>- `mods_loaded`: list of mod IDs (e.g. `["runic_races"]`) |
| `texture` | `ResourceLocation` string | Default texture atlas for sprites declared in this layer (e.g. `"mypack:textures/gui/atlas.png"`). |
| `texture_size` | `[width, height]` | Pixel dimensions of `texture` (default `[256, 256]`). |
| `sprites` | Object | Map of sprite names to sprite definitions (or `{"remove": true}` to delete an inherited sprite). |
| `colors` | Object | Map of color slot keys to `#RRGGBB`, `#AARRGGBB`, `0xRRGGBB`, or `0xAARRGGBB` hex strings. |
| `text_shadow` | Boolean | Whether panel text (`title`, `text`, power cards, counter) draws with a drop shadow. Default: `false`. |
| `stage_text_shadow` | Boolean | Whether stage overlay text (`stage_text`, `stage_hint`, stage badges) draws with a drop shadow. Default: `true`. |

### Sprite definition fields

| Field | Type | Notes |
|---|---|---|
| `uv` | `[u, v, width, height]` | Required (unless `"remove": true`). Must have `width > 0` and `height > 0`. |
| `border` | Integer or `[left, top, right, bottom]` | Nine-slice border inset in pixels (default `0`). Must satisfy `left + right <= width` and `top + bottom <= height`. |
| `tile` | Boolean | Default `false`. When `true`, center/edge slices repeat instead of stretching (ideal for `divider`). |
| `texture` | `ResourceLocation` string | Optional per-sprite atlas override. Note: if a sprite overrides `texture` without setting `texture_size`, its `texture_size` defaults to `[256, 256]`. If neither the sprite nor its enclosing `theme.json` layer specifies `texture`, that theme layer is skipped as malformed. |
| `texture_size` | `[width, height]` | Optional per-sprite texture dimensions. |
| `remove` | Boolean | Set `{"remove": true}` to remove an inherited sprite (useful for clearing optional sprites like `background`). |

### All sprite names and fallbacks

| Sprite key | Fallback chain | Purpose |
|---|---|---|
| `panel` | — | Generic panel frame (default fallback for `header`, `details`, `dock`) |
| `header` | `panel` | Top header bar container |
| `details` | `panel` | Right-column details panel container |
| `dock` | `panel` | Bottom origin dock container |
| `slot` | — | Recessed icon slot box behind the origin icon |
| `card` | `slot` | Background plate for each power card |
| `stage` | — | Dark well behind the 3D player preview |
| `pedestal` | — | Soft shadow ellipse under the preview character's feet |
| `field` | — | Search input box border/background (unfocused) |
| `field_focused` | `field` | Search input box border/background (focused) |
| `divider` | — | Horizontal rule between description and powers (`tile: true` recommended) |
| `scroll_track` | `slot` | Powers panel scrollbar track |
| `scroll_thumb` | — | Powers panel draggable scrollbar thumb |
| `scroll_thumb_hover` | `scroll_thumb` | Powers panel scrollbar thumb when hovered or dragged |
| `tile` | `slot` | Dock icon tile background |
| `tile_hover` | `tile` → `slot` | Dock icon tile when hovered |
| `tile_selected` | — | Hollow highlight border drawn around the selected dock tile |
| `badge` | — | Background plate for stage badges (`Height`, `Ghosted`, `Wings`, `Elytra`) |
| `glyph_left` | — | Left chevron icon rendered inside `<` navigation/dock buttons |
| `glyph_right` | — | Right chevron icon rendered inside `>` navigation/dock buttons |
| `impact_pip_empty` | — | Empty Impact meter pip (`origins:textures/gui/choose_origin.png` by default) |
| `impact_pip_low` | — | Low Impact filled pip |
| `impact_pip_medium` | — | Medium Impact filled pip |
| `impact_pip_high` | — | High Impact filled pip |
| `background` | *(none)* | Optional full-screen backdrop drawn instead of Minecraft's default dirt/dimmed background |

### All 20 color slots (`ThemeColor`)

| Key | Default | Used for |
|---|---|---|
| `title` | `#404040` | Header bar layer title and Details panel origin name |
| `text` | `#404040` | Origin description body text |
| `text_muted` | `#6B6B6B` | Muted messages (`No special powers.`) |
| `heading` | `#2B2B2B` | `Powers` section heading |
| `namespace` | `#6B6B6B` | Pack/namespace subtitle when multiple namespaces exist |
| `power_title` | `#2B2B2B` | Power card titles |
| `power_text` | `#4A4A4A` | Power card descriptions |
| `empty_title` | `#404040` | `No matching origins` heading |
| `empty_text` | `#6B6B6B` | `Try clearing your search query or impact filter.` subtitle |
| `counter` | `#404040` | Bottom dock `X / N` counter |
| `random_pool` | `#404040` | List of origins inside the Random pool |
| `random_mark` | `#FFD84A` | `?` overlay on the Random tile and Random preview stage |
| `stage_text` | `#E0E0E0` | General stage overlay text |
| `stage_hint` | `#A0A0A0` | `Drag to rotate` hint at the bottom of the preview stage |
| `badge_text` | `#FFFFFF` | Default stage badge text color |
| `badge_scale` | `#AED4FF` | `Height: ...` stage badge text color |
| `badge_wings` | `#B8F5DC` | `Wings` / `Elytra` stage badge text color |
| `badge_ghost` | `#D9CCFF` | `Ghosted` stage badge text color |
| `field_text` | `#E0E0E0` | Search box typed text |
| `field_hint` | `#707070` | Search box placeholder hint (`Search origins or powers...`) |

> [!TIP]
> **Procedural atlas generator:** The source repository includes `tools/generate_gui_theme.py` (Python + Pillow), which paints both the built-in `vanilla` theme and a conditional gilded `stoneborn` theme (used with Runecraft Textures) and writes matching `theme.json` UVs automatically.

### Copy-pasteable theme override example

Create a resource pack folder (or place assets under `kubejs/assets/originsguiplus/`):

**`pack.mcmeta`**

```json
{
  "pack": {
    "pack_format": 15,
    "description": "Custom Origins GUI+ Theme"
  }
}
```

**`assets/originsguiplus/gui/theme.json`**

```json
{
  "conditions": {
    "mods_loaded": ["originsguiplus"]
  },
  "texture": "originsguiplus:textures/gui/theme/custom_atlas.png",
  "texture_size": [256, 256],
  "sprites": {
    "panel": {
      "uv": [0, 0, 32, 32],
      "border": 8
    },
    "card": {
      "uv": [33, 0, 16, 16],
      "border": 3
    },
    "divider": {
      "uv": [50, 0, 8, 2],
      "border": 0,
      "tile": true
    }
  },
  "colors": {
    "title": "#F2D27A",
    "heading": "#E0B230",
    "text": "#EAE2D0",
    "power_title": "#F4E7C4",
    "power_text": "#D8CFBC"
  },
  "text_shadow": true,
  "stage_text_shadow": true
}
```

---

## Townstead Root preview mappings (`preview_roots.json`)

When **Townstead Roots** is installed, Origins GUI+ automatically matches an origin ID to a Townstead Root sharing the same path (for example, `runic_races:high_elf` → `ultima:high_elf`). Modpacks that rename origins, group families, or have non-race class layers can override or disable this mapping in:

`assets/<any_namespace>/originsguiplus/preview_roots.json`

Higher-priority resource packs win per origin ID. Setting an origin's value to `null` (or `""`) disables automatic path-matching for that origin: on a later layer (such as a class layer), the preview preserves your already-chosen race layer's inherited Root (`InheritedLook`), or falls back to the player's own live Townstead look if no other chosen layer maps to a Root.

### Copy-pasteable `preview_roots.json` example

```json
{
  "roots": {
    "mypack:forest_elf": "ultima:high_elf",
    "mypack:family_elven": "ultima:high_elf",
    "mypack:vanguard_class": null
  }
}
```

---

## Language overrides (`en_us.json`)

Override any screen label, button text, tooltip, or badge string via `assets/originsguiplus/lang/en_us.json`:

```json
{
  "gui.originsguiplus.layer_progress": "%s (%s/%s)",
  "gui.originsguiplus.search.placeholder": "Search origins or powers...",
  "gui.originsguiplus.filter.impact.all": "Impact: All",
  "gui.originsguiplus.filter.impact.value": "Impact: %s",
  "gui.originsguiplus.filter.impact.tooltip": "Filter origins by impact level (click to cycle)",
  "gui.originsguiplus.random.button": "Random",
  "gui.originsguiplus.random.tooltip": "Jump to the Random origin selection",
  "gui.originsguiplus.random.name": "Random",
  "gui.originsguiplus.random.description": "You will be assigned a random origin from the available pool:",
  "gui.originsguiplus.close": "X",
  "gui.originsguiplus.close.tooltip": "Close",
  "gui.originsguiplus.nav.previous": "Previous origin",
  "gui.originsguiplus.nav.next": "Next origin",
  "gui.originsguiplus.dock.scroll_left": "Scroll origins left",
  "gui.originsguiplus.dock.scroll_right": "Scroll origins right",
  "gui.originsguiplus.choose": "Choose",
  "gui.originsguiplus.choose.unchoosable": "This origin cannot be chosen.",
  "gui.originsguiplus.choose.none_matching": "No matching origin is currently selected.",
  "gui.originsguiplus.preview.auto_rotate.on": "Spin: On",
  "gui.originsguiplus.preview.auto_rotate.off": "Spin: Off",
  "gui.originsguiplus.preview.auto_rotate.tooltip": "Toggle slow automatic preview rotation",
  "gui.originsguiplus.preview.armor.show": "Armor: On",
  "gui.originsguiplus.preview.armor.hide": "Armor: Off",
  "gui.originsguiplus.preview.armor.tooltip": "Show or hide equipped armor in the 3D preview",
  "gui.originsguiplus.preview.reset": "Reset",
  "gui.originsguiplus.preview.reset.tooltip": "Reset preview camera angle",
  "gui.originsguiplus.preview.drag_hint": "Drag to rotate",
  "gui.originsguiplus.preview.height_badge": "Height: %s blocks (%sx)",
  "gui.originsguiplus.preview.height_badge.short": "Height: %s blocks",
  "gui.originsguiplus.preview.ghosted_badge": "Ghosted",
  "gui.originsguiplus.preview.wings_badge": "Wings",
  "gui.originsguiplus.preview.elytra_badge": "Elytra",
  "gui.originsguiplus.details.powers_header": "Powers",
  "gui.originsguiplus.details.no_powers": "No special powers.",
  "gui.originsguiplus.details.impact_tooltip": "Impact: %s",
  "gui.originsguiplus.empty.title": "No matching origins",
  "gui.originsguiplus.empty.subtitle": "Try clearing your search query or impact filter.",
  "gui.originsguiplus.empty.clear": "Clear Filters",
  "gui.originsguiplus.view.title": "Your Origins",
  "gui.originsguiplus.view.none_title": "No Origin Selected",
  "gui.originsguiplus.view.none_description": "You have not chosen an origin on this layer yet.",
  "gui.originsguiplus.view.choose_button": "Choose Origin"
}
```

---

## Mod developer API: `PreviewEquipment`

Add-on mods that introduce class origins or starter kits can dress the 3D preview using `com.otectus.originsguiplus.api.PreviewEquipment` during `FMLClientSetupEvent`:

- Register a `PreviewEquipment.Provider` via `PreviewEquipment.register(originId -> ...)`.
- Return a `Map<EquipmentSlot, ItemStack>` (or `null` / empty map when your provider does not handle that origin). Providers are queried in registration order and the first non-empty map wins. Returned `ItemStack` instances are not copied, and runtime exceptions from a provider are caught and logged (`[OriginsGUI+] A preview equipment provider failed for ...`) without crashing the screen.
- **Behavior:**
  - `PreviewEquipment` dressing applies on the `ENTITY` render path (`MODEL` fallback renders the real player's worn gear instead).
  - `MAINHAND` and `OFFHAND` items always display on the preview figure.
  - When a returned map includes any armor slot (`HEAD`, `CHEST`, `LEGS`, `FEET`), those slots replace the player's own worn armor (leaving unspecified armor slots empty) and obey the **Armor: On / Off** toggle. If a map provides only hand items (`MAINHAND`/`OFFHAND`), the player's own worn armor continues to obey the **Armor** toggle.
  - Any selection layer containing at least one origin with a non-empty `PreviewEquipment` map automatically initializes with **Armor: On** so starter gear is immediately visible.

---

## World upgrades and safe removal

- **Adding mid-world:** Completely safe at any time. No world data, datapack registries, or player saves are modified.
- **Removing Origins GUI+:** Completely safe at any time. Removing the jar reverts selection and View Origin screens back to Origins' built-in screens immediately; you may optionally delete `config/originsguiplus-client.toml`.
