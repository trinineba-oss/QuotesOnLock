# The reshape: one quote at a time, as many as you like

The plan for rebuilding the app's shape on the `reshape` branch. The app as it was before is kept unchanged on the
`classic-1.0` branch (build 431), and the default branch keeps serving testers until we decide.

Mockups: the five screens (Today, the opened quote, Library, Haven, setup) and the endless reader on Today.

## The idea

The surface shows one thing, a quote on your picture; depth comes from going further in. Nothing is deleted: every
text, tool and theme stays, reorganised behind the quote.

- **Today is an endless reader.** One quote per screen. Swipe up for another, as long as you like; swipe down to go back.
- **The quote is the doorway.** Tap it for the whole passage, the source, the author, more like it, a question to sit with.
- **Three tabs:** Today, Library, Haven. Settings is a small gear.
- **One app, no modes.** Simple mode retires, because the app itself is simple.
- **Gifts, not features.** New things turn up quietly where they fit, never as a stack of cards.

## How each stage works

- Each stage is built on `reshape`, ends with the tests passing, CI green and a test APK, and waits for your check
  before the next one starts.
- A screen that hasn't been mocked up yet gets a mockup first.
- `classic-1.0` is never touched. The default branch only changes if we merge.
- CI builds a test APK and a Play bundle for every branch, but only the default branch publishes updates, so nothing
  from `reshape` reaches testers by accident.

## Stage 1: Today, the endless reader

The biggest change, and the one that sets the feel.

- **Vertical reader.** One quote per page over the theme, swipe up for the next, swipe down for the last (the
  repository's history already supports going back). Replaces the sideways swipe and the card under the quote.
- **Side actions.** Save, Listen and Share sit at the right edge; tapping the quote opens it (stage 2).
- **What to read.** A pill at the top opens a sheet: all quotes, saved (and each collection), an author, a subject or
  a feeling. A new `ReadingThread` feeds the reader from what already exists: `QuoteRepository.pool()` and
  `playlist()`, the author and subject lists behind the browser, and `Comfort.quotes()` for feelings. The thread is
  remembered until changed.
- **The picture.** Your one theme stays, and each new quote wakes it (`QuoteWake`, as now). New option in Appearance:
  **"Change the picture with each quote"**, off by default, choosing from the themes you've liked or all of them.
- **Kept as they are:** the word-by-word reveal (both modes), the daily reveal, the motion and battery-saver rules.
- **The card stack leaves Today.** Where each goes:

| Now on Today | Goes to |
|---|---|
| Update ready (Play) | A slim line under the pill while it lasts |
| What's new | Once after an update as the same slim line; the full list in Settings › About |
| One new thing | Retired from Today; its hints become gifts on the quote page and in Library |
| Tips, swipe hint | A first-run hint only ("Swipe up for another · tap a quote to go deeper") |
| Rituals, Tonight | The one quiet line, by time of day (morning ritual, evening wind-down) |
| On this day | Library |
| Affirmation of the day | Haven |
| Lock-screen line, paused line | Settings; a quiet line only while quotes are paused |

- **Tests:** the reader's thread sources, going back through history, the picture option, and that Today shows at
  most one line under the quote.

**Decision needed before building:** does reading in the app change the lock screen?

- **A (recommended):** the lock screen shows the quote you stopped on, as Next does today, and your schedule carries on
  from there.
- **B:** reading in the app leaves the lock screen alone, with "Put on my lock screen" as a side action.

## Stage 2: the quote that opens up

`QuotePageSheet` already has About, Source, Context, More like this, Words and My note, as tabs. They become one
scroll, in this order:

1. The quote, author, and Save · Listen · Share.
2. The whole passage with the line in gold (Context), and its source.
3. The author: a row with their count of lines, opening their page.
4. More like this.
5. Words.
6. A question to sit with (`Journal.promptFor`), writing to the Journal.
7. My note.

Each section shows only when it has something, as the tabs do now.

## Stage 3: three tabs and Library

- **The tab bar** becomes Today, Library and Haven, with the sliding highlight. Settings is a gear at the top right of
  each tab.
- **Library** merges Discover and Yours:
  - search at the top;
  - Yours: Saved, Collections, Notes and journal, My lines;
  - Keep reading: what you're part-way through (reading paths, courses, essays), from the progress the app already
    keeps;
  - Explore, four rows: Authors, Great ideas, Myths and folktales, Essays and courses. Each opens the screens that
    exist now; Learn, trails, dialogues, letters and On this day sit inside them.
- The old Discover and Yours pages, and their Simple versions, retire. Every screen they led to stays reachable.

## Stage 4: Haven

- The check-in leads (with its feeling's words, as built).
- Below it: Breathe, Sounds and Tonight, and "Need help now? Talk to someone" always in sight.
- **Decision needed:** the other tools (rituals, worry time, the lifeline, slow looking, practices from the wise,
  affirmations) go under one "More in Haven" row (recommended), or appear only when the check-in suggests them.
- SOS keeps a clear way in: the "Need help now?" line opens it first.

## Stage 5: setup and Settings

- **Setup is two choices and Begin:**
  - a picture by mood, from `ThemeGroups` (Night skies, Water, Nature, Art & quiet, …), a few in each, all 76 in
    Settings;
  - when a new quote arrives on the lock screen: every morning, a few times a day, or every hour.
- **Simple mode retires.** People who used it land in the new app with nothing lost; the mode switch and its pages go.
- **Settings is regrouped** into Picture, Lock screen, Reading, Sounds and voice, Your data, and About. Most of the 21
  switches move under "More settings" with sensible defaults.

## Stage 6: polish and checks

- Fold in the approved-in-principle polish while the screens are being rebuilt anyway:
  - sentence-case labels;
  - one set of line icons instead of emoji and typed symbols;
  - no colour gradients.
- Motion per `docs/motion.md`.
- **Crash check:** a test that opens every screen, tool and theme.
- **Accessibility:**
  - large text and small screens rendered and checked;
  - TalkBack labels on everything that can be tapped.
- **Real phones:** an older budget phone for the reader's swipe, the theme wakes and the shader skies.
- **Words:**
  - update the help (`help.txt` mentions tabs, Simple, Discover and Yours 37 times);
  - update the Play listing screenshots and description;
  - write the What's new notes.
- **Cleanup:** the pages the reshape replaced (the old Today stack, Discover, Yours, the Simple pages and the mode
  switch) leave the code.

**Where stage 6 stands:**

- Done:
  - cleanup;
  - the crash check (runs with every build);
  - help rewritten for Today, Library and Haven;
  - sentence-case labels everywhere, emoji removed, a line close icon with a spoken name;
  - large text: rendered at 2× and fixed where words broke (Haven tiles, quote page actions, Breathe);
  - older and low-memory phones start with a still picture;
  - What's new notes and the Play description;
  - colour gradients on cards replaced with flat colours (dark scrims under text and the breathing glows stay).
- Still to do:
  - new Play screenshots (the current ones show the old screens);
  - a real older phone.

## Paused here (17 December 2026)

The polish batch is in: widgets in the quiet-room look, a first-time swipe hint, a gentle stopping card after 30
quotes, long-press to save into a collection, a tick on Haven's mood chips, and the old screens' leftover code
removed (about 800 lines). The lock screen line is a system notification, so its colours stay with the phone.

When work resumes, in order:

1. Smaller download: compress the sounds (57 of 64 MB) or deliver them separately.
2. A curated theme shelf of 20–25, with the rest behind "All themes".
3. New Play screenshots, rendered from the app.
4. A real older phone; the owner decisions (crisis numbers first); the closed test.
5. Stage 7: decide whether to merge.

## Added after stage 5

In order of importance; the first three come before Play.

1. **A smaller download.** The app is about 64 MB, 57 MB of it sounds. Re-encode them (Opus), or deliver them with Play
   Asset Delivery when Sounds is first opened.
2. **The lock-screen card and widgets in the quiet room look:** light ink, a gold byline, no boxes, so what people see
   most matches the app.
3. **Owner decisions before Play,** above all the crisis numbers (see "Still open" below).
4. **The closed test** (12 testers, 14 days) starts as soon as `reshape` is adopted, so it runs alongside the last checks.
5. **A curated theme shelf:** 20 to 25 shown first; the busiest and the near-duplicates hidden rather than deleted.
6. **Older phones:** below Android 12 (no blur) or on low-memory phones, the still picture by default.
7. **A first-run hint on Today,** once: "Swipe up for another · tap to go deeper".
8. **Long-press a quote** to save it straight to a collection.
9. **Haptics** per `docs/motion.md`: a light tick per quote (in), a firmer one on Save, none in Haven.
10. **A gentle stopping point:** after about 30 quotes in a row, one quiet line offering to save one to take with you.
    No streaks or scores.
11. **Accessibility as a release blocker:** 49 unlabelled images and buttons, 63 fixed heights that can clip large text.
12. **Play's pre-launch report** and a reader speed check on a low-end phone.

## Stage 7: decide

Install the `reshape` test build beside the classic one and use both for a few days. Then:

- **Adopt it:** merge `reshape` into the default branch, and the next closed-test build carries it. Public release in
  January.
- **Or stay:** leave `reshape` unmerged and carry on from `classic-1.0`.

## Still open from before (either shape)

- Modern authors on Play.
- The app's spelling ("Quotes on Lock" or "Quotes On Lock").
- Written permission for the bar theme's music.
- Rechecking the crisis numbers.
- When the 12-tester, 14-day closed test started.
