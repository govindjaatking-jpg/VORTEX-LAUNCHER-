<div align="center">
    <img width="420" src="ZalithLauncher/src/main/res/drawable/app_name_title.png" alt="Vortex Launcher">
</div>

<div align="center">

**Minecraft: Java Edition on Android — with a darker, sharper Vortex identity.**

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-8B5CF6.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Platform-Android%208%2B-22D3EE.svg)]()

</div>

## What is Vortex Launcher?

Vortex Launcher is a themed fork of [Zalith Launcher](https://github.com/ZalithLauncher/ZalithLauncher), which is itself based on [PojavLauncher](https://github.com/PojavLauncherTeam/PojavLauncher). It keeps the launcher and game-management features intact while giving the app its own visual identity.

## Vortex theme

- Midnight navy wallpaper with animated violet and cyan light trails
- Porcelain light surfaces and deep glass-style dark surfaces
- Violet–cyan gradient launch button and navigation accents
- Custom Vortex logo, launcher icon, splash screen and About wordmark
- Refined rounded cards, version selector, account panel, dialogs and settings accents
- Existing custom-background support is preserved

## Features inherited from Zalith Launcher

- Minecraft: Java Edition version management and launching
- ModLoader installation, mods, modpacks, resource packs, saves and shaders
- Microsoft, LittleSkin and local accounts
- Custom control layouts, renderer options and game settings
- Built-in file manager and configurable game directories
- Light and dark themes with adjustable page opacity

## Build

Requirements: JDK 17, Android SDK 34 and the Android NDK version configured in `ZalithLauncher/build.gradle.kts`.

```bash
./gradlew :ZalithLauncher:assembleDebug
```

The APK is written under `ZalithLauncher/build/outputs/apk/`. A CurseForge API key is optional; without one, CurseForge-backed features are disabled by the upstream build configuration.

## Credits and license

Vortex Launcher is a community modification of Zalith Launcher. The original Zalith Launcher, PojavLauncher and all upstream contributors retain their credit and rights.

This project is licensed under [GPL v3](LICENSE). If you distribute a modified build, please comply with the GPL and preserve the upstream attribution and license notices.
