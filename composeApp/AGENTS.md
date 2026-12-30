# composeApp/AGENTS.md

Adds module rules to the root [AGENTS.md](../AGENTS.md). Everything app-side is in this single
KMP module (Android, iOS, a small desktop stub). Kotlin packages stay `com.nuvio.app.*`.

## Source sets

The Android distribution is picked by `-Pnuvio.android.distribution=full|playstore`
(`build.gradle.kts`, `androidDistributionSourceDir`). CI and Mew releases use `full`.

| Source set | Compiled into | Contents |
| --- | --- | --- |
| `commonMain` | every target | Shared UI, repositories, models. CloudStream common models/parser/adapter in `features/cloudstream/` |
| `fullCommonMain` | Android full (+ iOS full) via `srcDir` | CloudStream repository/orchestration, CloudStream hub UI, JS plugins (`features/plugins`) |
| `androidMain` | all Android builds | Platform actuals, players (ExoPlayer/mpv), storage |
| `androidFull` | Android full only | Embedded CloudStream runtime (`CloudStreamPlatformRuntime.android.kt`) and `com.lagradost.cloudstream3` ABI shims |
| `androidPlaystore` | Android playstore only | Disabled stubs for every CloudStream `expect`/API |
| `iosMain`, `iosFull`, `iosAppStore` | iOS | iOS actuals; `iosAppStore` mirrors the playstore stubs |
| `commonTest` | host tests (and iOS tests) | Pure logic tests |
| `androidHostTest` | `testAndroidHostTest` | Robolectric/MockK/MockWebServer tests |
| `androidFullHostTest` | `testAndroidHostTest` when `full` | Tests that need full-distribution code (CloudStream, plugins) |

Rules:

- Any new `expect` or public API in `fullCommonMain`/`androidFull` needs matching stubs in
  `androidPlaystore` and `iosAppStore`, or the store builds break (CI only builds `full`).
- `composeResources` is shared. English base strings are Mew-branded; locale files are merged
  per key on upstream syncs.
- `libs/*.aar` are vendored binaries (CloudStream runtime API 4.9.1, media3 forks, libass,
  QuickJS). Rebuild the CloudStream AAR only via `build-cloudstream-aar.yml`.

## Where Mew differs from upstream

- `features/<feature>/mew/*.kt` = Mew-only code in the upstream package; upstream files carry
  `// Mew hook` one-liners (`rg -n "Mew hook" composeApp/src` lists all of them, ~90).
- `MewCloudStream*Support.kt` files hold every CloudStream touch-point in Home, Search, Catalog,
  Details and Streams. Upstream files only call into them.
- Full list of Mew files and hybrid (hand-merged) files: [MEW_INTEGRATION.md](../MEW_INTEGRATION.md).

## Tests

- Put a test next to the logic it covers, in the narrowest source set that can run it
  (`commonTest` > `androidHostTest` > `androidFullHostTest`).
- Pinned invariants that must stay green: `AppIconOptionTest` (Mew wordmark),
  `CloudStream*Test` (runtime/parser/matching), `StreamLinkCacheRepositoryTest`.
- Compose UI tests use `ui-test-junit4` under Robolectric (`androidHostTest`).
