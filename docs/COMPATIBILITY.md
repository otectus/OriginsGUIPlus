# Compatibility

Origins GUI+ is designed as a drop-in client enhancement for Forge `1.20.1` modpacks. All optional mod bridges have **zero compile-time or hard runtime dependencies**—they activate only when `ModList.get().isLoaded(...)` detects the target mod.

## Client/server side & network behavior

- **Client-only (`IGNORESERVERONLY`):** `OriginsGuiPlusMod` registers `IExtensionPoint.DisplayTest.IGNORESERVERONLY` and `displayTest="IGNORE_ALL_VERSION"` in `mods.toml`. Dedicated servers do not need Origins GUI+ installed, and clients with Origins GUI+ can join any Forge `1.20.1` Origins server.
- **Standard Origins packets:** Selections are transmitted using Origins' own `C2SChooseOrigin` and `C2SChooseRandomOrigin` packets over `OriginsCommon.CHANNEL`. Origins GUI+ registers no custom network channels or packets.
- **Zero world/save state:** Origins GUI+ never writes player capabilities, NBT, or chunk data. Browsing origins uses a non-ticked client-only `PreviewPlayer` (`RemotePlayer` with synthetic ID `-9001`) that is never added to the world.

## Vanilla Origins & add-on flow preservation

- **Class hierarchy preservation:** `OriginsPlusChooseScreen extends ChooseOriginScreen`, `OriginsPlusViewScreen extends ViewOriginScreen`, and `OriginsPlusWaitForNextLayerScreen extends WaitForNextLayerScreen`.
  - Any mod checking `instanceof ChooseOriginScreen`, `instanceof ViewOriginScreen`, or `instanceof WaitForNextLayerScreen` recognizes Origins GUI+'s screens seamlessly.
  - Because `ClientScreenHooks` checks `newScreen.getClass() == ChooseOriginScreen.class` (and `ViewOriginScreen.class`) specifically—and skips replacement if `maxSelection <= 0` or the layer index/list is invalid—third-party custom subclasses of Origins screens and empty selection states are left untouched.
- **Selection rules preserved:**
  - **First-join mandatory selection:** `Esc` cannot bypass selection; no Close button is shown.
  - **Orb of Origin & `/origin gui`:** Opens the upgraded chooser automatically.
  - **Multi-layer progression:** Respects `OriginsClient.OPEN_NEXT_LAYER`, empty-layer skipping, and `WaitForNextLayerScreen` server-confirmation handoffs.
  - **Late registry sync resilience:** Checks `OriginMetadataCache.fingerprint(...)` every 20 ticks while open, refreshing the cached origin/power lists if Origins finishes syncing after the screen opens.

## Optional visual integrations (soft-compat)

| Mod (`modId`) | What Origins GUI+ previews / integrates | Requirements & notes |
|---|---|---|
| **Runic Races** (`runic_races`) | 1) Reserves top-left header space on `runic_races:race` and adopts Runic Races' `< Back` button (`gui.runic_races.back`, or any foreign top-left header widget) cleanly inside the header bar.<br>2) Reads racial Pehkui scales (`RaceHelper.getRaceScale`, skipping `family_*` origins).<br>3) Renders 3D articulated racial wings (`WingType` / `WingModel`) and a **Wings** badge. | Racial scale previews require **Pehkui** to also be loaded. 3D wing rendering mirrors `runic_races`'s own `[wings] enabled` client config (`RRClientConfig.WINGS_ENABLED`); when `false` (or when an origin renders an Elytra, wears an Elytra, or has `apoli:invisibility`), Runic Races' wings stay hidden so Townstead attachments or elytra render cleanly instead. |
| **Townstead Roots** (`townstead`) | Stages each origin's Townstead Root on the synthetic preview entity (`-9001`) via `RootClientStore` and `RootCatalogClient`, showing ears, horns, tails, wings, and skin overlays as you browse.<br>In `0.1.2`, renders Townstead ambient root particles (`pheno:particle`) via `PreviewParticles#render`/`#clear` clipped inside the 3D preview stage scissor bounds on the `ENTITY` path across Race, Class, and View Origin screens; clears preview & particle state on Random `?` or screen close, and omits root particles on `MODEL` fallback. | Matches origin IDs to Townstead Roots by path (preferring same namespace, e.g. `runic_races:high_elf` → `ultima:high_elf`). On later layers (such as Class selection), origins without their own Root mapping inherit the already-chosen race layer's Root via `InheritedLook`. If the staged Root matches the one your player already has, Origins GUI+ copies your customized look (`RootClientStore.copy`) instead of defaults. Custom packs can override mappings via `preview_roots.json` (see [Pack Authors](PACK_AUTHORS.md#townstead-root-preview-mappings-preview_rootsjson)). |
| **MCA Reborn** (`mca`) | Renders MCA's villager-style player body, proportions, and genetics in the 3D preview. | Works automatically in `AUTO` / `ENTITY` render modes because `PreviewPlayer` shares your `GameProfile` (UUID/skin). |
| **Pehkui** (`pehkui`) | Inspects `pehkui:*scale*` / `apugli:*scale*` power factories and `scale set [pehkui:base] <value>` command strings (plus Runic Races scales when Pehkui is loaded), scales the 3D preview smoothly (`0.15x`–`4.0x`), refits very tall/tiny models inside the stage, and displays the `Height: X.X blocks (Y.YYx)` badge. | Works automatically in both `ENTITY` and `MODEL` render modes. |
| **Apugli** (`apugli`) | Inspects `apugli:*scale*` powers, `apugli:*entity_texture_overlay*`, and `apugli:*energy_swirl*` powers. | In `AUTO` mode, origins with Apugli texture overlays or energy swirls automatically render through the `MODEL` path so overlays scroll and tint cleanly. |
| **RunecraftCore & Runic Classes** | Preserves `SelectionBridgeClient` transitions across `runic_races:family` → `runic_races:race` → class layers, retains already-chosen layers via `InheritedLook`, and displays starter kit gear registered through `PreviewEquipment`. | Layers with any `PreviewEquipment` entries default **Armor: On** automatically when opened. |

## Shaders, renderers, and cosmetic mods

Origins GUI+ renders the 3D preview inside a private `PoseStack` (copied from `GuiGraphics`, never mutating the screen's shared stack), uses `RenderSystem.runAsFancy(...)` for the entity pass, clears the depth buffer (`GL11.GL_DEPTH_BUFFER_BIT`) immediately afterward, and restores `Lighting.setupFor3DItems()` and shader color `(1, 1, 1, 1)`.

- **Embeddium / Oculus:** Compatible with inventory/entity-screen rendering; depth clearing prevents 3D geometry from clipping over tooltips, badges, or particles.
- **Curios / Cosmetic Armor Reworked / ParCool / playerAnimator / Capes:** Supported in `AUTO` / `ENTITY` mode because `PreviewPlayer` uses the standard `EntityRenderDispatcher`. Equipped player armor obeys the **Armor: Off / On** toggle.
- **Fallback safety:** If any third-party entity render layer throws an exception in the preview stage, Origins GUI+ catches it, logs a single error, and falls back to `MODEL` mode for the rest of the session. You can also set `previewRenderMode = "MODEL"` in `config/originsguiplus-client.toml` anytime.
