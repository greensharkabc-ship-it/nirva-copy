# Nirva Android app

Native Kotlin app (Jetpack Compose UI, minimum Android 9). Product: `../PRD.md`. Look: `../DESIGN.md`. Architecture: the TRD in Claude Docs.

## What is in here

| Part | Files | State |
| --- | --- | --- |
| Setup: welcome, language, permissions, keep-Nirva-on, ready | `ui/setup/SetupScreens.kt` | Built, tested on emulator |
| Settings + turn-dot-off confirm | `ui/settings/SettingsScreen.kt` | Built, tested on emulator |
| Words in Hinglish, Hindi, English | `i18n/Copy.kt` | Marathi and Bangla fall back to Hindi |
| Theme from DESIGN.md, Anek fonts | `ui/theme/Theme.kt`, `res/font/` | Fonts under OFL (`third_party/OFL-Anek.txt`) |
| Dot, yellow note, pink loop over other apps | `a11y/NirvaAccessibilityService.kt`, `overlay/` | Spike quality (plain Views); to move to Compose |
| Mic test with fallbacks | `spike/` | Spike only |
| Read aloud | `voice/Speaker.kt` | Android built-in voice until the speech bake-off |

## Build and run

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)/libexec/openjdk.jdk/Contents/Home"
export ANDROID_HOME="$(brew --prefix)/share/android-commandlinetools"
./gradlew assembleDebug                      # app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb logcat -s NirvaSpike                     # dot, mic, screen-reading and tap results
```

On the original dev Mac, Java could not download Gradle from GitHub's file host, so Gradle 8.11.1 was fetched with curl into `~/.gradle/manual/gradle-8.11.1` and run directly. Other machines can use `./gradlew`.

## Phase 0 spike results

Emulator: Android 15 (API 35), 720 x 1600 at 320 dpi (360 x 800 dp), 3 GB RAM. Target app: Google Messages (no WhatsApp on the emulator). 23 Nov 2026.

| Check | Result | Evidence |
| --- | --- | --- |
| Dot shows over other apps | Pass | Dot over Android Settings and Messages; hidden on Nirva's own screens |
| Microphone starts from a tap on the dot, no extra screen | Pass on stock Android 15 | `MIC path=direct ok=true` |
| Read the current app's screen, find the attach button | Pass | Found `camera_gallery_button` ("Attach from camera or gallery") |
| Pink loop drawn around the real button | Pass | Loop and "Yahan dabaiye" tag at the button's bounds |
| User's tap reaches the button through the loop | Pass | `touch_pass_through=OK`; attach panel opened; no "untrusted touch" block |

Still needs a real phone (ideally Redmi or Vivo, and the pilot users' models):

- [ ] Microphone from the dot under each maker's restrictions (MIUI/HyperOS, Funtouch, ColorOS)
- [ ] WhatsApp's attach button id and labels in Hindi and English phone languages
- [ ] Dot survival after the phone's "clean memory" and battery saver
- [ ] Real voice levels with older speakers

## Findings that change the product

1. **Force-stop switches Nirva off.** When the app is force-stopped, Android removes Nirva from the enabled accessibility services. The dot disappears until the user turns it on again through the "full control" popup. Xiaomi, Vivo and Oppo memory cleaners do this. Setup step "Keep Nirva on" is essential, and Nirva needs a gentle reminder when it has been switched off.
2. **Android's "Allow Nirva to have full control of your device?" popup** is in English and has an Uninstall button. Setup now warns about it in the user's language and says to tap Allow; the in-settings guide (design screen 04) should speak over it.
3. **No notification permission during setup.** It added a second English system popup. It is only needed for the microphone fallback, so ask later if ever.
4. **Setup resumes where it stopped.** Users are sent to phone Settings mid-setup; if Android closes Nirva meanwhile, setup reopens on the same step.
5. **The dot hides on Nirva's own screens.** It covered setup buttons before.

## Help loop (v0.4, Supabase)

The app talks to Supabase project `nirva-mumbai` (region ap-south-1):
- **Sign-in:** each phone signs in anonymously on first run (`data/Cloud.kt`), with no login screen.
- **Help API:** `supabase/functions/help` handles `stt`, `tts` and `plan-step`. The Sarvam and Bedrock keys are Supabase secrets; the app holds none.
- **Database:** `devices`, `help_steps` and `usage_daily` (per-phone daily limits), all with row-level security. Voice audio and screen contents are never stored.

```bash
supabase functions deploy help --use-api      # after editing the function or supabase/functions/_shared/planner.js
supabase db push --remote                      # after adding a migration
```

For quick prompt testing without deploying, run the local copy and point `NIRVA_SERVER` in `app/build.gradle.kts` at it:

```bash
cd ../server && node --env-file=.env dev-server.mjs      # port 8787, same planner file
adb reverse tcp:8787 tcp:8787
```

Tap the dot and speak, or skip the mic while testing (note the inner quotes):

```bash
adb shell "am broadcast -a com.nirva.app.DEBUG_ASK --es text 'Mujhe phone mein likha hua bada karna hai'"
adb logcat -s Nirva NirvaHelp
```

Step types from the planner: `guide` (pink loop on one button), `scroll` (ask the user to slide the list), `ask`, `done`, `stop` (money/OTP/password), `unsupported`.
Nirva notices progress three ways: a click event (View apps), the pointed button disappearing (Compose apps send no click events for finger taps), or a scroll.

Tested on the emulator, 23 Nov 2026: "text bada karna hai" in Settings ran 6 steps (2 taps, 2 scrolls, 1 tap, 1 question) to "Ho gaya". Planner 1.4-3.6 s per step on gpt-oss-120b, medium effort.
Known gap: Google Messages' photo tray is drawn by another process; Nirva can't see inside it.
