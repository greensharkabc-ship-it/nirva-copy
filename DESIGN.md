---
# gstack: design-md-format=spec
name: Nirva
description: Parchi — Nirva speaks on yellow family-note paper with ink words and a hand-drawn rani-pink loop; warm, patient, unmistakable on top of any app.
colors:
  parchi: "#FFE680"
  parchi-fold: "#F2CC4A"
  ink: "#1F1A17"
  pencil: "#5C534C"
  rani: "#D1106F"
  on-rani: "#FFFCF5"
  paper: "#FFFCF5"
  background: "#F4F2ED"
  rule: "#E6E1D8"
  primary: "#1F1A17"
  on-primary: "#FFE680"
  surface: "#FFFCF5"
  text: "#1F1A17"
  text-muted: "#5C534C"
  accent: "#D1106F"
  hazard: "#1F1A17"
  on-hazard: "#FFE680"
  scrim: "#1F1A17"
  dark-background: "#14120F"
  dark-surface: "#1E1B17"
  dark-text: "#F4EEE2"
  dark-text-muted: "#C9C0B2"
  dark-rule: "#3A342C"
typography:
  display:
    fontFamily: Anek Latin, Anek Devanagari, Anek Bangla, Anek Tamil
    fontWeight: 800
    fontSize: 40px
    lineHeight: 1.1
    letterSpacing: -0.01em
  instruction:
    fontFamily: Anek Latin, Anek Devanagari, Anek Bangla, Anek Tamil
    fontWeight: 700
    fontSize: 28px
    lineHeight: 1.2
  title:
    fontFamily: Anek Latin, Anek Devanagari, Anek Bangla, Anek Tamil
    fontWeight: 700
    fontSize: 22px
    lineHeight: 1.3
  body:
    fontFamily: Anek Latin, Anek Devanagari, Anek Bangla, Anek Tamil
    fontWeight: 500
    fontSize: 18px
    lineHeight: 1.5
  button:
    fontFamily: Anek Latin, Anek Devanagari, Anek Bangla, Anek Tamil
    fontWeight: 700
    fontSize: 20px
    lineHeight: 1.2
  label:
    fontFamily: Anek Latin, Anek Devanagari, Anek Bangla, Anek Tamil
    fontWeight: 600
    fontSize: 16px
    letterSpacing: 0em
rounded:
  sm: 4px
  md: 12px
  lg: 14px
  xl: 18px
  sheet: 22px
  full: 9999px
spacing:
  xs: 4px
  sm: 8px
  md: 16px
  lg: 24px
  xl: 32px
  2xl: 48px
components:
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    rounded: "{rounded.lg}"
    height: 60px
  button-secondary:
    backgroundColor: "{colors.paper}"
    textColor: "{colors.ink}"
    borderColor: "{colors.ink}"
    borderWidth: 2.5px
    rounded: "{rounded.lg}"
    height: 56px
  chit:
    backgroundColor: "{colors.parchi}"
    textColor: "{colors.ink}"
    borderColor: "{colors.ink}"
    borderWidth: 2px
    rounded: "{rounded.xl}"
  chit-fold:
    backgroundColor: "{colors.parchi-fold}"
    size: 30px
  highlight-loop:
    strokeColor: "{colors.rani}"
    strokeWidth: 6px
  pointer-tag:
    backgroundColor: "{colors.rani}"
    textColor: "{colors.on-rani}"
    borderColor: "{colors.ink}"
    rounded: "{rounded.md}"
  floating-dot:
    backgroundColor: "{colors.parchi}"
    borderColor: "{colors.ink}"
    borderWidth: 2.5px
    size: 64px
    rounded: "{rounded.full}"
  hazard-card:
    backgroundColor: "{colors.hazard}"
    textColor: "{colors.on-hazard}"
    rounded: "{rounded.xl}"
  segmented-selected:
    backgroundColor: "{colors.parchi}"
    textColor: "{colors.ink}"
    borderColor: "{colors.ink}"
    rounded: "{rounded.md}"
---

# Nirva

## Overview

**Creative North Star:** Parchi. In Indian homes, a son or daughter writes phone steps on a slip of paper and sticks it near the phone. Nirva is that slip, except it talks, points at the right button and waits. It serves the memorable thing the team chose: "a patient helper beside me".

**Product context:** Nirva is a free Android helper for people about 60+ in India who are not confident with phones. A floating dot sits over every app; the user taps it, speaks in Hindi, Hinglish, English or a regional language, and Nirva guides them one step at a time or does the taps with consent. Category peers: senior launchers (BIG Launcher, Simpli5), senior phones (Doro), Indian voice AI (Navana). See PRD.md.

**Mode per surface:**
- Overlay surfaces (dot, listening sheet, guide card, consent, done, stop, retry): Operate, drawn on top of other apps.
- Setup (welcome, language, permissions, ready): Operate, one decision per screen.
- Settings: Operate.
- Play Store listing and icon: Persuade.

**Reference sites:** https://biglauncher.com, https://www.doro.com, https://navana.ai, https://www.digit.in/features/apps/heres-how-simpli5-is-making-smartphones-more-accessible-for-seniors.html (research 22 Nov 2026). The category uses trust-blue or clinical green, tile grids and photos of smiling grey-haired couples. Nirva uses none of these.

**Key characteristics:**
- Yellow paper means "Nirva is talking to you". Nothing else in the app is yellow paper.
- A hand-drawn rani-pink loop means "press here". It draws once, then holds still.
- Every button has words. Nothing is icon-only.
- Hindi, Bangla and Tamil get the same care as English: one type family across scripts.
- No pictures of old people anywhere.

## Colors

**Strategy:** Committed. Parchi yellow owns Nirva's voice; ink carries words and actions; rani pink is reserved for pointing. White paper is the neutral for setup and settings.

**Light or dark:** Light by default. Users are at home in daylight or room light, usually with brightness turned up. Dark tokens exist for setup and settings only; parchi chits stay yellow with ink text in both modes, because paper is paper.

**Host-app rule:** WhatsApp is green, YouTube red, Facebook blue. Nirva never uses green, red or blue for its own surfaces or states, so an overlay can never be mistaken for the host app. Success is an ink tick inside the pink loop plus the words "Ho gaya". The stop state (OTP, PIN, payment) is an ink card with yellow text, like a hazard sign.

**Edges:** Parchi yellow against white host screens is only 1.24:1, and rani pink against dark WhatsApp green is 1.47:1. So every chit gets a 2px ink edge and a soft shadow, the floating dot gets a 3px white ring plus an ink edge, and the highlight loop is drawn with a white inner halo and an ink outer halo.

**Measured contrast (WCAG):** ink on parchi 13.9:1; pencil on parchi 6.0:1; parchi on ink (primary button) 13.9:1; white on rani 5.2:1; ink on paper 17:1; pencil on paper 7.4:1.

## Typography

**Family:** Anek by Ek Type, an Indian foundry, from Google Fonts (OFL). One variable family covers Latin (Anek Latin), Devanagari (Anek Devanagari), Bengali (Anek Bangla) and Tamil (Anek Tamil), with weight 100 to 800 and width 75 to 125. Verified live against the Google Fonts CSS API on 22 Nov 2026. Fallback: Noto Sans for the matching script.

**Roles:**
- Display (welcome "Namaste", "Ho gaya"): 800, 40sp, width 112%.
- Instruction (the one sentence to act on, on every chit): 700, 28sp (24 to 28sp on overlay cards), width 108%.
- Title (settings rows, sheet titles): 700, 22sp.
- Body: 500, 18sp minimum, line height 1.5 so Devanagari matras never collide.
- Button: 700, 20sp.
- Label (Step n / N, captions): 600, 16sp. Nothing smaller than 16sp ships.

**Script rule:** set each string in its own script's Anek face. Devanagari text is never smaller than the Latin text beside it.

**Text size setting:** three steps scale every role by 1.0, 1.15 and 1.3. Layouts must survive the largest step without truncating an instruction.

**Android loading:** bundle the Anek variable TTFs for the shipped scripts under `res/font/` (no runtime download); use Google Fonts in web previews.

## Layout

- Phone widths 360 to 412dp, single column, 16dp side gutters, 8dp grid.
- Setup screens: content at the top, one primary button pinned at the bottom with 22dp clearance from the gesture bar.
- Overlay chits dock to the top or bottom edge, whichever is farther from the target button, with 10dp margin from screen edges.
- Buttons stack vertically, full width, 12dp apart. Primary on top, secondary below.
- Settings: plain rows separated by 1px rules. No cards.

## Elevation & Depth

- Chits: 2px ink edge plus `0 10px 24px rgba(31,26,23,.22), 0 2px 4px rgba(31,26,23,.18)`.
- Floating dot: 3px white ring plus `0 8px 18px rgba(31,26,23,.35)`.
- Scrim behind sheets: ink at 28% (guide) or 50% (listening, consent). The host app stays visible.
- No glows, no gradients, no frosted glass.

## Shapes

- Chit: 18dp corners, except the top-right corner, which is a 30dp folded corner in parchi-fold with an ink edge.
- Bottom sheets: 22dp top corners, same folded corner.
- Buttons: 14dp corners. Segmented controls and tags: 12dp. No pill buttons.
- Floating dot: a circle, 64dp large or 52dp small.
- The loop: the brand path (see `assets/logo/`) scaled to the target plus 12dp, never a perfect circle.

## Components

- **Primary button:** ink fill, parchi text, 60dp tall. Pressed: moves 2dp down, shadow removed. Focus: 3px rani outline offset 3dp. Disabled: 45% opacity plus the words "Abhi nahi ho sakta".
- **Secondary button:** white fill, ink text, 2.5dp ink border, 56dp tall.
- **Quiet button:** underlined ink words, 52dp tall, for the third choice only ("Aap hi kar dijiye").
- **Voice first (overlays):** Nirva says every step aloud, so the screen over another app shows as little as possible. The user must always see the app they are using.
- **Caption strip (guide step):** a parchi subtitle strip, full width minus 10dp margins, docked top or bottom away from the target. Speaker mark plus "2/4" on the left, the instruction (19sp, 700, up to 4 lines) in the middle, "Band karein" (56dp, words) on the right. Tapping the words plays them again. About 80 to 110dp tall, never half the screen. Done and error messages use the same strip; "Ho gaya" fades after 9s.
- **Bubble:** one short parchi line beside the dot for states ("Boliye, hum sun rahe hain", "Ek second...", "Shabash..."). Not touchable; replaced by the caption strip when a step arrives.
- **Chit (big card):** only for the stop card now; guide steps use the caption strip.
- **Highlight loop + pointer tag:** loop around the real button; tag "Yahan dabaiye" (white on rani, ink edge, pointer triangle) placed above or below the loop, never covering it.
- **Listening:** no sheet. A soft "ting" means "speak now"; the dot gets a breathing rani ring and the bubble says "Boliye, hum sun rahe hain". It stops by itself after a pause; tapping the dot again means "Bas, bol diya".
- **Consent sheet:** task name, three plain promises (what Nirva presses, what you choose, that it asks before sending), then yes and no.
- **Done chit:** pink loop around an ink tick, "Ho gaya", one-line summary.
- **Stop card (hazard):** ink background, parchi text, hand icon plus the word "Ruko", explanation, one yellow button "Samajh gaya".
- **Not understood:** "Koi baat nahi", three likely tasks as secondary buttons, quiet "Dobara boliye".
- **Floating dot:** parchi circle, ink mic, white ring, ink edge. A rani ring breathes around it only while listening. Tap to talk. It can be dragged anywhere (optional, never required); on release it snaps to the nearer side edge and remembers the spot. After 6s idle it tucks about 40% past the edge at 55% opacity, and one tap on the visible part still starts listening.
- **Segmented control:** ink outline; the selected segment fills parchi.
- **Toggle:** ink track, parchi knob, and the word "Haan" or "Nahin" beside it.
- **States every component needs:** loading ("Ek second..."), offline ("Internet nahi mil raha"), error without blame, and the largest text size.
- **Compact layout instead of scrolling:** scrolling is a swipe, which these users should never need. When a screen does not fit at "Bade" or "Sabse bade" text, it drops secondary content: the language screen shows three languages plus "Aur bhashayein dekhein"; the permission screen shows only the current permission; at "Sabse bade" the small sub-labels under language names hide. Every screen must fit 360x780dp at all three sizes.
- **Host app under a sheet:** dim the host app (brightness 82% under guide cards, 66% under sheets); keep host text out from under Nirva's notes where the layout allows.

## Do's and Don'ts

- Do put every Nirva sentence on parchi and nothing else on parchi.
- Do give every button words, and keep every touch target at least 56dp.
- Do draw the loop once and let it hold still.
- Do show Hindi in Devanagari at full size, not as a small subtitle.
- Do keep one decision per screen.
- Don't use green, red or blue for Nirva's own states.
- Don't use photos or illustrations of elderly people, stock or drawn.
- Don't pulse, flash or loop animations on the target; no glowing circles.
- Don't put a card inside a chit; use plain text blocks inside it.
- Don't use long-press, swipe, drag or double-tap for anything the user needs. The one exception: the dot can be dragged to move it, because tapping already does everything.
- Don't cover the host app with large cards during guidance; use the caption strip (the stop card is the only big card).

## Motion

- **Approach:** minimal-functional.
- **Easing:** enter(ease-out) exit(ease-out) move(ease-in-out)
- **Duration:** micro(80ms) short(200ms) medium(300ms) long(600ms)
- Sheets slide up in 300ms; chits fade and settle 8dp in 200ms. The dot tucks and returns in 250ms.
- **The one authored moment:** the rani loop draws itself around the target in 600ms, starting 400ms after the chit appears, like a finger circling the button, then stays still.
- Respect the system "remove animations" setting: the loop appears already drawn and the dot does not breathe.

## Decisions Log
| Date | Decision | Rationale |
|------|----------|-----------|
| 2026-11-22 | Initial design system created ("Parchi") | Created by /design-consultation from PRD.md, research on senior launchers and Indian voice apps, and the memorable thing "a patient helper beside me". Parchi concept and pink loop proposed by an independent Claude subagent voice; Codex voice unavailable (model config). User asked for a fresh identity, not the v1 orange and royal blue. |
| 2026-11-22 | One family (Anek) for all scripts instead of Baloo 2 | Baloo-style rounded headings were in v1; Anek covers Latin, Devanagari, Bangla and Tamil as one design. |
| 2026-11-22 | No green, red or blue for Nirva states | Keeps Nirva distinct from WhatsApp, YouTube and Facebook while it sits on top of them. |
| 2026-11-23 | Voice first: caption strip and bubble replace the guide chit and listening sheet over other apps | User testing: "half of the display was occupied by the Nirva UI, I was not able to see anything; this product is voice first." Steps are spoken (Sarvam, voice "Simran"), so the screen only needs a short subtitle. |
| 2026-11-23 | The dot can be dragged and tucks away when idle | User asked for a movable dot and said an always-full dot looks odd. Drag is optional (tap does everything), snaps to an edge, and is remembered. |
| 2026-11-22 | Paper is warm white #FFFCF5, not #FFFFFF | Found by /design-html lint: pure white reads harsh next to parchi; contrast stays above 17:1. |
| 2026-11-22 | Compact layouts at bigger text sizes, never scrolling | Pretext fit check in design/index.html showed the language and permission screens overflowing at 1.15x and 1.3x. |
