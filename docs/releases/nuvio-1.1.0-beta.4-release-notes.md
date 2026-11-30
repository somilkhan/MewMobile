# Mew Mobile — Nuvio Enhanced 1.1.0-beta.4 Integration

**Release line:** Nuvio Enhanced `1.1.0-beta.4`  
**Mew integration branch:** `integrate/nuvio-1.1.0-beta.4-file-by-file`  
**Baseline:** MewMobile `e2ba41b7b`  
**Integration status:** Android compile verified successfully  
**Integration style:** File-by-file compatibility port; Mew-specific architecture and branding preserved

## Overview

This update ports the applicable Nuvio Enhanced `1.1.0-beta.4` player, subtitle, and stream improvements into Mew Mobile. Because Mew has product-specific settings, profile storage, player hooks, CloudStream behavior, downloads, branding, and iOS bridge code, the release was not merged wholesale. Each beta-4 feature was reviewed against Mew’s current contracts, adapted where necessary, compiled independently, and committed only after validation.

The result is a focused beta-4 integration that preserves Mew’s existing application identity while bringing in the compatible upstream playback and stream improvements.

## User-facing changes

### Player: hide the “Ends at” time

A new Player Interface setting allows users to hide the estimated end-time label shown by the player controls.

- The preference is stored with the existing profile-scoped player settings.
- The setting is available across the supported platform storage implementations.
- Existing behavior remains unchanged by default unless the user disables the option.
- The player continues to calculate playback timing internally; this only controls the visibility of the UI label.

### Subtitle background controls

Subtitle appearance now supports more precise background behavior:

- Background rendering can be shown behind each subtitle line.
- Users can choose a single background box around the complete subtitle instead.
- The setting is integrated into the existing subtitle appearance controls.
- Existing subtitle styling, ASS/SSA customization, outline behavior, and Mew-specific defaults remain intact.
- Localized labels were added for the supported Mew resource locales.

This is especially useful for subtitles with multiple lines, where per-line backgrounds improve readability without creating an unnecessarily large block behind the entire subtitle.

### Night mode compatibility across playback engines

Beta-4’s strength-aware night-mode filter model was adapted into Mew’s player architecture.

- The shared player night-mode filter now supports explicit `OFF`, `LIGHT`, `MEDIUM`, and `STRONG` levels.
- The filter calculates the corresponding compressor makeup gain for each level.
- libmpv and iOS playback use the shared filter-generation logic.
- The legacy Mew MPV filter constant remains available as a compatibility path for existing Android player code.
- Existing Mew boolean night-mode settings remain compatible with stored profiles.
- Existing Android ExoPlayer night-mode behavior was preserved rather than replaced by an incompatible upstream audio-processor rewrite.

### Stream selection responds immediately

The Smart Streams controls now show the selected add-on’s streams immediately instead of waiting for the Smart Streams ranking pass to complete.

This improves the interaction flow when a user explicitly chooses an add-on: the requested source list becomes available immediately, while the existing Mew stream controls and ranking presentation remain intact.

## Compatibility and architecture decisions

### Mew-specific code was preserved

The integration deliberately retained Mew’s product-specific implementations and hooks, including:

- Mew branding and localized resource identity.
- Mew settings and profile-scoped storage behavior.
- Mew’s player controls and existing player extensions.
- Mew’s subtitle customization defaults.
- Mew’s stream and CloudStream integration points.
- Mew’s iOS player bridge architecture.

Upstream files were not accepted wholesale when doing so would have removed Mew-only declarations or introduced unrelated contract changes.

### iOS night-filter safety

The beta-4 iOS fix ensures that the existing night-mode filter is removed only after it has actually been attached. This prevents a harmless “remove missing filter” warning from being surfaced as a playback error.

The equivalent safety behavior was already present in Mew’s current iOS bridge during the final audit, so no wholesale upstream Swift replacement was used.

### Smart Sorting tablet behavior

Nuvio beta-4 also contains a tablet Smart Sorting toggle change. Mew’s current Smart Streams settings model does not expose the same `smartSorting` preference; applying the upstream conditional directly would have changed Mew’s intended behavior and introduced an invalid API reference. That change was therefore not copied as a blind patch.

## Known limitation

Mew’s existing persisted night-mode profile contract stores night mode as an enabled/disabled boolean. The beta-4 strength model is present at the shared filter-compatibility layer, but the current persisted Mew profile maps enabled night mode to the legacy **Medium** behavior.

A future dedicated settings migration can add a persisted strength selector for Light, Medium, and Strong without risking compatibility with existing profiles. This was intentionally not introduced as an unreviewed storage-schema change during the beta-4 port.

## Validation

The final integrated branch passed:

```text
./gradlew :composeApp:compileAndroidMain --no-daemon
```

Build result:

```text
BUILD SUCCESSFUL
```

The build completed with existing compiler/deprecation warnings only. No unresolved Kotlin compilation errors remained after the final compatibility fixes.

The working tree was audited after the final corrective commit and returned clean. An accidental wholesale iOS bridge replacement detected during review was explicitly reverted; the final branch retains Mew’s iOS bridge rather than the incompatible upstream file.

## Integration commits

| Commit | Purpose |
|---|---|
| `175d41002` | Port beta-4 player “Ends at” visibility setting |
| `d2ec2a3e5` | Port subtitle background per-line / whole-box controls |
| `47ff064a3` | Record beta-4 integration progress and decisions |
| `bf10e57ce` | Port strength-aware night-mode compatibility |
| `19037bdec` | Port Smart Streams immediate selected-add-on behavior and update ledger |
| `02c517ed8` | Restore Mew’s iOS bridge after final integration audit |

## Release assessment

This beta-4 integration is suitable as a compatibility-focused Mew update. The highest-risk upstream areas—player engines, localized resources, profile settings, and the iOS bridge—were handled with union/compatibility logic instead of a destructive release merge.

The Android compilation gate is green, Mew-specific architecture is preserved, and the remaining night-mode persistence limitation is explicit and isolated for a future settings migration.
