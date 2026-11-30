# Nuvio 1.1.0-beta.4 file-by-file integration ledger

Baseline: MewMobile `e2ba41b7b` (verified Android compile).

## Completed

- `f2c471d4e` — hide player “Ends at” time; ported as `175d41002`; Android compile passed.
- `fab11c74a` — subtitle background per-line/whole-box controls; ported as `d2ec2a3e5`; Android compile passed.

## Next manual group

- `23d5f3318` — shared night mode across engines. Conflicts in `PlayerEngine.android.kt`, `PlayerEngine.ios.kt`, `PlayerScreenRuntimeUi.kt`, `PlaybackAudioSettings.kt`, localized resources, and a Mew-owned runtime file. This group must be union-merged, not accepted wholesale.

The full release merge was intentionally not used because it introduces 47 structural conflicts and unresolved cross-feature contracts. Each group is compiled before the next group is started.
