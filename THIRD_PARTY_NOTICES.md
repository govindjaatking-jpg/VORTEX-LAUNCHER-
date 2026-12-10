# Third-party notices

## Discord Social SDK (optional Rich Presence)

VORTEX LAUNCHER bundles the Discord Social SDK Android AAR solely to provide optional Discord Rich Presence. The SDK is proprietary software; its use is governed by the Discord Developer Terms and the terms accompanying the SDK download.

- Integration reference: https://github.com/Clash-Projects/LastWave-Native/pull/211
- Pinned source blob: https://github.com/Clash-Projects/LastWave-Native/blob/7e1e8e723f0f1b155b321478d7d9a2f8897c1567/app/libs/discord_partner_sdk.aar
- Bundled file: `ZalithLauncher/libs/discord_partner_sdk.aar`
- SHA-256: `b1b2491f1e1848c79fd6f1986d5aa1e0c8019e88a6e62c7be06b89e8e4870933`

VORTEX does not use the SDK's authentication, voice, Bluetooth, microphone, or media-playback foreground-service features. Those manifest components and permissions are removed during manifest merging. The native SDK is not initialized unless the user saves a valid Discord Application ID and Discord is installed.

## Original VORTEX assets

The VORTEX mark, wordmark, Overworld wallpaper, pixel wordmark, compact touch-control layout, five bundled skins, and intro sound under `assets/branding/`, `ZalithLauncher/src/main/assets/skins/`, and `ZalithLauncher/src/main/assets/vortex_intro.wav` were generated for this project. No Minecraft game textures or third-party launcher artwork are included in those assets.
