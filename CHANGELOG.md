# Changelog

## [0.1.4] - Unreleased (in development)

- **Companion host & presentation APIs:**
  - Added client-only `com.otectus.originsguiplus.client.api.ExternalSelectionHandoff` so an external character-creation host can claim non-Orb initial layer selection without suppressing standalone choosers, Orbs of Origin, or View Origin.
  - Added client-only `com.otectus.originsguiplus.client.api.OriginPresentation` exposing read-only origin/power inspection (`inspect`) and an isolated `PreviewPlayer`-backed renderer (`IsolatedPreview`) with explicit cleanup for companion UIs.
- **Build & dev-client tooling:** Made optional dev-client mod versions configurable via `gradle.properties` (`dev_mca_version`, `dev_townstead_version`, `dev_runic_races_version`, `dev_pehkui_version`).

## [0.1.2] - 2026-12-05

- **Townstead ambient root particles:** Soft-compat preview rendering now displays Townstead's ambient root particles (`pheno:particle`) inside the 3D preview stage bounds on the `ENTITY` path across Race, Class, and View Origin screens via `TownsteadCompat` and `PlayerPreviewRenderer`, clearing them on Random selection or screen close.
- **Multi-layer inherited 3D preview:** Choosing a later Origins layer (such as picking a class after selecting a race) now retains the appearance already chosen on other layers—including Townstead Roots, wings, scale, tint, overlays, and particles—with the previewed origin's own visuals layered on top.
- **Preview equipment display & `PreviewEquipment` API:** Added the client-side `com.otectus.originsguiplus.api.PreviewEquipment` provider registry so companion mods can dress the 3D preview figure with origin-specific armor and held items. Layers whose origins provide preview equipment automatically enable the **Armor** preview toggle when opened (while `hideArmorInPreviewByDefault` continues to apply to other layers).
- **Smooth between-layer confirmation handoff:** Replaced the blank vanilla `WaitForNextLayerScreen` transition with `OriginsPlusWaitForNextLayerScreen`, keeping the completed chooser rendered as a non-interactive backdrop while waiting for server confirmation and releasing preview resources cleanly once the handoff completes.
- **Mod menu logo & documentation:** Added `logo.png` (`logoFile` in `META-INF/mods.toml`) for the Forge Mods screen and added player and modpack guides under `docs/`.

## [0.1.0] - 2026-12-03 - First release

- **Three-zone Origins selection GUI overhaul:**
  - Replaced `ChooseOriginScreen` via `ScreenEvent.Opening` with `OriginsPlusChooseScreen` (subclassing `ChooseOriginScreen` to preserve `instanceof` checks, Orb of Origin, first-join mandatory selection lock, `WaitForNextLayerScreen` transitions, and vanilla `C2SChooseOrigin` / `C2SChooseRandomOrigin` packet submission).
  - Compact header bar with multi-layer step progress (`(current/total)`), real-time search across origin names, descriptions, namespaces, and power names/descriptions, Impact level filter (`All` / `None` / `Low` / `Medium` / `High`), and optional **Random** jump button.
  - Side `<` / `>` navigation buttons with configurable wrap-around behavior and clean disable states.
  - Scrollable right-column details panel with origin icon, Impact 3-pip meter, namespace badge when multiple datapack namespaces exist, clearly separated description, styled power cards with full Origins/Apoli `Badge` rendering and hover tooltips, draggable scrollbar, and an empty-filter **Clear Filters** state.
  - Bottom horizontal origin icon dock with active highlight framing, smooth auto-centering on selection changes, horizontal mouse-wheel scrolling, dock scroll arrows, position counter (`X / N`), distinct `?` Random tile, and screen-clamped tooltips showing Name, Impact tag, and wrapped Description.
  - Resource-pack themeable nine-slice GUI (`assets/originsguiplus/gui/theme.json`).
- **Interactive 3D player preview engine:**
  - Built around a non-ticked client-only `PreviewPlayer` stand-in with dual `ENTITY` (default in `AUTO` mode for MCA bodies, Townstead Roots, capes, and third-party layers) and isolated `MODEL` (`PlayerModel` / `HumanoidModel` / `ElytraModel`) rendering plus automatic session fallback so browsing origins never mutates real player state.
  - Interactive 360° drag rotation, idle cursor head-tracking, **Spin** (auto-rotate) toggle, **Armor** visibility toggle, and **Reset** camera button.
  - Previews core Apoli visuals (`model_color`, `elytra_flight`, `self_glow`, ghosted `invisibility`, and scissor-clipped `particle` effects) with strict `PoseStack`, `Lighting`, `RenderSystem`, and scissor state cleanup.
- **Soft-compat visual previews & Runecraft RPG compatibility:**
  - Purely client-side (`IGNORESERVERONLY`) with zero hard compile or runtime dependencies on optional mods.
  - Guarded reflection bridges (`ModList.get().isLoaded(...)`) for **Runic Races** (racial scales and 3D `WingModel` wings), **Townstead Roots** (origin-to-Root staging and `preview_roots.json` overrides), **Pehkui** (scale preview and block-height badge), and **Apugli** (`entity_texture_overlay`, `energy_swirl`, and scale powers).
  - Reserves top-left header space on `runic_races:race` for Runic Races' `< Back` button and interoperates cleanly with RunecraftCore's selection bridge, Runic Classes, MCA Reborn, ParCool, playerAnimator, Curios, Cosmetic Armor Reworked, Embeddium, and Oculus.
- **Optional View Origin screen & client config:**
  - Added `OriginsPlusViewScreen` (extending `ViewOriginScreen`, with top-right `X` close button), toggled via `applyToViewOriginScreen` in `originsguiplus-client.toml` alongside `enableCustomSelectionGui`, `enableSearchAndFilters`, `wrapAroundNavigation`, `autoRotatePreview`, `hideArmorInPreviewByDefault`, and `previewRenderMode`.
- **Responsive layout & tests:**
  - Added JUnit 5 tests (`LayoutMetricsTest`, `NavigationAndFilterMathTest`, `ThemeResourcesTest`) verifying zero widget overlaps across `427x240`, `480x270`, `640x360`, `960x540`, and `1920x1080`, navigation stepping, dock scroll clamping, preview scale clamping, and theme atlas integrity.
