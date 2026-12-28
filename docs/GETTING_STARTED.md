# Getting Started

**Origins GUI+** is a purely client-side overhaul of the **Origins (Forge)** selection screen for **Minecraft 1.20.1**. It replaces the cramped vanilla book window with a responsive three-zone interface built to handle anything from the 9 default origins to large modpacks with dozens of origins and multiple layers.

Because Origins GUI+ is strictly **client-side** (`IGNORESERVERONLY`), dedicated servers do not need it installed. All origin picks are submitted through Origins' standard network packets (`C2SChooseOrigin` and `C2SChooseRandomOrigin`), so it works on any Forge 1.20.1 Origins server out of the box.

## Requirements

Install Origins GUI+ alongside Origins on your Minecraft client. Servers only need Origins (and any gameplay/origin datapack mods your world uses).

| Component | Version / Range | Side | Notes |
|---|---|---|---|
| **Minecraft** | `1.20.1` (`[1.20.1,1.21)`) | Client & Server | Tested on `1.20.1` |
| **Minecraft Forge** | `47+` (tested on `47.4.23`) | Client & Server | `loaderVersion="[47,)"` |
| **Java** | Java `17` | Client & Server | Required by Minecraft `1.20.1` |
| **Origins (Forge)** (`origins`) | `1.10+` (tested with `1.10.0.9`) | Client & Server | Requires Apoli (`2.9.0.8`), Calio (`1.11.0.5`), Additional Entity Attributes (`1.4.0.5+1.20.1`), and Caelus (`3.2.0+1.20.1`) |
| **Origins GUI+** (`originsguiplus`) | `0.1.2` | **Client only** | Safe to omit on dedicated servers; ignored in server version checks |
| **Pehkui** (`pehkui`) | Optional (tested with `3.8.2+1.20.1`) | Client & Server | Enables scaled 3D preview & height badges for scale powers / Runic Races |
| **Runic Races** (`runic_races`) | Optional (tested with `1.7.3`) | Client & Server | Soft-compat for `< Back` header layout, racial scales, and 3D racial wings |
| **Townstead** (`townstead`) | Optional (tested with `0.8.1-1.20.1`) | Client & Server | Soft-compat for previewing race Roots (ears, horns, tails, wings, skin overlays, and ambient `pheno:particle` root particles on the 3D `ENTITY` preview) |
| **MCA Reborn** (`mca`) | Optional (tested with `7.7.1-beta.6-1.20.1`) | Client & Server | Villager-style player body appears automatically in the 3D preview |
| **Apugli** (`apugli`) | Optional | Client & Server | Soft-compat for texture overlays, energy swirls, and Apugli scale powers |

## Controls and keyboard shortcuts

Origins GUI+ registers **no custom keybinds** and **no commands**—it uses Origins' existing View Origin keybind (`O` by default) and handles the following controls directly inside the Origin Selection and View Origin screens:

| Input | Condition | Action |
|---|---|---|
| `Left` / `Right` | Search unfocused (or View screen) | Select previous / next origin (or layer on View screen) |
| `A` / `D` | Search unfocused | Select previous / next origin (or layer on View screen) |
| `Up` / `Down` | Selection or View screen | Scroll the Powers list up / down by 18 px |
| `Enter` / `Numpad Enter` | Search unfocused, non-button focus | Confirm and choose the highlighted origin |
| `Enter` / `Numpad Enter` | Search focused | Unfocus the search box without submitting |
| `Ctrl+F` | Anywhere on Selection screen | Focus the search box |
| `/` | Search unfocused | Focus the search box |
| `Esc` | Search focused or non-empty | Clear the search box and unfocus it |
| `Esc` | Search empty & unfocused | Follows vanilla Origins close rules (selection screen cannot be escaped; View screen closes) |
| **Left-click & drag** | Inside 3D preview stage | Rotate your character preview 360° horizontally |
| **Mouse wheel** | Over Powers panel | Scroll description and power cards vertically (`16 px` per notch) |
| **Mouse wheel** | Over bottom origin dock | Scroll the horizontal origin strip left / right (`2` tiles per notch; `<` / `>` arrows jump `3` tiles) |
| **Left-click & drag** | On Powers scrollbar thumb | Jump or scrub directly through the Powers list |

## First 10 minutes

![Wide three-column Origin selection screen showing the Elytrian model preview, impact meter, and traits](/screenshots/docs/origins-gui-plus/elytrian-origin-selection.webp "Split-pane Origins selection with full interactive 3D character render on the left.")

1. **Install Origins GUI+ on your client.** Drop the `originsguiplus` jar into your client's `mods/` folder alongside **Origins (Forge)** `1.10+`.
2. **Join a world or use an Orb of Origin.** On your first join (or when using an **Orb of Origin**), Origins opens the selection screen—Origins GUI+ automatically upgrades it to the three-zone layout.
3. **Search and filter large packs.** Press `Ctrl+F` or `/` to type an origin name, pack/namespace name, or power keyword (for example `water`, `elytra`, or `nether`). Click **Impact: All** in the header to cycle through `All`, `None`, `Low`, `Medium`, and `High` impact levels.
4. **Inspect your character in 3D.** Click and drag inside the left preview stage to spin around your character. Use the buttons below the stage:
   - **Spin: On / Off** toggles slow idle rotation.
   - **Armor: Off / On** toggles worn armor so you can inspect skin tints, overlays, and wings cleanly.
   - **Reset** snaps the camera back to the default three-quarter angle (`-22°`).
5. **Read powers and badges.** Scroll the right-hand panel to review the origin's description and styled power cards. Hover over any Origins/Apoli badge icon in the top-right corner of a card to read its tooltip, or hover the three **Impact** pips next to the origin title.
6. **Confirm your choice.** Click **Choose** (or press `Enter` while the search box is unfocused), or click **Random** in the header to jump to the `?` Random tile. If your modpack uses multiple layers (such as Origin + Class), Origins advances cleanly to the next layer while keeping your previous layer's visual look on the 3D preview.
7. **Optional: enhance the View Origin (`O`) screen.** Open `config/originsguiplus-client.toml` and set `applyToViewOriginScreen = true` if you also want the in-game View Origin screen (`O` by default in Origins) to use the 3D preview and layer dock layout.

Continue to [Selection GUI & 3D Preview](SELECTION_AND_PREVIEW.md) for a complete breakdown of every zone, badge, and visual effect.
