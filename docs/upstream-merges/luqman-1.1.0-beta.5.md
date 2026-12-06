# Nuvio 1.1.0-beta.5 Full Rebase Ledger (Option B)

Base: `luqmanfadlli/NuvioMobile-Enhanced` `1.1.0-beta.5` (build 163).
Layered on top: All `MewMobile` features (`com.mew.mobile`, `CloudStream3`, `MewSettingsHub`, AI Assistant, Anime Tracking, DoH DNS, Mew branding, `mew/` hooks).

## Included from NuvioMobile-Enhanced 1.1.0-beta.5
- Navigation3 (`MainAppContent`, `AppGate`, `*Destination.kt`), Compose `1.13.0`, `mpv-android-lib 0.2.2`.
- Built-in Usenet (`native/usenet`, `features/usenet/`), ASR AudioSync (`features/audiosync/`), Smart Downloads, Discord RPC, Calendar, Supporter Membership, Custom Theme Editor.
- All `1.1.0-beta.5` player, subtitle, tracking, home, and Live TV fixes.

## Layered from MewMobile
- `CloudStream3` runtime + `androidFull`/`fullCommonMain`/`MewCloudStream*Support` + `jitpack.io` + `proguard-cloudstream-full.pro`.
- `MewSettingsHub` (`NuvioEnhanced*`, `mew/MewSettings*`), `AiAssistant` (with `CancellationException` fix), `AnimeTracking` (MAL + AniList), `DoH DNS`, `FavoritePeople`, `ImdbEpisodeRatings`, `SeriesGraph`, `MewHomeHeroSection`, `MewPlayer*`, `Mew` branding & launcher/splash assets.
