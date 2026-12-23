# Decisions

Choices made while building, where `PRD.md` left room or where the build differs from it.

| PRD | What was built | Why |
| --- | --- | --- |
| Room and DataStore | One JSON document with a checksum, written to a temporary file and moved into place, with the version before it kept | Patterns are calculated, so even years of shifts stay small. Undo is the earlier document, a backup is the same document, and there are no migrations to go wrong |
| Glance widgets | Plain RemoteViews | No extra library, and full control of the look |
| Four modules | `:domain` for the rules, `:app` with the packages `data`, `alarm`, `widget`, `share` and `ui` | The line that matters is between rules and Android |
| A banner on Reports | None there | It would have been right under the export buttons |
| A widget for one job each | One choice for all widgets, on the widgets page | Simpler to find. Can be split per widget later |
| Rating question after 10 alarms | Left out | It needs another library from Google |
| Drafts of unfinished forms | Kept while the app is in memory, not after Android closes it | Saved work is never lost. Only an open form is |
| Side panel for a day on tablets | The same sheet as on a phone, with a rail instead of tabs | Can follow when tablets matter |

## Alarms
- `setAlarmClock` for wake-up alarms, so Android shows them and lets them through in deep sleep.
- The next 30 alarms are kept in storage that can be read before the first unlock. It holds shift names and times, nothing else.
- An alarm that goes unanswered for ten minutes pauses for five and tries again, three times. Then a notice stays.
- An alarm missed because the phone was off still rings if it is less than 15 minutes late and the shift hasn't started.

## Privacy
- A shared picture shows leave and sick days as ordinary days off, without a reason.
- A roster file for someone else holds days, times and shift names only. A test checks this.

## Texts
Write `t("...")` in the code and run `python3 scripts/strings.py`. It moves the text to `strings.xml`.
