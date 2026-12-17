# VORTEX Native — Offline Test Preview 1

Based on Starling: https://github.com/starling-client/starling
Required Notice: Copyright The Starling contributors (https://github.com/starling-client/starling)

**Experimental offline test APK, NOT a complete online launcher.** This is a free,
ad-free source-available fork under the bundled upstream licenses and additional
terms. It has its own icon/application ID and does not replace Starling or the
legacy VORTEX Java launcher.

## What you need

- ARM64 Android 8+ device with a compatible Vulkan GPU/driver (the ARM64 manifest
  requires Vulkan; Android version alone is not enough).
- Game resources already legally prepared from your own game copy for this exact
  upstream engine version. No proprietary Minecraft assets are bundled.
- Use the upstream prepared-resource import flow (.starling file / Android Open
  with). A first-time automatic setup cannot finish in this build: network access
  is intentionally disabled. Do not delete your existing installation or worlds.
- Back up worlds and import a COPY. World-format upgrades may not be reversible.

## Deliberate restrictions

Android INTERNET permission is absent. Login, automatic resource/runtime downloads,
multiplayer, automatic updates, remote mod builds/catalogs and telemetry cannot use
app networking. Browser link handoff only allows the upstream attribution page.
These are release isolation measures, not an account/ownership-check bypass. Some
upstream network buttons remain visible and may show errors; that UI is unfinished.

## Install and test

Download the ARM64 APK from this release, open it on Android, and allow installation
from your browser/file manager only if you choose to trust this test build. It is
signed with a development key; future previews may require a separate installation.
No production signing key is included in the public source. Never uninstall a
previous test install without exporting/backing up its data.

CI verifies compilation, APK signature, identity, ABI, notices and lack of internet
permission. Real-device boot, import, gameplay, lifecycle and saves have NOT been
verified. If it fails, retain the diagnostic report and report your Android/GPU,
resource version and reproduction steps. Do not treat build success as gameplay proof.

## Corresponding source

The release includes `VORTEX-Native-Offline-Source.tar.gz`: the complete tracked
upstream tree at the pinned revision with applied changes, licenses, build scripts,
original VORTEX icon generator and overlay sources. No sign-in or payment is required
to download it. The native code is not relicensed under the legacy launcher's GPL.
The source archive excludes build caches, proprietary game files and signing keys.
