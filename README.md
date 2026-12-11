<div align="center">

**Minecraft: Java Edition on Android — MINECRAFT, REIMAGINED.**

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-9BFF3D.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%208%2B-9BFF3D.svg)]()

</div>

## What is VORTEX LAUNCHER?

VORTEX LAUNCHER is a themed fork of [Zalith Launcher](https://github.com/ZalithLauncher/ZalithLauncher), which is itself based on [PojavLauncher](https://github.com/PojavLauncherTeam/PojavLauncher). It keeps the existing launcher and game-management backend with a clean Zalith-style main interface.

## Interface and launch improvements

- Zalith-based navigation with original VORTEX logo and a consistent Dark Mocha / Espresso palette
- Horizon-inspired settings organization: two-column category cards using the same VORTEX Espresso palette
- Classic Mojo/Pojav-style in-game cog menu and control editor, with add/load/save/export controls
- Mojo Touch, VORTEX Velocity and Classic control presets
- Skin import and Discord Rich Presence remain available
- Background image requests wait for view sizing and invalidate cache after file changes
- Optional Mojo Touch + Client preset sends Right Shift; requires a compatible installed client with that menu binding (no client bundled)
- Replay Mod setup opens official downloads with compatibility instructions; automatic installation and replay recording are not implemented in the launcher
- Default transition duration reduced to 280 ms; existing animation preferences are preserved
- Quick Launch reuses a still-valid Microsoft access token and successfully downloaded game files; Fast Launch reuses cached mod metadata and compatibility results. Disable either for a fresh check of that step.
- Game menu and control-editor screens are inflated only when opened, keeping repeat launches lighter.
- Sustained performance option; the bundled JVM selects its own supported garbage collector. Actual FPS and load times depend on the device, version, mods and graphics settings.

VORTEX uses the existing Java Edition runtime and remains compatible with Fabric, Forge, NeoForge and Quilt jars. It does not include Horizon's native Rust engine, Vulkan renderer or `.hmod` runtime; the launch optimizations above are designed for this Java-based launcher.

## Features inherited from Zalith Launcher

- Minecraft: Java Edition version management, Fabric/Forge/NeoForge/Quilt installation and launching
- Mods, modpacks, resource packs, saves, shaders and screenshots
- Microsoft, LittleSkin and offline/local accounts
- Runtime import/selection, renderer options and game settings
- Built-in file manager and configurable game directories
- Adjustable page opacity and existing custom-background support

## Build

Requirements: JDK 17, Android SDK 34 and the Android NDK version configured in `ZalithLauncher/build.gradle.kts`.

```bash
./gradlew :ZalithLauncher:assembleDebug
```

The APK is written under `ZalithLauncher/build/outputs/apk/`. A CurseForge API key is optional; without one, CurseForge-backed features are disabled by the upstream build configuration.

## Credits and license

VORTEX LAUNCHER is a community modification of Zalith Launcher. The original Zalith Launcher, PojavLauncher and all upstream contributors retain their credit and rights. Minecraft is a trademark of Mojang Studios; VORTEX is not affiliated with or endorsed by Mojang or Microsoft.

This project is licensed under [GPL v3](LICENSE). If you distribute a modified build, please comply with the GPL and preserve the upstream attribution and license notices.

### 1.2.1 startup correction

Removed injected experimental G1 flags that can abort VM startup before Minecraft loads, and bounded initial heap by maximum heap. This fixes a code-level startup risk, not a confirmed diagnosis of every device crash. CI and source regression checks pass; real-device gameplay still needs testing.

The default home wallpaper is an original generated anime-style scene; user backgrounds take priority. VORTEX Client mod installation, location HUD and aim-assist are not implemented or bundled in this release.

### 1.2.2 Espresso presentation

The launcher uses one shared Espresso palette in default and night resource configurations: deep brown backgrounds, cream text, muted bronze highlights, 14dp rounded shared surfaces, and restrained fade entrances. Settings, dialogs, popups, error views, file/control managers and launcher menus share these tokens. The default home background is a subtle espresso gradient; user-selected backgrounds still take precedence. Existing layout, navigation, launch paths, control bindings and animation preferences are preserved. Game pixels, color-picker spectra, skin previews, third-party content artwork and user-edited control colors are intentionally not recolored.

Run `python3 -m unittest discover -s tests -v` for resource XML, shared palette, hard-coded layout color, text contrast and JVM-default regression checks. CI verifies Android builds, not real-device visual appearance or gameplay.
