# Nirva

A free Android helper for older people in India. A small yellow dot floats over every app; tap it, say what you need in Hindi, Hinglish or English, and Nirva points at the right button and says each step aloud.

| Folder | What it is |
|---|---|
| `android/` | The Kotlin app: the dot, voice, screen reading, the pink loop. See [android/README.md](android/README.md). |
| `supabase/` | Backend: database migrations, the `help` function (speech to text, voice, next-step planner), auth settings. |
| `server/` | Local tools only (dev server for prompt testing, voice samples). Never deployed. Keys live in `server/.env`, which is git-ignored. |
| `design/`, `DESIGN.md` | The "Parchi" design system and screen designs. |
| `PRD.md` | Product requirements. |

## Run it on your own phone (USB, your own keys)

The debug build talks only to `server/dev-server.mjs` on your laptop, over the USB cable. It doesn't sign in to Supabase. Keys stay in `server/.env` (`SARVAM_API_KEY`, `AWS_BEARER_TOKEN_BEDROCK`).

1. Phone: Settings > About phone > tap "Build number" 7 times, then Developer options > turn on **USB debugging**. Plug into the laptop and tap **Allow**.
2. Build once: `cd android; .\gradlew.bat assembleDebug` (needs JDK 17 and the Android SDK).
3. Install and start: `powershell -ExecutionPolicy Bypass -File server\phone.ps1 -Install`. Later, leave out `-Install`. Keep that window open.
   realme/OPPO/OnePlus: also turn on Developer options > **Install via USB**, or the install fails with `INSTALL_FAILED_VERIFICATION_FAILURE`.
4. On the phone, open **Nirva USB** (its own app id, `com.nirva.app.usb`, so it sits next to any other Nirva build) and follow its setup screens (allow the microphone, then Settings > Accessibility > Nirva > on). Some phones (Android 13+) need App info > ⋮ > "Allow restricted settings" first, because the app was not installed from Play.
5. Tap the yellow dot and speak.

- **Works only while plugged in:** unplugging, or closing the script window, stops help (Nirva says it's offline). Run the script again after plugging back in.
- **Text recognition:** reading pixels needs Android 11+.
- **Old phones:** Android 9 or newer is required.

## Environments (this copy)

| | Local | Prod |
|---|---|---|
| Server | `server/dev-server.mjs` on your laptop, over USB | Supabase project `nirva` (`lowmmotaetjdpjilnqdr`, Mumbai) |
| Android build | `debug` (`com.nirva.app.usb`, "Nirva USB") | `release` (`com.nirva.app.cloud`, "Nirva"), signed with `android/nirva-release.jks` |
| Used by | testing prompts with your own keys | real users, through Google Play (see [PLAY_STORE.md](PLAY_STORE.md)) |

Privacy (v1, 2 Dec 2026): the app shows a consent screen before any permission and sends nothing until the user agrees. The server stores only per-phone daily counts (30 days) and an anonymous ID (deleted after 90 days unused, or at once with Settings > "Delete my data"). Policy: https://greensharkabc-ship-it.github.io/nirva-privacy/ (source in `policy/`, published from the public `nirva-privacy` repo). If what the app collects changes, update the policy and raise `Prefs.CONSENT_VERSION`.

## How changes ship

1. Branch from `main`, open a pull request. **CI** builds the app, runs lint, and type-checks the function. The debug APK is attached to the run.
2. Merge to `main`. **Deploy to dev** updates `nirva-dev`: database changes, then auth settings, then the `help` function.
3. Test on a phone with the debug build.
4. Release (coming once the Play Console account exists): tag `vX.Y.Z`; production gets database changes, then the function, then a signed app bundle uploaded to Play internal testing.

Rules that keep old phones working (older users rarely update apps):
- Migrations only add. To undo something, write a new migration.
- The `help` function keeps old routes working; add new routes instead of changing old ones.

## Secrets

| Secret | Where it lives |
|---|---|
| Sarvam and AWS Bedrock keys | Supabase project secrets (each project), never in GitHub or the app |
| Supabase access token, database passwords | GitHub repository secrets; local copies in `server/.env` |
| Android upload key, Play service account | GitHub secrets (with the release workflow) and a password manager |
| Supabase publishable keys | In `android/app/build.gradle.kts`; public by design, row-level security protects the data |
