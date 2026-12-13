# Namaz Lock v6 (2.1) - changes

## Theme (whole app)
- Light theme: soft grey page, white cards, deep green accent, dark navy text. Gold is gone.
- All colours are in the `C` object at the top of `Ui.kt` (`C.ACCENT`, `C.SOFT`, `C.TEXT`, ...). Change them there to retune the whole app.
- Bottom nav, popups, banners, inputs, switches, buttons, onboarding and login restyled. Lock screen keeps its dark night sky on purpose (white panel on top).
- `res/values/themes.xml`: light status bar.

## Home
- New top: place + Hijri date, Green Dome (sunrise to sunset) or Kaaba (night) on the left, "Time remaining for <prayer>" on the right with HOURS / MINUTES / SECONDS.
- Sky colour behind the picture changes with Fajr / Dhuhr / Asr / Maghrib / Isha and fades into the page.
- Prayer card like the reference: time with seconds, current prayer in green, Fajr end time in red, speaker = azaan on/off (same logic as before).
- Tap a prayer row: details + switch that prayer's phone lock on/off (same as Prayers tab).
- Fard Times / Other Times pill.
- My Shortcuts: Quran, Qibla, Hijri Calendar. "Edit Shortcut" lets you also add Durood and Tasbeeh.

## Hijri calendar (new)
- Home -> My Shortcuts -> Hijri Calendar (or tap the Hijri date on Home).
- Month grid with English date under each day, today highlighted, Ayyam-e-Beez shaded, event dots, next big day, month events, tap a day for details.
- Settings -> Prayer times -> "Hijri date adjust" (-2 to +2 days) for local moon sighting.

## Pictures
- `res/drawable-nodpi/hero_gumbad.webp` = Green Dome photo (low resolution, replace with a bigger one of the same name any time).
- To use a Kaaba photo: add `hero_kaaba.webp` (or .png/.jpg) in the same folder. Until then a drawn Kaaba is used.
