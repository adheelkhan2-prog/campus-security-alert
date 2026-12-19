# SafeCampus DUT: Campus Security Alert App

A native Android app (Kotlin, Jetpack Compose) that gives DUT students and staff real-time security alerts,
a panic button, incident reporting and a direct line to Campus Protection Services. Security officers get
their own console to manage reports, answer SOS calls and broadcast alerts.

**▶ [Use the app live](https://adheelkhan2-prog.github.io/campus-security-alert/app/)** (the full app in your browser: sign in with a demo account)
· **[Project page](https://adheelkhan2-prog.github.io/campus-security-alert/)**
· **[Download the Android APK](https://github.com/adheelkhan2-prog/campus-security-alert/releases/latest)**
(Android 8.0 or newer). Open the file on your phone and allow installing from your browser if it asks.

| Home | Report (smart suggestion) | Officer console |
| --- | --- | --- |
| ![Home](docs/screenshots/03-home.png) | ![Report](docs/screenshots/05-report.png) | ![Console](docs/screenshots/20-officer-console.png) |

More screens are in [`docs/screenshots`](docs/screenshots).

## Demo accounts

| Role | Email | Password |
| --- | --- | --- |
| Student | `student@safecampus.demo` | `Student@123` |
| Security officer | `officer@safecampus.demo` | `Officer@123` |

They work in the Android app and in the [live browser version](https://adheelkhan2-prog.github.io/campus-security-alert/app/). The login screen has one-tap buttons for both. To register a new **officer** account, choose "Security
officer" on the register screen and enter the access code `DUT-SECURE-2025`.

## Features

**For students and staff**
- **Live alerts**: lockdowns, fires, crime and protest alerts with severity colours, filtered to your campus
  and your distance (geolocation). Critical alerts sound an alarm-style notification even on silent channels.
- **Panic button (SOS)**: hold for 3 seconds, or shake the phone, use the Quick Settings tile or the
  long-press app shortcut. It sends your GPS position to Security, texts your emergency contacts a map link,
  and can sound a siren and flash the torch. Cancel within the countdown if it was a mistake.
- **Report an incident**: title, description, photo (camera or gallery), GPS location and an anonymous
  option. As you type, the app suggests the category and severity. Follow your report's status and timeline.
- **Chat with Security** and one-tap calls to the Security control room, SAPS, ambulance and helplines.
- **Safe Walk**: tell the app how long your walk should take. If you don't check in, your contacts and
  Security are alerted automatically (works with the app closed and after a reboot).
- **Safety guides and assistant**: ten emergency procedures (lockdown, fire, medical, GBV, protest, load
  shedding and more) and a safety assistant that answers questions from those guides, and points you to the
  panic button or a call when a message sounds like an emergency.
- **Campus map** (OpenStreetMap) with your position, the campuses and active alerts.
- Light and dark themes, alert radius, shake-to-SOS, siren and SMS settings.
- Made for South Africa: SA emergency and helpline numbers (SAPS 10111, 10177, 112, GBV Command Centre,
  Higher Health, SADAG), load-shedding, taxi-rank and protest guidance, SA English spelling, dates as
  18 Dec 2026 with a 24-hour clock, distances in km, and the SA flag colours along the top of the main screens.

**For security officers**
- **Console** with open, critical and SOS counts, live SOS cards (acknowledge, call, open the map, resolve).
- **Incident management**: change status (Reported → Acknowledged → Responding → Resolved / Closed),
  add notes, see the reporter and the photo.
- **Broadcast** alerts with templates; the app suggests the category from the text.
- **Insights**: incidents by category, campus, hour of day and the last 7 days, response times, the peak
  hour, the hotspot campus and the weekly trend.

## Emerging technology

- **Machine learning / NLP** (`app/src/main/java/com/safecampus/dut/ml`): a multinomial naive Bayes text
  classifier, trained on device from labelled incident examples plus a keyword lexicon, predicts the
  incident category; a rule-based scorer suggests severity; a TF-IDF / cosine-similarity search powers the
  safety assistant. Everything runs on the phone, with no data sent anywhere. Leave-one-out accuracy on the
  training set is checked in the unit tests (at least 70%).
- **Data analytics** (`analytics/IncidentAnalytics.kt`): the officer insights dashboard.
- **Cloud alert feed**: phones poll [`feed/alerts.json`](feed/alerts.json) in this repository every 15
  minutes (WorkManager) and show new alerts as notifications. See below for how to publish one.

## Publishing a campus-wide alert

On GitHub, open **Actions → Publish campus alert → Run workflow**, fill in the headline, message, severity,
category, campus and how many hours it should stay active. The workflow adds it to `feed/alerts.json`, and
every installed app picks it up on its next check (or straight away when someone pulls down to refresh the
Alerts screen). Locally: `TITLE="..." MESSAGE="..." SEVERITY=WARNING HOURS=6 python3 scripts/publish_alert.py`, then commit and push the feed.

## Data management

The app uses a **Room (SQLite) relational database** with seven tables:

| Table | Holds | Relations |
| --- | --- | --- |
| `users` | students, staff and officers (salted PBKDF2 password hashes) | unique email |
| `alerts` | broadcast and feed alerts | `issuedBy` → users |
| `incidents` | reports, including SOS-created ones | `reporterId` → users (cascade), `assignedOfficerId` → users |
| `incident_updates` | status changes and notes (the timeline) | `incidentId` → incidents (cascade), `authorId` → users |
| `messages` | chat between a user and Security | `threadUserId`, `senderId` → users |
| `panic_events` | SOS events with location and status | `userId` → users, `incidentId` → incidents |
| `emergency_contacts` | each user's SOS contacts | `userId` → users (cascade) |

The schema is exported to [`app/schemas`](app/schemas). Settings and the signed-in session are kept in
DataStore. The database is excluded from cloud backup.

## Architecture

```
ui/          Compose screens, navigation (student and officer menus), theme, shared components
data/db      Room entities, DAOs and the database
data/repo    repositories: auth, alerts (+ feed sync), incidents, chat, contacts, panic, settings, seed data
ml/          incident classifier, severity scorer, safety assistant, alert categorizer
analytics/   incident analytics for the officer dashboard
work/        WorkManager jobs: alert feed sync, Safe Walk timers, boot receiver
panic/       session, SMS sender, siren / strobe, shake detector, Quick Settings tile
notify/      notification channels and notifications
location/    GPS / network location
```

Dependencies are wired by hand in `AppContainer`. Built with Kotlin 2.4, AGP 9.5, Compose Material 3,
Room, WorkManager, DataStore, Navigation Compose, kotlinx.serialization and osmdroid.

## Develop

Open the folder in Android Studio, or use the command line (needs JDK 21 and the Android SDK):

```bash
./gradlew assembleDebug            # debug APK
./gradlew testDebugUnitTest        # unit, database and UI-flow tests (Robolectric)
./gradlew lintDebug                # Android lint
./gradlew assembleRelease          # minified release APK
./gradlew recordRoborazziDebug     # re-render the screenshots in docs/screenshots
```

On GitHub, **Build Android APK** runs the tests and lint on every push to `main`, builds the release APK
and publishes it as a release. **Deploy showcase site** publishes `site/` (with the screenshots) to GitHub
Pages, including the browser version of the app in `site/app/`. **Checks** runs the tests on pull requests.

## Browser version

Live at **https://adheelkhan2-prog.github.io/campus-security-alert/app/**

`site/app/` is the same app rebuilt for the web so it can be used from a link, on any phone or computer.
It has the same screens, demo accounts and rules, and the smart features are ported line for line from the
Kotlin code (`ml.js`). `scripts/export_web_data.py` reads the training data, safety guides, emergency numbers
and campuses straight from the Kotlin sources into `site/app/data.js`, so both versions always match. Data
is kept in the browser's local storage and shared between tabs: sign in as the student in one tab and the
officer in another, and an SOS, report or message shows up on the other side straight away. It also checks the
same public alert feed as the phones (`feed/alerts.json`), so alerts sent with **Publish campus alert** show up there too. Sending SMS to
contacts, background Safe Walk checks and push notifications need the Android app. Maps use
[Leaflet](https://leafletjs.com/) (BSD-2) with OpenStreetMap tiles.

## Project management

The project was run with Scrum. The product backlog, sprint plan and definition of done are in
[`docs/scrum.md`](docs/scrum.md).

## Credits and notes

- Maps: © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors (ODbL), shown with
  [osmdroid](https://github.com/osmdroid/osmdroid) (Apache 2.0).
- Phone numbers: DUT Protection Services Unit contact details on
  [dut.ac.za](https://www.dut.ac.za/support_services/protection-services/) (Security Control Room
  031 373 2181/2182, CCTV 031 373 5555, Operations 031 373 5177/5178, Investigations 031 373 2582, Health &
  Safety 031 373 2488), checked December 2026. Pietermaritzburg Security (033 845 8979 / 8803) is from DUT's
  [May 2017 notice](https://www.dut.ac.za/urgent-notice-to-all-staff-and-students/). National lines: SAPS
  10111, ambulance and fire 10177, 112, GBV Command Centre, Higher Health and SADAG. All numbers are in
  `data/model/EmergencyNumbers.kt`.
- Font: [Plus Jakarta Sans](https://github.com/tokotype/PlusJakartaSans) (SIL Open Font License 1.1).
- Campus locations are approximate.
- This is a student project, not an official DUT app.

Code: MIT (see `LICENSE`).
