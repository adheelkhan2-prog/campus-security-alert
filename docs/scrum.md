# Scrum plan: SafeCampus DUT

## Roles

| Role | Responsibility |
| --- | --- |
| Product Owner | Owns the backlog and priorities, speaks for students, staff and Protection Services |
| Scrum Master | Runs the events, removes blockers, guards the definition of done |
| Development Team | Designs, builds, tests and documents each increment |

On a one-person project the same person holds all three roles; the events still run on the same cadence.

## Product goal

Any DUT student or staff member can get help, or be warned of danger, within seconds, and Protection
Services can see and act on what is happening across all campuses.

## Product backlog

Priority: **M** must, **S** should, **C** could (MoSCoW). Points are relative effort (Fibonacci).

| ID | User story | Priority | Points | Sprint |
| --- | --- | --- | --- | --- |
| PB-01 | As a student I want to register and sign in so that my reports and SOS calls are linked to me. | M | 5 | 1 |
| PB-02 | As a user I want my password stored safely and repeated wrong guesses blocked. | M | 3 | 1 |
| PB-03 | As a user I want a clear menu (Home, Alerts, Report, Security, More) so I can reach everything in one tap. | M | 3 | 1 |
| PB-04 | As a developer I want a relational database (users, alerts, incidents, updates, messages, SOS, contacts). | M | 5 | 1 |
| PB-05 | As a student I want to see active security alerts for my campus, newest and most severe first. | M | 5 | 2 |
| PB-06 | As a student I want a push notification when a lockdown or emergency is announced. | M | 5 | 2 |
| PB-07 | As a student I want alerts filtered by my location so I only get those that affect me. | M | 3 | 2 |
| PB-08 | As Protection Services I want to broadcast an alert to every phone, even ones not signed in to my console. | M | 5 | 2 |
| PB-09 | As a student in danger I want a panic button that sends my location to Security and my contacts. | M | 8 | 3 |
| PB-10 | As a student I want to trigger SOS without unlocking the app (shake, tile, shortcut). | S | 5 | 3 |
| PB-11 | As a student I want to save emergency contacts who get an SMS when I press SOS. | M | 3 | 3 |
| PB-12 | As a student I want to call Security, SAPS or an ambulance in one tap. | M | 2 | 3 |
| PB-13 | As a student I want to report an incident with a photo and location, anonymously if I choose. | M | 8 | 4 |
| PB-14 | As a student I want the app to suggest the category and severity of my report from what I type. | S | 8 | 4 |
| PB-15 | As a student I want to follow the status of my report and chat with Security about it. | M | 5 | 4 |
| PB-16 | As an officer I want to acknowledge, respond to and resolve reports and SOS calls, with notes. | M | 5 | 4 |
| PB-17 | As a student I want safety tips and step-by-step emergency procedures. | M | 3 | 5 |
| PB-18 | As a student I want to ask safety questions in plain language and get the right guide. | S | 5 | 5 |
| PB-19 | As an officer I want analytics on incidents by category, campus, time and response time. | S | 5 | 5 |
| PB-20 | As a student walking at night I want a Safe Walk timer that raises the alarm if I don't check in. | C | 5 | 5 |
| PB-21 | As a user I want a campus map with my position and active alerts. | C | 3 | 5 |
| PB-22 | As a user I want a dark theme and control over sounds, shake and SMS. | C | 2 | 5 |
| PB-23 | As the team we want automated tests, lint and an APK built on every push. | M | 3 | 1–5 |

## Sprint plan

Sprints are one week. Each starts with planning (pick stories, split into tasks), has a short daily
stand-up (done yesterday, doing today, blockers), and ends with a review of the working app and a
retrospective.

| Sprint | Goal | Stories | Points |
| --- | --- | --- | --- |
| 1 | Foundation: accounts, menu and database | PB-01–PB-04, PB-23 | 16 + CI |
| 2 | Alerts reach the right people | PB-05–PB-08 | 18 |
| 3 | Help in one tap: SOS and calls | PB-09–PB-12 | 18 |
| 4 | Reporting and response, with smart suggestions | PB-13–PB-16 | 26 |
| 5 | Safety knowledge, insights and polish | PB-17–PB-22 | 23 |

## Definition of done

- The story's acceptance criteria are met on a phone (or emulator) in light and dark mode.
- Unit or database tests cover the new logic and all tests pass (`./gradlew testDebugUnitTest`).
- `./gradlew lintDebug` reports no issues and the release build succeeds.
- No secrets in the code; personal data stays on the device unless the user sends it (SOS, report, chat).
- The README and screenshots are updated if the feature is visible to users.
- Merged to `main`, and the CI build has published the APK.

## Acceptance criteria (examples)

**PB-09 Panic button**
- Given I am signed in, when I hold SOS for 3 seconds, a countdown starts and I can cancel it.
- When the countdown ends, a critical incident with my GPS position appears in the officer console.
- My emergency contacts get an SMS with a map link (if SMS is enabled and permission granted).
- I can mark myself safe, and the officer sees the SOS as resolved.

**PB-14 Smart suggestion**
- After I type a title and description, the app shows a suggested category with a confidence, and a severity.
- I can accept the suggestion or pick another category; my choice is what is saved.
