# Motion and haptics

How the app's interface moves, and how touch feedback will pair with it. The painted wallpapers follow their own
rules (battery saver and "Remove animations" can hold them still; see `Motion.kt`).

## The rules

- **Motion only shows what changed or answers a tap.** The wallpapers already move, so the interface stays still
  otherwise. Nothing loops unless it paces something real (the breathing circle).
- **One curve:** ease out (`Moves.ease`), so a change answers at once and lands softly. No bounces or springs in the UI.
- **Two durations:** `Moves.QUICK` (150 ms) for feedback, `Moves.ENTER` (300 ms) for something arriving or leaving.
- **Animations off:** when the phone's "Remove animations" setting is on, `Moves.quick()` and `Moves.enter()` snap.
- Animate opacity, position and scale; never sizes of text or layout jumps.

Use `Moves.quick()` / `Moves.enter()` for every new interface animation (in `UiMotion.kt`).

## What moves

| Where | What happens | Timing |
| --- | --- | --- |
| Today's quote | A new quote (Next, the morning's quote, Show on Today) fades in and rises 8 dp. A swipe keeps its own slide. | enter |
| Save | The heart button dips to 90% and comes back; its colour fades to the saved red. | quick |
| Card under the quote | Update, What's new, One new thing or the day line fades out when dismissed; what's below slides up. | quick out, enter in |
| Screens | Opening a tool, a book or a page under Settings fades in and rises 12 dp; going back settles down from above. Tabs don't move the page. | enter / quick |
| Tab bar | One highlight slides to the tab you tap. | enter |
| Downloads | The update bars fill smoothly between progress reports. | enter |
| Breathing | The circle grows and shrinks with the breath (Breathe, Rituals). | the breath's own pace |
| Next / Previous | The quote card turns like a book page, peeling from the corner (`PageCurl.kt`); the fade-and-rise steps aside for it. A swipe keeps its slide. | 2 × enter |
| New theme | The new picture washes out over the old one in a soft-edged circle from the lower middle (`ThemeWash`). | 3 × enter |
| End of setup | A gold glow opens behind the card and "This is yours now." arrives word by word. | glow 5 × enter, words 3 × enter |

The longer moves above use the same curve; they are slower only because a page, a whole picture or a welcome is bigger
than a tap.

## Sounds

Soft sounds (Settings, on by default) pair with the motion they belong to, through `UiSounds` (`UiSounds.kt`):

| Where | Sound |
| --- | --- |
| Save / unsave | Two soft felt-piano notes / one low note |
| Next, Previous, swipe | A recorded book page turn, one of two takes at random |
| Tab bar | A tiny wooden tick |
| Haven sound cards | A glass tink on, a lower one off |
| New theme | "Magic appear" |
| Copy | A soft pop |
| End of setup | A warm rolled chord |

They stay silent when the switch is off, the phone is on silent or vibrate, or Do Not Disturb is on; on the sleep
screen and while breathing (`HushUiSounds()`); and after 10 pm except the Save chime. They play softer while a
soundscape is playing, on the touch-sounds channel.

## Haptics (to do)

Touch feedback should arrive with the motion it belongs to, never on its own, and stay light. Today the app uses:

- Tab change: `CLOCK_TICK` (`FloatingTabBar`).
- Swipe to the next quote: `CLOCK_TICK`.
- Save: `CONFIRM` on Android 11 and later, `KEYBOARD_TAP` before.
- Breathing: soft vibrator pulses (`Haptics.breath`), strong for in, light for out and hold.

Planned, to add with care and test on a real phone:

- A light tick when a card is dismissed (with the fade), and on Show on Today (with the quote's arrival).
- `REJECT` when an action can't happen (nothing to go back to on a swipe).
- One `Haptics` entry point for interface ticks too, so a single setting can turn all touch feedback off, and the
  phone's own "Touch feedback" switch is respected (view haptics already are; the vibrator pulses are not).
- No feedback for scrolling, loading or anything that happens without a touch, except the breathing pulses.
