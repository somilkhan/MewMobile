# MewMobile risk register

| ID | Risk | Likelihood | Impact | Mitigation | Owner | Status |
|---|---|---|---|---|---|---|
| R1 | DNS rebinding: a plugin uses a public hostname that resolves to a private IP, bypassing the URL-text network policy | Low | High | Add an Android OkHttp `Dns` wrapper for the plugin client that rejects private answers | CEO agent | Open |
| R2 | iOS plugin redirects are followed natively, so only the first URL is policy-checked | Medium | Medium | Disable redirects in the iOS plugin client and reuse the hop loop | CEO agent | Open (iOS not CI-compiled) |
| R3 | `enhanced` was red for 12 commits; fixes landed without test signal | Happened | High | Never merge on red; require `Mew CloudStream Build` as a branch protection check | Owner (repo settings) | Mitigated by PR #78; protection pending Owner |
| R4 | Built-in source list in the brief consists largely of unlicensed streaming sites | High | High (legal, store, user trust) | Do not ship them as built-ins; Owner decides a licensed/user-owned source set | Owner | Decision needed |
| R5 | `TraktHistoryServiceTest` "removing a movie by tmdb id" failed on unchanged code | Medium | Low (CI noise) | Track reruns; fix shared-state/async race if it recurs | CEO agent | Observing |
| R6 | Branding regressions are visual (wordmark PNGs) and invisible to text checks | Medium | Medium | Device/emulator screenshots on each merge | Owner device check | Open |
| R7 | Integration doc points at missing merge tools | High | Medium | Restore or remove the references before the next upstream merge | CEO agent | Open |

Rollback: every change is an isolated commit on a feature branch merged via PR; revert the merge commit to roll back.
