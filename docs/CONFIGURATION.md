# Configuration

Origins GUI+ uses a single **client-side** configuration file. Because every feature is purely visual and local to your client, there is no common or server config file.

> [!NOTE]
> **Commands & Keybinds:** This mod adds **no commands** and **no custom keybinds**. Origins' own commands (such as `/origin gui`) and View Origin keybind (`O` by default) still trigger Origins' screens, which Origins GUI+ upgrades automatically when enabled.

## Config file location and reloading

| File | Side | Path | When changes apply |
|---|---|---|---|
| **Client config** | Client only | `config/originsguiplus-client.toml` | `previewRenderMode`: immediately on next frame; `wrapAroundNavigation`: immediately on next click/keypress; `enableSearchAndFilters`: next screen open or window resize; screen replacement & default toggle options: next time the selection or view screen opens |

> [!NOTE]
> **`defaultconfigs/` note:** Forge's `defaultconfigs/` folder only applies to `SERVER` configs (`<world>/serverconfig/`). Because Origins GUI+ registers only a `CLIENT` config (`ModConfig.Type.CLIENT`), modpacks should place a pre-configured `originsguiplus-client.toml` directly inside the pack's `config/` folder instead.

## `[general]` options

All options live under the `[general]` section of `config/originsguiplus-client.toml`:

| Key | Type / Allowed Values | Default | Effect |
|---|---|---|---|
| `enableCustomSelectionGui` | Boolean (`true` / `false`) | `true` | Replaces Origins' default `ChooseOriginScreen` with Origins GUI+'s three-zone selection screen. Set `false` to revert to the vanilla Origins selection GUI without uninstalling the mod. |
| `enableSearchAndFilters` | Boolean (`true` / `false`) | `true` | Shows the real-time search box and **Impact** cycle filter button in the top header bar. |
| `wrapAroundNavigation` | Boolean (`true` / `false`) | `true` | When `true`, stepping past the last origin (or clicking `<` on the first origin) wraps around to the opposite end of the list. When `false`, navigation clamps at the ends and disables the `<` / `>` button at boundaries. |
| `autoRotatePreview` | Boolean (`true` / `false`) | `true` | Starts the 3D character preview with **Spin: On** (`28°/s` idle rotation). You can still toggle **Spin** temporarily inside each open screen. |
| `hideArmorInPreviewByDefault` | Boolean (`true` / `false`) | `true` | Starts the 3D preview with **Armor: Off** so skin tints, overlays, and wings are clearly visible. *(Layers whose origins define starter gear via `PreviewEquipment` still open with **Armor: On** automatically so starter kits remain visible.)* |
| `applyToViewOriginScreen` | Boolean (`true` / `false`) | `false` | When `true`, also replaces the in-game View Origin (`O`) screen (`ViewOriginScreen`) with Origins GUI+'s 3D preview and layer dock layout. |
| `previewRenderMode` | Enum (`AUTO`, `ENTITY`, `MODEL`) | `"AUTO"` | Controls which renderer draws the 3D preview character (see details below). |

### `previewRenderMode` values

| Value | Behavior | Best used for |
|---|---|---|
| `"AUTO"` *(default)* | Uses Minecraft's full entity renderer (`ENTITY`) for normal origins so modded bodies, race attachments, capes, and equipment show as in-world, and automatically uses the isolated `PlayerModel` renderer (`MODEL`) for origins that require translucency (`alpha < 0.99`), `apoli:invisibility`, Apugli texture overlays/swirls, or the `?` Random silhouette. | Virtually all setups and modpacks (recommended). |
| `"ENTITY"` | Always attempts to render origins (except the Random silhouette) through the game's entity renderer. | Testing third-party render layers on translucent/overlay origins. |
| `"MODEL"` | Always renders using the isolated vanilla `PlayerModel` (with vanilla armor, elytra, Apoli effects, and Runic Races wings), bypassing third-party entity render layers. | Troubleshooting crashes or visual glitches caused by another mod's player render layer. |

> [!IMPORTANT]
> **Automatic session fallback:** If the `ENTITY` path throws an exception from another mod's render layer, Origins GUI+ catches it cleanly, logs `[OriginsGUI+] Entity preview rendering failed; using the model preview for this session`, and switches to `MODEL` for the remainder of that game session without crashing.

## Complete default `originsguiplus-client.toml`

```toml
[general]
	#Replace Origins' default ChooseOriginScreen with Origins GUI+. Set false to fall back to vanilla Origins GUI.
	enableCustomSelectionGui = true
	#Show the real-time search box and Impact filter toggle in the header bar.
	enableSearchAndFilters = true
	#Wrap around from the last origin to the first (and vice versa) when navigating with arrows or keys.
	wrapAroundNavigation = true
	#Slowly rotate the 3D player preview automatically when idle (the Spin button toggles it per screen).
	autoRotatePreview = true
	#Hide equipped armor in the 3D preview by default so skin tints, overlays, and wings remain clearly visible.
	hideArmorInPreviewByDefault = true
	#Also replace the in-game View Origin (O) screen with Origins GUI+'s 3D preview layout.
	applyToViewOriginScreen = false
	#How the 3D preview draws the player.
	#AUTO: the game's entity renderer, so MCA player bodies, Townstead race features (ears, horns, tails, skin) and other mods' layers appear;
	#      origins that need translucency or Apugli texture overlays use the isolated model renderer instead.
	#ENTITY: always the entity renderer. MODEL: always the isolated vanilla player model.
	#If the entity renderer throws, the preview switches to MODEL for the rest of the session.
	#Allowed Values: AUTO, ENTITY, MODEL
	previewRenderMode = "AUTO"
```
