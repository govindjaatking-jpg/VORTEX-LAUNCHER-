<div align="center">
    <img width="420" src="ZalithLauncher/src/main/res/drawable/vortex_java_banner.jpg" alt="VORTEX LAUNCHER — Minecraft, reimagined">
</div>

<div align="center">

**Minecraft: Java Edition on Android — MINECRAFT, REIMAGINED.**

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-9BFF3D.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%208%2B-9BFF3D.svg)]()

</div>

## What is VORTEX LAUNCHER?

VORTEX LAUNCHER is a themed fork of [Zalith Launcher](https://github.com/ZalithLauncher/ZalithLauncher), which is itself based on [PojavLauncher](https://github.com/PojavLauncherTeam/PojavLauncher). It keeps the existing launcher and game-management backend while adding an original, portrait-first mobile interface.

## VORTEX Neon

- OLED-black surfaces, electric-lime accents and high-contrast readable text
- Portrait-first Home with a Java Edition banner, player status, Quick Tools and official Minecraft news
- Six working destinations: Home, Minecraft, Mods, Textures, Settings and About
- Version/Fabric launch dock with the existing Java Edition launch pipeline
- Immediate Home opening with no intro sound or animation
- Original faceted V branding, adaptive icon and scalable wordmark
- Mojo Touch, VORTEX Velocity and Classic control presets, plus the existing control editor
- Light, dark and system themes; VORTEX Landscape, Carbon Grid, Pure Black and custom image backgrounds
- Quick Launch reuses a still-valid Microsoft access token and successfully downloaded game files; Fast Launch reuses cached mod metadata and compatibility results. Disable either for a fresh check of that step.
- Game menu and control-editor screens are inflated only when opened, keeping repeat launches lighter.
- Sustained performance option and mobile-oriented Java 9+ GC defaults. Actual FPS and load times depend on the device, version, mods and graphics settings.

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
