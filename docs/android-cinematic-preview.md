# Android cinematic preview

Build a test APK with `./gradlew :app:assemblePreview`. The preview uses the separate application ID `com.example.potionsanddungeons.preview`, so it can be installed beside the regular version without touching its saved games or update channel. It uses the normal production game protocol, but does not install production APK updates.

The Android activity follows the user’s rotation setting and supports both portrait and landscape. A short landscape window uses touch-friendly rails around the door, a fixed board with an independently scrollable roster and controls, and the shared scene transitions. Portrait and narrow freeform windows can fall back to stacked layouts. The online room, preparation table, field editor, alchemy, reference book, and Red Eye lesson use the shared Compose scenes. Keyboard movement remains disabled on Android.

The Android preview shares the [interactive prologue](desktop-prologue.md) with desktop. Android plays the approved scene clips, with still frames for the pauses; no personal font is bundled.
