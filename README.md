[Türkçe README](README.tr.md) · English

# ParasiteOS

**Your phone is not a tool. It is a roommate with opinions.**

ParasiteOS installs like an ordinary APK and then quietly moves into the
spaces Android usually keeps silent: the mood of your notifications, the
last minutes of your battery, the line on your lock screen, the moment you
reach for the volume keys. It watches only numbers it measures on the
device and answers with a personality.

No root. No account. No server. No network permission in the APK at all.

> ParasiteOS is an independent, open-source, on-device persona layer made
> as a creative experiment. It is not affiliated with an earlier 2017
> security-research concept that used a similar name. This app cannot send
> your data anywhere: there is no INTERNET permission, no analytics, and
> no crash-reporting SDK.

## What it does

### Personality Engine

One fixed priority decides the phone's mood:

Silent (paused or Do Not Disturb) → Low battery → Night → Charging →
Morning → Neutral

- Gentle in the morning, shameless at night, bitter below your battery
  thresholds, calm while charging.
- Two intensities: **Gentle** and **Shameless**. Even shameless mode aims
  at the phone and at exaggerated habits. It never threatens you.
- Numbers only ever come from measurements: unlock counts, screen-on
  time, night minutes, last activity time. If a number was not measured,
  the line that needs it is not spoken. The parasite does not invent
  "47 scrolls at 3 AM".

### Notification tone

- **Companion mode (default):** original notifications stay untouched. A
  short persona-toned companion notification is posted beside them, for
  example "Not Instagram again?"
- **Rewrite mode (opt-in):** only for categories you mark, and only for
  notifications without action buttons, the original notification is
  replaced with the persona line (where Android permits cancelling it).
- **Sensitive notifications are never touched in any mode:** banking,
  one-time codes, health, system, security, alarm, call, error,
  navigation and location-sharing notifications pass through exactly as
  they arrived. Notifications with reply/archive-style actions are never
  rewritten either.
- You can give apps short nicknames used in persona lines.

### Battery Drama

Escalating persona warnings as the battery falls: warn, complain,
farewell. Defaults are warn below 20%, complain below 15%, farewell
below 10% — every threshold is editable in settings. Plugging in a
charger ends the complaint immediately. The same stage does not repeat
within 30 minutes; a worse stage speaks right away.

### Lock screen line

One short line built from measured numbers — today's unlocks, night
minutes, last activity, battery — appears as a lock-screen notification
and, when Android allows it, as a minimal row shown over the lock screen
on wake. The secure system lock screen (PIN, pattern, password,
biometrics) stays exactly as Android built it. ParasiteOS never imitates
a credential screen.

### Volume reactions and overlay bubbles

When the music volume changes, the watcher notices and answers with a
short persona bubble ("Scared?" when you turn it down, shameless mode).
If overlay permission is missing, the reaction falls back to a quiet
notification. The system volume panel itself cannot be replaced by a
normal app, and ParasiteOS does not pretend otherwise.

Bubbles dismiss on tap or after a few seconds. The in-app kill switch —
"Put the parasite to sleep" — stops measurements, hides any bubble and
cancels persona notifications instantly. Settings are kept.

### Usage Shadow

A weekly "report about you" built only from local aggregates:

- Screen-on time, night screen time (23:00–04:00), wakes and unlocks
- Per-app foreground time and launch counts, top 3 of the week
- A Sunday 20:00 weekly notification, plus the full report in the app

The accessibility service only counts package switches and foreground
durations. It is configured with `canRetrieveWindowContent=false`: no
screen content, no keystroke logging, no message harvesting. Notification
text is read transiently to classify sensitivity and is never stored.

Records older than your retention window (7, 35 or 90 days; 35 by
default) are purged automatically by a daily worker. "Delete all my
data" wipes settings and summaries permanently.

Optionally, with Usage Access granted, the report also shows Android's
own last-7-days usage statistics as a system summary. Without it, only
the on-device measurement is used — and the UI says so honestly.

## Honest limits

These are platform facts, not bugs to be fixed with more enthusiasm:

- A normal app **cannot replace or bypass the secure lock screen**.
  ParasiteOS adds a line next to it, never a fake credential screen.
- A normal app **cannot take over the system volume panel**. Volume
  reactions observe changes and answer with a bubble or notification.
- Notification rewriting is opt-in, per-category, and never applies to
  sensitive or action-bearing notifications. Android also decides
  whether an original notification can be cancelled after the rewrite is
  posted.
- Every sensitive permission is a manual Settings grant: Accessibility,
  Notification Listener, Display over other apps, Usage Access,
  battery-optimization exemption, Do Not Disturb policy access. The
  Permission Center shows live status and links to each one.
- Samsung's battery manager may still kill background services despite
  the exemption. The Battery tab walks through the steps that reduce
  this; it promises nothing it cannot deliver.
- **No Device Admin.** The API is deprecated, narrows sharply on modern
  Android, and blocks uninstall. ParasiteOS uninstalls like any app and
  keeps a visible launcher icon.

## Privacy model

- Local Room database for daily aggregates; DataStore preferences on the
  device. `allowBackup=false`.
- No INTERNET permission, no analytics, no ads, no crash reporting.
- Notification bodies and screen content are never stored or logged.
- Every permission is separate, individually revocable, with a clear
  off path inside the app.

## Install

1. Download the APK from the [v1.0.0 release](https://github.com/mucotr1923/parasite-os/releases/tag/v1.0.0).
2. Allow installation from your browser/files app if Android asks.
3. Open ParasiteOS and use the **Permission Center** tab. Grant only
   what you want, one card at a time.
4. On Samsung phones, also follow the **Battery** tab steps so the
   watcher survives.

The release APK is signed with the Android debug key so anyone can build
and install exactly what is published. No signing keystore is committed
to this repository. For your own store release, generate your own
keystore and configure signing locally.

## Build from source

Requirements: JDK 17 and an Android SDK with platform 35 installed
(`compileSdk 35`). The app contract is `minSdk 26`, `targetSdk 30`.

```bash
./gradlew testDebugUnitTest assembleDebug
```

`targetSdk 30` is kept deliberately for this first release's behaviour
baseline. Any store publication would require raising the target SDK and
re-testing the permission flows; that is recorded here rather than
hidden.

## Architecture

Single app module, layered packages:

- `domain` — pure Kotlin, no Android: PersonalityEngine, BatteryDrama,
  ToneRewriter safety rules, UsageAggregator, MessageCatalog
- `data` — Room aggregates, DataStore preferences, UsageShadowRepository
- `system` — AccessibilityService observer, NotificationListenerService,
  foreground WatcherService (battery/screen/volume), overlay bubbles,
  lock-line activity, notification channels
- `work` — daily retention purge and weekly report workers (WorkManager)
- `ui` — Jetpack Compose + Material 3, dark editorial theme
  (near-black `#0a0a0b`, bone `#f3efe8`, gold `#dfc18b`), Turkish and
  English string resources
- `di` — Hilt application and providers

Data flows one way: services measure aggregates into Room, the
Personality Engine turns device state into a mood, and the catalog
renders mood lines in the chosen language. Services never decide moods
themselves.

## Tests

43 JVM unit tests cover Personality Engine priority and battery stage
boundaries, notification filtering (sensitive packages, OTP-like items,
excluded categories, action-bearing notifications), Usage Shadow
aggregation and 35-day retention, and the "no invented numbers" rule
for lock and weekly lines in both languages.

GitHub Actions builds the debug APK and runs the same tests on every
push.

## License

Apache License 2.0. See [LICENSE](LICENSE).
