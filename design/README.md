# Nirva design files

Open `index.html` in a browser to see every app screen in the Parchi design system. The rules behind it are in `../DESIGN.md`; the product is described in `../PRD.md`.

## Screens (`index.html`)

| # | Screen | Group |
| --- | --- | --- |
| 01 | Welcome | Setup |
| 02 | Language (with audio sample per language) | Setup |
| 03 | Permissions, one at a time | Setup |
| 04 | Nirva guiding inside Android's Accessibility settings | Setup |
| 05 | Keep Nirva on (battery saver / autostart, per phone maker) | Setup |
| 06 | Ready + practice | Setup |
| 07 | Floating dot over a chat app, first-use hint | Help over any app |
| 08 | Listening, live transcript | Help over any app |
| 09 | Not understood, three best guesses | Help over any app |
| 10 | Guide step, pink loop on the real button | Help over any app |
| 11 | Do-it-for-me consent | Help over any app |
| 12 | Doing it, with "Ruko" | Help over any app |
| 13 | Done | Help over any app |
| 14 | Stop sign on OTP / payment screens | Help over any app |
| 15 | Settings | Settings |
| 16 | Turn the dot off (confirm) | Settings |
| 17 | No internet | States |

Tools on the page:
- **Text size** (Normal / Bade / Sabse bade) applies the in-app text-size setting to every screen. Each instruction has a line budget; [Pretext](https://github.com/chenglou/pretext) measures it and flags any instruction that grows past it in pink.
- **Click any instruction to edit the words.** The fit check reruns as you type, so copywriters can test Hindi and Hinglish lines.
- **Theme** switches light and dark for setup and settings; Nirva's yellow notes stay yellow in both.

Host apps in the mockups (the chat app, Android settings, the OTP page) are grey stand-ins for context, not Nirva designs.

## Assets (`assets/`)

| File | Use |
| --- | --- |
| `logo/nirva-mark.svg` | The mark: pink loop around an ink dot |
| `logo/nirva-mark-mono-ink.svg`, `logo/nirva-mark-mono-white.svg` | One-colour marks |
| `logo/nirva-lockup-ink.svg`, `logo/nirva-lockup-paper.svg` | Wordmark "nirva निर्वा" on light / dark |
| `logo/png/*.png` | PNG renders of the mark (512px) and both lockups |
| `app-icon/ic_launcher_foreground.svg`, `ic_launcher_background.svg`, `ic_launcher_monochrome.svg` | Android adaptive icon layers (108dp canvas). Import with Android Studio > New > Image Asset. |
| `app-icon/png/ic_launcher_192.png` | 192px square preview of the icon |
| `notification/ic_stat_nirva.svg` | Status-bar icon, white on transparent. Import as a Vector Asset. |
| `floating-dot/floating-dot-64.svg`, `floating-dot-52.svg` | The floating dot, large and small |
| `play-store/icon-512.png` | Play Store icon, 512x512 |
| `play-store/feature-graphic-1024x500.png` | Play Store feature graphic |
| `_render.html` | Source for the PNG renders; re-screenshot its elements to regenerate them |

## Before this ships

- **Wordmark outlines:** the lockup SVGs set "nirva" and "निर्वा" as live text in Anek 800, loaded from Google Fonts. Convert the text to outlines in a design tool before using the SVGs in the app or print, so they don't depend on the font.
- **Fonts in the app:** bundle Anek Latin, Anek Devanagari and the chosen regional Anek faces as variable TTFs under `res/font/`.
- **Regional copy:** the Marathi and Bangla labels are placeholders until the 2-3 regional languages are chosen; have a native speaker check every non-Hindi line.
- **Permissions:** screens follow the PRD's 3 permissions. If the team adopts the PRD's feasibility recommendation (draw the dot as an accessibility overlay), screen 03 drops to 2 rows.
- **Play Store screenshots** are not generated yet; capture them from the built app.
