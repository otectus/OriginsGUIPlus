# Changelog

## [0.1.0] - 2026-12-03 - First release

- **Three-zone Origins selection GUI overhaul:**
  - Replaced `ChooseOriginScreen` via `ScreenEvent.Opening` with `OriginsPlusChooseScreen` (subclassing `ChooseOriginScreen` to preserve `instanceof` checks, Orb of Origin, first-join mandatory selection lock, `WaitForNextLayerScreen` transitions, and vanilla `C2SChooseOrigin` / `C2SChooseRandomOrigin` packet submission).
  - Compact header bar with multi-layer step progress (`(current/total)`), real-time search across origin names, descriptions, namespaces, and power names/descriptions, Impact level filter (`All` / `None` / `Low` / `Medium` / `High`), optional **Random** jump button, and close button shown only when allowed.
  - Side `<` / `>` navigation buttons with configurable wrap-around behavior and clean disable states.
  - Scrollable right-column details panel with origin icon, Impact 3-pip meter, namespace badge when multiple datapack namespaces exist, clearly separated description, styled power cards with full Origins/Apoli `Badge` rendering and hover tooltips, draggable scrollbar, top/bottom scroll fades, and an empty-filter **Clear Filters** state.
  - Bottom horizontal origin icon dock with active highlight framing, smooth auto-centering on selection changes, horizontal mouse-wheel scrolling, dock scroll arrows, position counter (`X / N`), distinct `?` Random tile, and screen-clamped tooltips showing Name, Impact tag, and wrapped Description.
- **Isolated 3D player preview engine:**
  - Built around a non-ticked `PreviewPlayer` and direct `PlayerModel` / `HumanoidModel` / `ElytraModel` rendering so browsing origins never mutates real player state or triggers world entity render hooks.
  - Interactive 360° drag rotation, idle cursor head-tracking, **Spin** (auto-rotate) toggle, **Armor** visibility toggle, and **Reset** camera button.
  - Previews core Apoli visuals (`model_color`, `elytra_flight`, `self_glow`, ghosted `invisibility`, and scissor-clipped `particle` effects) with strict `PoseStack`, `Lighting`, `RenderSystem`, and scissor state cleanup.
- **Soft-compat visual previews & Runecraft RPG compatibility:**
  - Purely client-side (`IGNORESERVERONLY`) with zero hard compile or runtime dependencies on optional mods.
  - Guarded reflection bridges (`ModList.get().isLoaded(...)`) for **Runic Races** (racial scales and 3D `WingModel` wings), **Pehkui** (scale preview, faint `1.0x` reference silhouette, and block-height badge), and **Apugli** (`entity_texture_overlay`, `energy_swirl`, and scale powers).
  - Reserves top-left header space on `runic_races:race` for Runic Races' `< Back` button and interoperates cleanly with RunecraftCore's selection bridge, Runic Classes, MCA Reborn, ParCool, playerAnimator, Curios, Cosmetic Armor Reworked, Embeddium, and Oculus.
- **Optional View Origin screen & client config:**
  - Added `OriginsPlusViewScreen` (extending `ViewOriginScreen`), toggled via `applyToViewOriginScreen` in `originsguiplus-client.toml` alongside `enableCustomSelectionGui`, `enableSearchAndFilters`, `wrapAroundNavigation`, `autoRotatePreview`, and `hideArmorInPreviewByDefault`.
- **Responsive layout & tests:**
  - Added JUnit 5 tests (`LayoutMetricsTest`, `NavigationAndFilterMathTest`) verifying zero widget overlaps across `427x240`, `480x270`, `640x360`, `960x540`, and `1920x1080`, navigation stepping, dock scroll clamping, and preview scale clamping.
