# MindBuddy — native Kotlin recreation (local, no paywall)

Local-first Kotlin/Compose recreation of MindBuddy 1.3.7 at feature parity, with the
paywall removed entirely (everything free, no IAP/ads/trackers). Package
`com.evertrail.mindbuddy`. Mindy is a local scripted CBT companion behind an
interface; community is skipped for now (code/data retained, no UI entry
point). No original backend is called and no extracted secrets are embedded. Authored CBT seed content needs clinical review before release.

Build on this VM: `./run-gradle.sh :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`
