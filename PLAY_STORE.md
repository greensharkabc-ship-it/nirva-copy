# Publishing Nirva on Google Play

Everything Play Console asks for, filled in. Upload file: `android/app/build/outputs/bundle/release/app-release.aab`
(build with `cd android; .\gradlew.bat bundleRelease`). Raise `versionCode` in `android/app/build.gradle.kts` for every upload.

| | |
|---|---|
| App name | Nirva |
| Package | `com.nirva.app.cloud` (can never change after the first upload) |
| Developer | Aastha (personal account) |
| Contact email | aastha.fy.76@gmail.com |
| Privacy policy | https://greensharkabc-ship-it.github.io/nirva-privacy/ |
| Data deletion page | https://greensharkabc-ship-it.github.io/nirva-privacy/delete.html |
| Category | Tools |
| Price | Free, no ads, no in-app purchases |

## 1. Before you can publish (your steps)

1. **Developer account:** play.google.com/console, one-time US$25 fee, identity verification (PAN/Aadhaar-linked ID), and verifying a phone and the contact email. Takes a few days.
2. **Testing rule for new personal accounts:** before you can publish to everyone, you must run a **closed test with at least 12 testers who stay opted in for 14 days in a row**. Add 12+ Gmail addresses (family and friends), share the opt-in link, and ask them to install it and keep it installed. Then apply for production access in the Console.
3. **App signing:** choose "Let Google manage and protect your app signing key" (Play App Signing). The key in `android/nirva-release.jks` becomes your *upload key*. Back up `nirva-release.jks` and `keystore.properties` somewhere safe. If you lose them, Google can reset the upload key, but only after a support request.

## 2. Store listing

**Short description (max 80):**
> Stuck on your phone? Tap the yellow dot, ask in Hindi or English, Nirva guides you.

**Full description:**
> Nirva helps older people and anyone new to smartphones use their phone with confidence, in their own language.
>
> A small yellow dot stays at the edge of the screen. Tap it and ask your question out loud, in Hindi, Hinglish or English: "How do I send a photo on WhatsApp?", "Turn on Wi-Fi", "Make the text bigger". Nirva looks at the screen, says the next step aloud, and draws a circle around the right button. Tap it, and Nirva tells you the next step, until you're done.
>
> • Voice first: no typing, clear slow speech, big text
> • Hindi, Hinglish and English
> • Works in any app: WhatsApp, Settings, YouTube, Camera and more
> • Nirva only points; it never taps, types or changes anything for you
> • Safe with money: Nirva never reads payment, banking, OTP or password screens and warns you about them
> • Private: nothing is read unless you tap the dot, numbers are hidden on your phone, and nothing you say or see is stored
>
> Nirva uses Android's Accessibility service to read the screen when you tap the dot and to show the dot and pointer over other apps. You'll see a clear explanation and must agree before anything is turned on.
>
> Free. No ads. Made in India.

**Graphics you need:** app icon 512×512 PNG, feature graphic 1024×500, at least 2 phone screenshots (setup, consent screen, the dot pointing at a button).

## 3. App content (Policy > App content)

| Section | Answer |
|---|---|
| Privacy policy | URL above |
| Ads | No ads |
| App access | All functionality available without login. Add a note: "No account. To test: open the app, agree on the 'Before you start' screen, allow the microphone, turn on Nirva in Settings > Accessibility, then open any app, tap the yellow dot and speak." |
| Content rating | Questionnaire, category "Utility, Productivity, Communication or Other". Answer No to violence, sexual content, language, controlled substances, gambling. User interaction: No (users can't talk to each other). Shares location: No. Expected result: Everyone / 3+ (IARC). |
| Target audience | 18 and over only. Not designed for children. |
| News app | No |
| Government app | No |
| Financial features | None |
| Health | No |
| Data safety | See section 4 |
| Accessibility API | See section 5 |

## 4. Data safety form

- Does your app collect or share any of the required user data types? **Yes**
- Is all user data encrypted in transit? **Yes**
- Do you provide a way for users to request that their data is deleted? **Yes**. In-app "Delete my data", and the URL above.
- Account creation: **No** (the app makes a random ID with no login; users never create an account).

| Data type | Collected | Shared | Processed ephemerally | Required | Purposes |
|---|---|---|---|---|---|
| Audio > Voice or sound recordings | Yes | No | **Yes** | Yes | App functionality |
| App activity > Other user-generated content (the spoken question as text) | Yes | No | **Yes** | Yes | App functionality |
| App activity > App interactions (masked text on screen, which app is open) | Yes | No | **Yes** | Yes | App functionality |
| Device or other IDs (random Nirva account ID) | Yes | No | No | Yes | App functionality, Fraud prevention, security and compliance |
| App info and performance > Diagnostics (sent by Google ML Kit) | Yes | No | No | Yes | Analytics |

"Shared" means sending data to a third party for its own use. Sarvam AI, AWS and Supabase only process data on Nirva's behalf, so Play counts them as service providers, not sharing. Check Google's own [ML Kit data disclosure](https://developers.google.com/ml-kit/android-data-disclosure) when filling the last row, in case it has changed.

## 5. Accessibility API declaration

Nirva does **not** set `isAccessibilityTool` (it is a help tool, not designed primarily for people with disabilities), so Play asks for a declaration.

- **Feature that uses the Accessibility API:** "Nirva's core feature is voice guidance through other apps. When the user taps Nirva's floating dot and asks a question, the Accessibility service reads the current screen's text and button labels, so Nirva can tell the user which button to tap next and draw a highlight around it. It also shows the floating dot and highlight over other apps, and detects when the user taps the highlighted button, to give the next step."
- **What data is collected and why:** "Only after the user taps the dot: on-screen text with all numbers removed on the device, and the name of the open app, sent to our server to work out the next step. Not stored. Password, OTP and payment screens are never read. Nirva never performs actions, taps or types on the user's behalf."
- **Prominent disclosure:** shown in the app on the "Before you start" screen, before the microphone and accessibility permissions are requested. The user must tap "I agree, continue". Nothing is read or sent before that, and the dot does not appear.
- **Video (required):** record the phone screen (realme: pull down quick settings > Screen recorder). Show, in one take: opening Nirva → Language → the "Before you start" disclosure screen → tapping "I agree" → allowing the microphone → Android Settings > Accessibility > Nirva → turning it on → opening WhatsApp or Settings → tapping the dot → asking a question → Nirva pointing at a button. Upload it to YouTube as **Unlisted** and paste the link.

## 6. Release steps

1. Testing > Closed testing > create a track, upload the `.aab`, add your 12+ testers, roll out.
2. Wait 14 days with 12+ testers opted in, then Dashboard > "Apply for production".
3. Production > create release > same or newer `.aab` > roll out to India (or more countries).

## Costs to watch

- Supabase free plan pauses after 7 days without traffic, and has a monthly limit on function calls. With real users, move to the Pro plan (about US$25 a month).
- Sarvam and AWS bill per use. The backend caps the whole app at 3,000 planner calls, 1,500 speech-to-text calls and 6,000 voice lines per day (`public.global_cap` in `supabase/migrations/20261202100000_privacy_and_caps.sql`). Raise them as users grow.
