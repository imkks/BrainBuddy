# MindBuddy — native Kotlin recreation (local, no paywall)

Local-first Kotlin/Compose recreation of MindBuddy 1.3.7 at feature parity, with the
paywall removed entirely (everything free, no IAP/ads/trackers). Package
`com.evertrail.mindbuddy`. Mindy is a local scripted CBT companion behind an
interface; community is skipped for now (code/data retained, no UI entry
point). No original backend is called and no extracted secrets are embedded. Authored CBT seed content needs clinical review before release.

Build on this VM: `./run-gradle.sh :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`

UI3 (2026-12-23): exact MindPoints/levels, exact mood catalog (22 emotions,
triggers/sleep/activities/symptoms), exact worksheet schemas, BA 3+3 with
0-8 ratings, per-weekday reminders, curated proven quiz with 3-score result
+ Promise + anchor onboarding, Today one-primary-action + 60-second bad-day
mode, streak freeze/comeback/planned rest, level-up celebration, weekly
review + Insights correlations, 24-country tap-to-call crisis card,
context-aware Mindy suggestions, home-screen widget + shortcuts.
AI backend and community remain deferred by user decision.
