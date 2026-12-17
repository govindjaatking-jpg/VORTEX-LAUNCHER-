# Native service review — pinned f7104d9

Status: **distribution blocked; this is an inventory, not a complete network audit**.

| Area | Source | Finding / next action |
|---|---|---|
| Updates | `crates/horizon-client/src/game/starling/update_offer.rs`, `starling_releases.rs` | Upstream release discovery/install code remains. Preview gating is not a replacement for an explicit VORTEX update policy. Disable or replace before distribution. |
| Native mod builds | `game/starling/native_builds.rs`, `starling_releases.rs` | Hard-coded upstream build gateway and remote build-server discovery remain. Do not send VORTEX builds/jobs to it without permission. |
| Performance reporting | `game/starling/perf_lab.rs` | Upstream report URL remains; the source describes a retired gateway and test-build gates. Remove/disable reporting explicitly, do not rely on a dead server. |
| Microsoft login | `ha_launcher/catalog.rs`, account implementation | A default Microsoft application ID exists. Audit the entire login path and use authorized VORTEX application configuration rather than assuming upstream credentials/registrations can be reused. Do not bypass ownership checks. |
| Mod catalog/ratings | `ha_launcher/browser/horizon.rs`, `mod_registry.rs` | Catalog, ratings and login URLs remain; review service terms and expose unavailable services honestly. |
| Original asset preparation | Android `build_apk.py` | The app prepares files from the player's copy. Build-time dependency/exporter downloads and runtime asset provenance must be checked before release. |

## What is changed

Own Android application ID, distinct shared-storage name, descriptive VORTEX label with Starling attribution, original generated VORTEX launcher icons, shared Espresso Rust palettes. Internal JNI/Java class namespaces intentionally remain upstream to preserve entry-point matching.

## What the build proves

Library compilation, then Android packaging and static signature/manifest/native-content checks. It does not prove login, native startup on hardware, touch handling, world loading/saving, background/resume correctness, or freedom from upstream service dependencies.

No APK artifact or release upload is configured until these gates are addressed. Do not redistribute an internal generated APK merely because it has a VORTEX label. The complete corresponding source, upstream licenses and required notices must accompany a permitted public release.
