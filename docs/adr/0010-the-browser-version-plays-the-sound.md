# The browser version plays the sound

ADR 0002 accepted that on an iPhone the browser version gives no signal, "and no sound replaces it". The maintainer chose on 2026-12-04 to add an optional sound that the fencers can hear (#51), off until the referee switches it on, for the last exchange and the end of the bout only. Every feature a referee can see lands in both versions (ADR 0002), and an iPhone, which has no vibration, gains the most from it. So the browser version plays the sound as the Android app does, through the browser's own audio and with no library. This replaces ADR 0002's consequence "no sound replaces it".

## Considered Options

- **The Android app only**: ADR 0002 stays as written, but the browser version falls behind the Android app in a feature a referee can see, and an iPhone with the flash off keeps giving no signal at all.

## Consequences

- With the sound on, an iPhone with the flash off gives the last exchange and the end of the bout as a sound, and still gives no other signal.
- A browser plays a page's audio only after a tap on the page, so a signal given before the first tap with the sound on plays no sound. The bout timer starts with a tap, so the last exchange is not affected in practice.
- On an iPhone the ring/silent switch may mute the sound where Safari does not let a page choose otherwise.
