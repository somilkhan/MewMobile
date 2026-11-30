# Nuvio 1.1.0-beta.4 file-by-file integration ledger

Baseline: MewMobile `e2ba41b7b` (verified Android compile).

## Completed

- `f2c471d4e` — hide player “Ends at” time; ported as `175d41002`; Android compile passed.
- `fab11c74a` — subtitle background per-line/whole-box controls; ported as `d2ec2a3e5`; Android compile passed.
- `23d5f3318` — strength-aware night-mode filter compatibility; ported as `bf10e57ce`; Android compile passed. Mew’s existing boolean profile contract is preserved, with legacy behavior mapped to medium strength.
- `b6c1ee000` — show the picked add-on’s streams immediately; ported with Mew’s stream controls preserved.
- `3c0012451` — iOS night-filter removal safety; already present in Mew’s bridge and verified during review.

The full release merge was intentionally not used because it introduces 47 structural conflicts and unresolved cross-feature contracts. Each group was compiled before the next group was started.
