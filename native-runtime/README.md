# VORTEX Native — integration staging

This is the start of the requested Rust-only migration, **not an integrated runtime or an APK**. Legacy Java launcher and game prototype sources are untouched. The engine is pinned in `upstream.json`; it is fetched into a separate CI checkout, not mixed into the legacy GPL source tree.

## First build gate

Run **VORTEX native engine validation** manually and select an ABI. It compiles the pinned upstream Android native library only. It does not package, upload, publish, or install an APK. ARM64 is the initial validation architecture; other architectures use the same manual workflow. Upstream pins JDK 25, Android API 36 build platform, NDK 28.2 and Rust 1.99.1. API 26 is the declared minimum, not a guarantee for every Android 8+ GPU.

## Before integration/distribution

- Review the full pinned license and imported/historical licenses. Current upstream terms require free forks with free public complete source and restrict ads, payment gating and monetization across the fork and companion launcher/installer. Preserve notices and identify the app as based on Starling. Do not apply the repository's GPL license to upstream code.
- Establish a separate Android app/native activity boundary rather than linking the new engine into the old Java launcher without a license compatibility assessment.
- Use VORTEX's own icon, application ID, signing, update and authentication configuration. Audit and remove/reconfigure upstream hosted-service dependencies; do not reuse upstream credentials or services without permission.
- Implement native data preparation, lifecycle, storage and settings flows. Retain ownership checks; do not distribute proprietary game assets. Upstream currently uses temporary Java tooling during asset preparation even though gameplay is native Rust.
- Port the Espresso UI only after native startup works. Existing Fabric/Forge mods and Java launch settings are not drop-in compatible.
- Test Android lifecycle, renderer negotiation, touch input and world loading/saving on real devices before publishing.

There is deliberately no fake “Rust mode” button or link presented as engine integration.

References: https://github.com/starling-client/starling ; pinned upstream license copies in `upstream-notices/`. Upstream supports build targets ARM64, ARMv7, x86 and x86_64; its architecture notes say 32-bit x86 requires imported prepared resources and hardware support varies.
