# Nirva — Product Requirements Document

Last updated 22 Nov 2026 · Live version: [Claude Docs](https://claude.ai/artifact/93XJDSzYTG8thcrJPL2tAu) (edit there; this file is a snapshot)

## Overview

Nirva is a free Android helper for older adults: an orange dot floats over every app, and when they get stuck they tap it and ask out loud in Hindi, Hinglish or English. Nirva reads the screen, then either guides them one tap at a time with a spoken step and a ring around the right button, or, with their OK, does the taps for them.

**Problem.** Many older users can take calls and read WhatsApp but stall on multi-step tasks: sending a photo, making text bigger, starting a video call. Today they wait for a son, daughter or grandchild to help. Menus, small icons and English labels assume a confident user.

**Promise (welcome screen).** "Phone mein kahin atak jaayein, to dot dabakar boliye." Stuck on your phone? Tap the dot and ask by speaking.

**What sets it apart**

- Lives on top of any app; nothing new to find or open.
- Voice-first, in the language mix people actually speak (Hinglish).
- Teaches first, does it only when asked ("Aap hi kar dijiye"), and asks before anything is sent.

## Target users

The primary user is an older adult (about 60+) on an Android phone who uses WhatsApp, YouTube and calls every day but phones a child for anything new. The secondary user is that child, who installs the phone today and takes the help calls. Personas below are illustrative.

| Persona | Who | Uses the phone for | Gets stuck on | Needs from Nirva |
| --- | --- | --- | --- | --- |
| Dadi | 72, Hindi speaker, reads Devanagari slowly, little English | WhatsApp video calls with grandchildren, YouTube bhajans | Camera off during a video call, can't find mute, sent a photo to the wrong group | Slow Hindi voice, one step at a time, a way to undo mistakes |
| Papa | 66, retired, Hinglish, reads Roman script and basic English | WhatsApp, Facebook, news, sharing videos and links | Sharing a post, Facebook settings, sending a document, bigger text | Quick answers, "do it for me", no lectures |
| Ravi (family helper) | 30 to 45, lives in another city | Sets up the parent's phone, answers repeat questions on calls | Explaining taps over a voice call | Easy setup, confidence the parent is safe; role in product still open |

**Abilities and limits that shape the design**

- **Vision:** weak near vision; needs large text and high contrast.
- **Hearing:** often reduced; every spoken line also shows as text, volume and speed adjustable.
- **Hands:** tremor and imprecise taps; large targets, no long-press, swipe or drag needed.
- **Memory:** steps get forgotten mid-task; one step on screen at a time, repeat on demand.
- **Reading:** some read only Devanagari, some only Roman Hinglish; English UI words confuse.
- **Trust:** fear of breaking the phone or losing money; every action needs a clear way back.
- **Devices:** budget to mid-range Android 9+ phones with OEM skins (Xiaomi, Samsung, Vivo, Oppo, Realme), aggressive battery savers, patchy mobile data.

## Goals, non-goals and success metrics

The MVP succeeds if an older user can get unstuck in the apps they use most, by voice, without phoning family, and trusts Nirva enough to keep the dot on.

**Goals**

1. Get unstuck anywhere: tap the dot over any app, say the problem, get help in under 10 seconds.
2. Finish the task: guided step by step, or done for them on request.
3. Fix mistakes: undo common slips, such as a photo sent to the wrong group.
4. Earn trust: nothing happens without consent; no automation near money or OTPs.
5. Self-serve setup: an older user (or a child on their behalf) completes setup in one sitting.

**Non-goals for MVP**

- iPhone support.
- Automating payments, banking, UPI, OTP or password entry (Nirva guides only and warns).
- General chatbot answers (news, weather, trivia) unrelated to using the phone.
- Scam detection, medicine reminders, emergency SOS.
- Monetisation; Nirva stays free during MVP.

**Success metrics** (proposed starting targets; confirm after the first pilot)

| Metric | Definition | Proposed MVP target |
| --- | --- | --- |
| Setup completion | Installs that grant all 3 permissions and reach "Nirva taiyaar hai" | 70% |
| Help success rate | Help sessions that end at "Ho gaya" with the task done | 60% |
| Understood first time | Spoken requests mapped to the right task without a retry | 85% |
| Time to help | Tap on dot to first spoken step | under 5 seconds (median) |
| Automation accuracy | Wrong taps per 1,000 automated steps | under 5; 0 money actions |
| Week-4 retention | Users with at least one help session in week 4 | 40% |
| Dot kept on | Users with the dot still enabled at day 30 | 60% |

## Feature inventory (v1 UI)

The v1 design has 10 screens across two journeys: a 3-step setup, then a help loop that runs over any app. The table lists what each screen shows and the capability it needs underneath. Screens are in [Nirva — v1 UI for review-png/](./Nirva%20—%20v1%20UI%20for%20review-png/).

| # | Screen | What the user sees | Capability behind it |
| --- | --- | --- | --- |
| 1 | Welcome | "Namaste", large mic dot, bilingual tagline, "Shuru karein / Start", "Free to use" | First-run intro in Devanagari and English |
| 2 | Language (step 1 of 3) | Hindi, Hinglish, English cards, each with a speaker button to hear a sample; Hinglish preselected | Language choice with audio preview |
| 3 | Permissions (step 2 of 3) | "Madad ke liye 3 ijazat chahiye": Aawaz sunna (mic), Dot ko screen par rakhna (draw over apps), Screen dekhna (read screen). One at a time, each marked "Ho gaya", "Ab yeh ijazat dijiye" or "Iske baad" | Sequential permission flow, a plain reason per permission, privacy note on screen reading |
| 4 | Ready (step 3 of 3) | "Nirva taiyaar hai", picture of the dot on a phone, three sample questions, "Abhi try karein" | Teaches where the dot lives; seeds first questions |
| 5 | Dot over any app | Orange mic dot on the screen edge over a WhatsApp-style chat; hint "Madad chahiye? Dot dabaiye." | Always-on floating overlay; first-use hint |
| 6 | Listening | Sheet "Boliye, hum sun rahe hain", live waveform, transcript "Aapne kaha...", "Bol diya" and "Band karein" | Voice capture, live speech-to-text, explicit done and cancel |
| 7 | Step-by-step guide | Card "Step 1 of 3": "Neeche baayein taraf, clip wala gol button dabaiye." Orange ring and "Yeh button" pointer on the real button; "Dobara sunaiye", "Aap hi kar dijiye", close | Screen understanding, task plan, on-screen highlight, spoken step, repeat, switch to automation |
| 8 | Do it for me | Sheet "Kya Nirva yeh kaam kar de?" with the task ("Ravi ko photo bhejna") and three promises: buttons pressed for you, you pick the photo, asked before sending. "Haan, kar dijiye" or "Nahin, khud karna hai" | Automated taps with explicit consent; human keeps the choice and the final send |
| 9 | Done | Green tick, "Ho gaya. Photo Ravi ko bhej di gayi." "Kuch aur poochhna hai" or "Bas, band karein" | Completion confirmation; follow-up or exit |
| 10 | Settings | Bhasha; Bolne ki raftaar (Dheere / Normal); Akshar ka size (3 steps); Dot ka size (Chhota / Bada); "Kaam karne se pehle poochhna" toggle; "Dot ko band karein" | Personalisation, consent toggle for automation, turn the dot off |

![Help loop: Nirva shows first and acts only after a yes](prd-assets/help-loop.png)

Every sheet also has "Band karein"; closing at any step leaves the phone unchanged. Payment, banking, OTP and PIN screens stop at the safety gate and get guide mode only.

## Functional requirements

The MVP needs 8 capability areas plus a launch catalogue of about 40 tasks in 7 apps. The v1 screens set the direction, not the final design. P0 = must ship in MVP, P1 = ship if time allows, P2 = later.

### F1. Setup

| ID | Requirement | Priority |
| --- | --- | --- |
| F1.1 | Welcome in both Devanagari and the chosen script; one big "Start" button | P0 |
| F1.2 | Language pick with a spoken sample per option; default from the phone's language | P0 |
| F1.3 | Ask permissions one at a time, each with a one-line spoken reason; open the exact system toggle and return to Nirva by itself | P0 |
| F1.4 | Inside system settings, show the ring and voice on the exact toggle to switch on (system screens are the hardest part of setup) | P0 |
| F1.5 | Guide the user to exempt Nirva from battery saver and enable autostart on Xiaomi, Vivo, Oppo, Realme and Samsung | P0 |
| F1.6 | End setup with one safe practice task ("Akshar bade kaise karun?") | P1 |
| F1.7 | A child can complete setup on the parent's phone in person, then hand it over | P1 |

### F2. Floating dot

| ID | Requirement | Priority |
| --- | --- | --- |
| F2.1 | Dot stays visible over every app, including during WhatsApp and phone calls | P0 |
| F2.2 | A single tap starts listening; no long-press, swipe or drag needed for anything | P0 |
| F2.3 | Dot sits on the screen edge, two sizes, and moves away by itself when it covers a button Nirva is pointing at | P0 |
| F2.4 | Dot survives restarts, battery saver and app updates; if killed, a notification brings it back | P0 |
| F2.5 | Hint bubble "Madad chahiye? Dot dabaiye." for the first 3 days | P1 |
| F2.6 | "Thodi der chhupa do" hides the dot for 1 hour | P1 |

### F3. Voice request

| ID | Requirement | Priority |
| --- | --- | --- |
| F3.1 | Listening sheet with live transcript; stops after about 2 seconds of silence or on "Bol diya" | P0 |
| F3.2 | Understands Hindi, Hinglish, English and 2 to 3 regional languages, including mixed speech, slow speech and regional accents | P0 |
| F3.3 | Not understood: "Samajh nahi aaya, dobara boliye" plus 3 likely tasks as big buttons | P0 |
| F3.4 | Asks one short question when the request is ambiguous ("Kis group mein?") | P0 |
| F3.5 | Typed request as a fallback | P2 |

### F4. Screen understanding and planning

| ID | Requirement | Priority |
| --- | --- | --- |
| F4.1 | After a tap on the dot, read the current screen to know the app, the screen and the state (camera off, muted) | P0 |
| F4.2 | Turn the request into a step plan and re-read the screen after every step, so the plan adapts | P0 |
| F4.3 | If the task belongs to another app, offer to open it | P0 |
| F4.4 | Unknown or unsupported task: say so plainly ("Yeh main abhi nahi seekha") and log it for the catalogue | P0 |

### F5. Guide mode (show me)

| ID | Requirement | Priority |
| --- | --- | --- |
| F5.1 | One step per card, "Step n of N", spoken and written, with a ring and "Yeh button" pointer on the real button | P0 |
| F5.2 | Describe buttons by place and look ("neeche baayein, clip wala gol button"), never by icon or English menu names | P0 |
| F5.3 | Move to the next step when the user taps the right thing; on a wrong tap, gently bring them back | P0 |
| F5.4 | "Dobara sunaiye" repeats the step; "Aap hi kar dijiye" switches to do-it-for-me; close exits | P0 |
| F5.5 | The card never covers the target button | P0 |

### F6. Do it for me

| ID | Requirement | Priority |
| --- | --- | --- |
| F6.1 | Consent sheet: task name, what Nirva will press, what the user still chooses, and that it asks before sending | P0 |
| F6.2 | Taps run visibly and slowly enough to follow; a large "Ruko" button stops at any moment | P0 |
| F6.3 | Personal choices stay with the user: which photo, which contact when there are two Ravis | P0 |
| F6.4 | Final actions (send, post, delete, call) need a spoken and on-screen confirm while "Kaam karne se pehle poochhna" is on (default on) | P0 |
| F6.5 | Never automates payment, banking or UPI apps, OTP, PIN or password fields; guide mode only, with a warning not to share OTP or PIN | P0 |
| F6.6 | Works only in the launch app list; elsewhere falls back to guide mode | P0 |

### F7. Fix a mistake

| ID | Requirement | Priority |
| --- | --- | --- |
| F7.1 | "Galat group mein photo chali gayi": find the message and delete it for everyone; if the time limit has passed, say so and offer delete for me | P0 |
| F7.2 | Undo common slips: unmute, camera back on, exit a screen opened by mistake, flight or silent mode off | P0 |
| F7.3 | Leave a group joined by mistake, unblock a contact, restore a deleted chat from archive | P1 |

### F8. Finish and settings

| ID | Requirement | Priority |
| --- | --- | --- |
| F8.1 | "Ho gaya" with a one-line summary of what changed; "Kuch aur poochhna hai" or "Bas, band karein" | P0 |
| F8.2 | Settings: language, speech speed (Dheere default), text size (3 steps), dot size, ask-before-acting toggle, volume, turn dot off | P0 |
| F8.3 | Turning the dot off explains how to turn it back on, by voice and text | P0 |
| F8.4 | One-tap feedback after Done: "Madad hui?" haan or nahi | P1 |
| F8.5 | Change settings by voice ("aawaz dheere karo") | P1 |

### Launch task catalogue (proposed)

| App | Tasks in MVP | Mode |
| --- | --- | --- |
| WhatsApp | Send photo, video or document; start voice or video call; camera on or off and switch camera in a call; mute; voice message; forward or share; delete for everyone; find a chat; block a number | Guide + do it for me |
| Phone and contacts | Call someone, save a number, speaker on, see missed calls | Guide + do it for me |
| Camera and gallery | Take a photo or selfie, find a photo, share a photo | Guide + do it for me |
| Phone settings | Bigger text, brightness, volume, Wi-Fi, mobile data, Bluetooth, silent and flight mode | Guide + do it for me |
| YouTube | Search and play, pause, full screen, subtitles, share a video | Guide + do it for me |
| Facebook | Share a post, find a family member's post, like or comment, who can see my post | Guide + do it for me |
| Payment apps (Google Pay, PhonePe, Paytm) | How to check a payment, how to scan a QR | Guide only, never automated |

## Senior UX and accessibility principles

Every screen asks one thing, says it out loud, and has a big way out. These rules apply to all Nirva surfaces, including the overlay cards drawn on top of other apps.

1. **Say it and show it.** Every instruction is spoken and written; "Dobara sunaiye" is always one tap away.
2. **One decision per screen.** One full-width primary button at the bottom; at most one outlined secondary.
3. **Big targets.** Touch targets at least 56 dp, buttons 64 dp tall, 16 dp apart.
4. **Big text.** Body at least 18 sp at the default size, titles 28 sp; respect the phone's own font size.
5. **Contrast and colour.** Text meets WCAG AA 4.5:1; status never by colour alone (tick plus "Ho gaya").
6. **Plain words.** "Ijazat" not "permission", "dot ko screen par rakhna" not "overlay"; keep a shared copy glossary per language.
7. **No hidden gestures.** No long-press, swipe, drag or double-tap anywhere in Nirva.
8. **Slow by default.** Speech speed starts at "Dheere"; no timeouts that rush the user.
9. **Always a way out.** "Band karein" on every sheet; closing never changes anything on the phone.
10. **Never blame.** Wrong tap or unclear speech gets "Koi baat nahi" and a next step, not an error.
11. **Show progress.** "Step n of N" on every multi-step flow.
12. **Feel it.** A short vibration and sound when the dot is tapped and when a task is done.

**Review notes on the v1 screens** (to resolve in the next design pass)

- Permissions copy says the screen is read only when the dot is pressed "kam se kam 3 second"; elsewhere the dot is a single tap. Pick one; a long-press is hard for shaky hands.
- Hinglish is preselected on the language screen; default should follow the phone's language.
- Screens mix Devanagari and Roman Hinglish on one screen; after the language pick, use one script.
- The dark first-use hint can be mistaken for a chat message; give it a distinct Nirva style.
- Settings has no volume control and no sample to hear the new speech speed.
- The smallest text size in Settings is likely too small for this audience; start the scale at medium.

## Safety, privacy and family

Nirva can see the screen and tap for the user, so it must behave like a careful helper: it looks only when asked, never touches money, and keeps as little as possible.

**Safety rules (all P0)**

- Never automates payment, banking or UPI apps, or any OTP, PIN or password field (F6.5).
- If a request involves sharing an OTP or PIN, or installing a screen-sharing app such as AnyDesk or TeamViewer, Nirva refuses and warns in plain words.
- Risky phone actions (factory reset, uninstalling apps, clearing app data) are guide-only, with a warning before each step.
- Nirva never calls, messages or posts on its own initiative; every send needs the user's confirm.
- A visible "Ruko" button stops any automation immediately.

**Privacy rules (all P0)**

- The screen is read only during an active help session started by a tap on the dot; the dot glows while Nirva can see the screen.
- Password, OTP and PIN fields are never captured; phone numbers and message text are masked before leaving the phone where the task allows.
- Voice audio is not stored; text transcripts are kept 30 days for quality, then deleted. Longer retention only with opt-in.
- Consent notice in the user's language at setup; delete-my-data by voice or from Settings.
- Compliance with India's DPDP Act 2023 and Google Play's accessibility-service policy; both need legal review before launch.

**Family role: open decision**

The v1 screens show no family features. The MVP proposal is in-person setup by a child (F1.7) only; the options below are candidates for after MVP.

| Option | What it does | Why it helps | Risk |
| --- | --- | --- | --- |
| Call family from the dot | When Nirva can't help, "Ravi ko bulao" starts a WhatsApp video call to a saved contact | Keeps today's safety net, one tap away | Needs contact setup; adds back the dependency Nirva aims to reduce |
| Remote setup | A child sets language, text size and contacts from their own phone via a link | Removes the hardest part of setup for the elder | Account and pairing system; privacy of the elder |
| Family updates | Child gets a weekly note of what the parent got help with, or a ping on repeated failures | Peace of mind; shows where the parent struggles | Can feel like surveillance; needs the elder's consent |

## Technical architecture

Nirva is a native Android app with three system hooks (overlay, accessibility service, microphone) and a cloud planner that decides the next step one screen at a time. Safety rules run on the phone, before any tap, not only inside the AI prompt.

![Architecture: every tap passes the on-phone safety gate first](prd-assets/architecture.png)

Screen data leaves the phone only through the privacy filter, and every step that comes back passes the safety gate before Nirva draws a ring or taps.

**On the phone**

- **Overlay service:** a foreground service draws the dot, cards and highlight rings over other apps (draw-over-apps permission).
- **Accessibility service:** reads the current app's screen tree, watches for screen changes, and performs taps and scrolls for do-it-for-me. Takes a screenshot as a fallback on Android 11+ when the tree is poor (web views, games).
- **Voice:** microphone capture with on-device silence detection; streaming speech-to-text; slow, natural text-to-speech in each language.
- **Safety gate:** blocks payment and banking apps, OTP, PIN and password fields, and risky actions before they reach the planner or the accessibility service. Block lists update remotely.
- **Privacy filter:** masks numbers and message text in the screen tree before upload where the task allows.

**In the cloud**

- **Planner:** an LLM gets the request, the masked screen tree, the app and the steps so far, and returns the next step: target element, spoken line, and guide or tap.
- **Task catalogue:** tested recipes for the launch tasks ground the planner and are updated when apps change their screens.
- **Speech:** speech-to-text and text-to-speech providers for Indian languages, to be chosen by testing (candidates: Google Cloud, Sarvam AI, Bhashini).
- **Logs and metrics:** anonymised events and 30-day transcripts feed the success metrics.

**Constraints**

- Minimum Android 9 (API 28); screenshot fallback only on Android 11+.
- Latency budget from tap to first spoken step: under 5 seconds on 4G (speech-to-text about 1 s, planning about 2 s, speech about 0.5 s).
- Low data use: send the screen tree as text; screenshots only when needed.
- OEM battery savers (Xiaomi, Vivo, Oppo) kill background services; setup must handle autostart and battery exemptions (F1.5).
- WhatsApp, YouTube and Facebook change their screens often; the catalogue needs weekly checks on the top phone models.
- Google Play allows the accessibility service only with a prominent disclosure and a policy declaration; Nirva should apply as an accessibility tool. Rejection is a launch risk.
- Cost per help session (speech plus planner) needs a budget while Nirva is free.

## Technical feasibility on Android

Every MVP feature can be built on Android 9+, and most of it is standard Android work. One Google Play rule reshapes the design: an app may not use the accessibility service to let AI plan and carry out taps on its own, though fixed, human-written if-then scripts are allowed. Guide mode is unaffected; do it for me has to change (see the last part of this section).

### What Android and Google Play allow

| Capability | Possible? | How | Limit |
| --- | --- | --- | --- |
| Dot over every app | Yes | Accessibility overlay window drawn by Nirva's accessibility service | Exists only while the accessibility service is on; no draw-over-apps permission needed |
| Ring on a button without blocking the tap | Yes, as an accessibility overlay | Android treats accessibility windows as trusted, so taps pass through | Ordinary draw-over-apps windows block taps beneath them on Android 12+ |
| Read the screen | Yes, in most apps | Screen tree: text, labels, button positions; screenshot on Android 11+ | Banking apps and fields marked sensitive are hidden; secure screens screenshot as black; games expose little |
| Know the user tapped the right button | Yes | Accessibility click and screen-change events | Works on all supported versions |
| Tap for the user | Yes technically; Play limits it | Accessibility click, long-press and gesture actions | AI-planned autonomous actions are banned; fixed if-then scripts allowed; accessibility tools exempt |
| Jump straight to a chat, call, camera or share sheet | Yes | Standard Android intents (WhatsApp chat by number, dialler, share photo, YouTube search) | The final send stays a tap by the user |
| Hear the user | Yes, after a tap on the dot | Microphone while Nirva's listening sheet is open | Android limits microphone use in the background |
| Speak back slowly | Yes | Built-in text-to-speech with Hindi and major Indian languages, offline, adjustable speed | Some voices sound robotic; cloud voices sound better |
| Understand Hindi, Hinglish, regional speech | Yes | Cloud speech-to-text (Google, Sarvam AI, Bhashini) or Android's built-in recogniser | Mixed Hinglish and older voices need testing per vendor |
| Change phone settings directly | Partly | Volume and torch directly; Wi-Fi, internet and volume pop-up panels (Android 10+); text size and brightness with the "modify system settings" permission | Apps cannot switch flight mode; guide only |
| Keep running all day | Mostly | Android keeps accessibility services alive | Xiaomi, Vivo and Oppo battery managers can kill it; needs autostart steps |
| Install for the pilot | Play Store only | Play Console closed testing track | APK installs need "Allow restricted settings" before Accessibility can be turned on (Android 13+); Play Protect in India blocks internet-sideloaded apps that ask for Accessibility |

### How hard each feature is

| Feature | PRD ref | Difficulty | Why |
| --- | --- | --- | --- |
| Setup, language and settings screens | F1.1, F1.2, F8.2 | Easy | Standard app screens |
| Floating dot and listening sheet | F2.1 to F2.3, F3.1 | Easy | Accessibility overlay; Nirva's own screen while the mic is on |
| Spoken steps at slow speed | F5.1, F8.2 | Easy | Built-in text-to-speech, speed adjustable |
| Open a chat, call, camera, share sheet or YouTube search | F4.3, catalogue | Easy | Standard intents; no scripted taps, no policy risk |
| Volume, torch, Wi-Fi and mobile data | Catalogue | Easy | Direct controls and settings panels |
| Ring on the right button, detect the tap | F5.1, F5.3 | Easy | Positions and click events come from the screen tree |
| Hinglish, regional languages, older voices | F3.2 | Medium | Vendor choice; test with the 50 pilot users |
| Guide mode in WhatsApp, YouTube, Camera, Phone | F4, F5 | Medium | AI reads the screen tree well; accuracy needs a tested catalogue |
| Guided setup inside system settings | F1.3, F1.4 | Medium | Accessibility settings screens differ by phone maker; biggest drop-off risk |
| Battery saver and autostart fixes | F1.5, F2.4 | Medium | A different settings page per maker and Android version |
| Phone settings tasks (text size, brightness) | Catalogue | Medium | Layouts differ by maker; direct change needs an extra permission |
| Unmute or camera back on during a call | F7.2 | Medium | Call screen is readable, but its buttons can auto-hide |
| Do it for me inside apps | F6 | Hard | Must be fixed, human-written scripts to meet Play policy; scripts break when apps update |
| Delete for everyone | F7.1 | Hard | Find the right message, long-press, time limit; destructive if wrong |
| Facebook tasks | Catalogue | Hard | Custom screens that change often, with fewer labels |
| Screenshot fallback for poorly labelled apps | F4.1 | Hard | Android 11+ only; slower, costlier, carries more private data |
| Wake word ("Hey Nirva") without a tap | Not in PRD | Hard | Always-on mic needs a permanent notification and drains budget-phone batteries |
| Automating payments, OTP or PIN | F6.5 | Not feasible | Banking apps hide their screens from non-accessibility-tool services; also our own rule |

### What this changes in the PRD (recommended, not yet applied)

1. **Two permissions, not three.** Draw the dot and rings as accessibility overlays and drop "Dot ko screen par rakhna". This also avoids Android 12+ blocking the user's tap under the ring.
2. **Do it for me runs fixed scripts.** Each catalogue task gets a human-written script; the AI only understands the request and fills in names (which chat, which contact). Guide mode stays AI-planned because the user does the tapping.
3. **Shortcuts before taps.** Use intents to jump straight to the chat, call, camera or share sheet; script only the taps that remain.
4. **Pilot through Play Console closed testing,** not APK files sent on WhatsApp.
5. **Policy route.** Standard Play declaration with an in-app disclosure, tick-to-agree consent and a demo video. Apply for accessibility-tool status only if Nirva is positioned for age-related vision, hearing, motor or memory impairments; Play lists general assistants as not qualifying.

Sources: [Google Play AccessibilityService policy](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en) · [Android 12 behaviour changes](https://developer.android.com/about/versions/12/behavior-changes-all) · [Allow restricted settings, Google help](https://support.google.com/android/answer/12623953?hl=en) · [ESET note on APK installs and Accessibility](https://support.eset.com/en/kb8366-accessibility-restriction-on-android-13-for-apps-installed-from-apk-file) · [Play Protect fraud protection pilot in India, 3 Oct 2024](https://blog.google/intl/en-in/products/launching-enhanced-fraud-protection-pilot-in-india/)

## Release plan

The MVP reaches the Play Store in about 13 weeks, around 22 February 2027, in three phases: prove guide mode with real seniors first, then widen to the full catalogue, then add do-it-for-me. Each phase ends at a gate tested with older users, not just internally.

![MVP roadmap: guide mode proves itself before Nirva taps for anyone](prd-assets/roadmap.png)

Phase 1 cannot start its full build until the regional languages, design owner, dot behaviour and the pilot users' phone models are settled (first four open questions below); the 50 pilot users are already lined up. Year-end leave falls inside Phase 1 and is the main schedule risk.

## Decisions and open questions

Seven scope calls are made; eleven questions remain, and the first four block Phase 1.

**Decided**

- Android only for MVP; no iPhone.
- Do-it-for-me in safe apps only; money, OTP and passwords are guide-only.
- Languages: Hindi, Hinglish, English plus 2 to 3 regional languages.
- Free during MVP; monetisation decided later.
- MVP on the Play Store in about 3 months.
- The v1 screens are a direction, not the final design.
- Pilot: 50 older users are already lined up.

**Open**

- [ ] Which 2 to 3 regional languages? Pick by what the 50 pilot users speak (for example Marathi, Bengali, Tamil).
- [ ] Who owns the next design pass on the v1 screens, and by when?
- [ ] Dot behaviour: single tap or a 3-second press before Nirva reads the screen?
- [ ] Which phone makers, models and Android versions do the 50 pilot users have? This sets the Phase 0 test phones.
- [ ] Family role after MVP: call family, remote setup, family updates, or none?
- [ ] Speech and AI vendors, and the cost ceiling per help session while Nirva is free.
- [ ] Is 30-day transcript retention acceptable? Opt-in for using sessions to improve Nirva?
- [ ] Play Store: apply as an accessibility tool; who handles the DPDP and policy legal review?
- [ ] Is Android 9 the right minimum, given the screenshot fallback needs Android 11?
- [ ] When Nirva can't help and there is no family feature, where does the user go next?
- [ ] Nirva's name and voice persona in each language and script.
