# MewMobile decisions

| Date | Decision | Context | Alternatives | Rationale |
|---|---|---|---|---|
| 2026-12-24 | Fix the build before any feature work | `enhanced` red since `e3cf8f4ac` | Start Phase 1 directly | Nothing can be verified on a red branch |
| 2026-12-24 | Keep the stricter localized-title rule; update the stale test | `8ee89f1c0` rejects zero-similarity titles verified only by year | Revert the hardening | Mandate: never auto-play a weak match. Known aliases still match (new test) |
| 2026-12-24 | Treat the Trakt failure as flaky, not a regression | Same code passed at `541e5bba8` | Patch the test blindly | No evidence of a code cause yet |
| 2026-12-24 | Plugin network policy in `commonMain`, enforced in `FetchBridge` with manual redirect hops | Untrusted plugins had unrestricted fetch | Platform-only Android guard | Pure logic is unit-testable on the JVM; one enforcement point for all platforms |
| 2026-12-24 | Do not add the historical built-in source list | Most entries are unlicensed streaming sites | Ship 5-10 of them | Legal, store and trust risk; Owner-level decision (RISKS R4) |
| 2026-12-24 | Work on feature branches with PRs into `enhanced` | `enhanced` CI only runs on push to `enhanced`/`integrate/**` and PRs | Push straight to `enhanced` | PR runs CI before the change lands |
| 2026-12-24 | Built-in sources: build the engine with per-source on/off, seed it with the Internet Archive only | Owner: "Add it but add a option to disable and enable options" (#84) | Bundle the historical list | Legal and store risk (R4). Licence-checked public-domain/CC films only |
| 2026-12-24 | Emulator testing on GitHub Actions (`Mew Emulator Test`, `-gpu guest`) | Sandbox has no KVM | Local emulator | Runners have KVM; swiftshader_indirect crashed the emulator, guest graphics is stable |
| 2026-12-24 | No branch protection on `enhanced` | Owner: "no need, you start now" | Enable protection | Owner decision (R9) |
