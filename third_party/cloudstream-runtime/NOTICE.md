# CloudStream Runtime API snapshot

The Android full distribution embeds the `library` Android artifact built from
the official CloudStream repository:

- Repository: https://github.com/recloudstream/cloudstream
- Upstream release: `v4.9.1` (November 2026)
- Commit: `c92e0cf02eda0429fbb4b2fcea4b528cb65aa9fb`
- Upstream version at build time: `4.9.1` / library `1.0.1`
- Embedded artifact: `composeApp/libs/cloudstream-runtime-api-4.9.1-c92e0cf.aar`
- SHA-256: `f12044fcf149aec9328b02da712a5896da600f03cfd21388f2ffa3fa4431d07a`

The artifact is built by `.github/workflows/build-cloudstream-aar.yml`
(`:library:assemble` -> `library/build/outputs/aar/library.aar`) and must be
rebuilt from the same commit when the runtime is updated.

CloudStream is licensed under GPL-3.0. Nuvio Enhanced is also distributed
under GPL-3.0; the repository root `LICENSE` contains the applicable license.
The artifact is used only by the sideload-oriented Android full build. The
Play Store build does not include or execute downloaded CloudStream DEX code.
