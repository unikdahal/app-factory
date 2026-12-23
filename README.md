# Shift Calendar

An offline Android calendar for people who work shifts. This branch stands alone and is never merged into `main`.

- `PRD.md`: what it has to do. `DECISIONS.md`: where the build differs, and why.
- `domain/`: every rule, in plain Kotlin with tests. `scripts/g.sh -PlogicOnly :domain:test`
- `app/`: screens, alarms, widgets, sharing and ads.
- `scripts/walk.txt`: the walk that CI plays on an emulator, with a real alarm and two restarts.
- `store/`: texts for Google Play.

Every push builds the app. The pictures and the APK are on the branch `shots/shift-calendar`.
