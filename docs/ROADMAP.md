# MewMobile roadmap

| Pri | Item | Value | Effort | Depends | Acceptance test | Status |
|---|---|---|---|---|---|---|
| P0 | Restore `enhanced` compilation + green host tests | Any build at all | S | - | `Mew CloudStream Build` green on PR #78 | verified (run 51459994229; `enhanced` run 51462293448) |
| P1 | Plugin network guard (loopback/LAN/redirect) | Untrusted plugins cannot probe the user's network | S | P0 | `PluginNetworkPolicyTest` green in CI | verified (PR #79, run 51462478246) |
| P1 | DNS-rebinding guard for the Android plugin client (R1) | Closes the residual SSRF path | M | P1 guard | Host test: hostname resolving to 127.0.0.1 is refused | verified on Android (`PublicOnlyDnsTest`); iOS proposed |
| P1 | Branch protection: require `Mew CloudStream Build` | Prevents another red streak | S | Owner | Settings show required check | declined by Owner |
| P1 | Built-in sources engine (Phase 1) | Zero-setup playback | L | Owner-approved legal source list (R4) | Per-source enable/order/test persists across restart | done (PR #85; Internet Archive + Wikimedia Commons) |
| P2 | Sources Hub landing with per-type pages (Phase 2) | One clear place to manage sources | L | P0 | Rows show live counts; pasted link lands on the right page | in review |
| P2 | Cross-system duplicate stream detection (Phase 3) | Fewer duplicate rows, keep "More copies" | M | P0 | Conflict test matrix green | proposed |
| P2 | Restore or remove `tools/upstream-merge` references | Safe upstream merges | S | - | Documented commands run | proposed |
| P2 | iOS plugin redirect hop checks (R2) | Same boundary on iOS | S | iOS CI | iOS test build green | proposed |
| P3 | `actions/setup-java@v5` | CI longevity | S | - | CI green | proposed |
