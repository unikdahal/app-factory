# Shift Calendar: product requirements

Dec 23, 2026 · @Unik Dahal

## 1. What we are building

An offline Android shift calendar that a nurse, guard or factory worker can set up in under a minute, and trust to wake them for work. It wins on three things: alarms that ring, a calendar that never loses data, and no ads in the way.

**Working title:** Shift Calendar: Work Roster (27 of 30 characters). **Label under the icon:** Shift Calendar. **Package:** `com.inkfernstudio.shiftcalendar`, final after the first upload.

### Why there is room

| What was seen in December 2026 | What we do about it |
| --- | --- |
| A reviewer of [Work Shift Calendar](https://play.google.com/store/apps/details?id=com.lrhsoft.shiftercalendar&hl=en_US) (10M+ downloads) says shift alarms stopped going off | Alarm engine built first, with a test alarm and a visible log |
| A reviewer of [Shift Work Calendar](https://play.google.com/store/apps/details?id=com.dddev.shiftwork&hl=en_US) (1M+) meets an ad every few actions | No ad while adding, editing or checking a shift |
| A user of [another planner](https://play.google.com/store/apps/details?id=com.ebisusoft.shiftworkcal.playstore&hl=en_CA) could not open it offline while it waited for an ad | The calendar is drawn before any ad code starts |
| Users ask for automatic breaks, deductions and a leave balance | All three are in version 1 |
| A user had to redo the schedule on a new phone | Automatic backup, plus a file they own |

**The main risk is being found.** Two rivals launched in 2026 had about [120](https://www.appbrain.com/app/shiftdeck-shift-work-calendar/com.naughtyspirit.shiftdeck) and [240](https://www.appbrain.com/app/shift-planner-rota-hours/com.vantashift.app) installs. Quality alone does not fix that, so section 10 has a point at which to stop.

### Goals

| Goal | Target | How it is measured |
| --- | --- | --- |
| Fast start | First roster on screen in 60 seconds | Timed with 5 testers |
| Alarms that ring | 100% on test phones, within 60 seconds of the set time | Alarm log during the closed test |
| Stability | Crashes under 1.09% and freezes under 0.47% of daily users | Android vitals |
| Being found | 5 or more installs a day from search, 30 days after launch | Play Console |
| Quality | 4.6 stars or higher after 100 ratings | Play Console |

## 2. Users and scope

### Who it is for

| Person | Works | Needs most |
| --- | --- | --- |
| Asha, hospital nurse | A new roster every month, 12-hour days and nights | Paint a month quickly, wake for a 06:00 start |
| Marco, factory operator | Fixed 4 on, 4 off, days and nights | Set once, see two years ahead |
| Joon, security guard with two jobs | Two employers, different rates | Hours and expected pay for each job |
| Lena, partner of a shift worker | Office hours | Days when both are off |

### In version 1

- Calendar with month, week, year and list views
- Shift types, repeating patterns, painting, single-day changes and undo
- Up to 5 jobs, and up to 3 other people’s rosters to compare
- Shift alarms, leave-home reminders, test alarm and alarm log
- Hours, breaks, overtime, extra pay, deductions and pay periods
- Leave balances, public holidays entered by the user, day notes
- Sharing as picture, PDF, CSV, calendar file or roster file
- Automatic backup, manual backup and restore
- Three home screen widgets
- English, with every text ready for translation

### Later

| Version | Adds |
| --- | --- |
| 1.1 | German, Spanish, Italian, Korean and Japanese, each read by a native speaker first |
| 1.2 | Reading a roster from a photo, on the phone only |
| 1.3 | QR code sharing and a Wear OS tile |

### Not planned

- Accounts, a server, chat, or shift swapping between coworkers
- Sleep or health advice, because Play treats health apps differently
- Claims about any country’s labour law, tax or public holidays. The user enters the rules, and the app does the sums.

## 3. Screens and navigation

Four tabs at the bottom: **Calendar, Pay, Alarms, More**. The app always opens on Calendar, at today. On screens wider than 600dp the tabs become a side rail, and the day opens beside the calendar.

| ID | Screen | What it holds | Opens from |
| --- | --- | --- | --- |
| S01 | Welcome | Three choices for how the user works | First launch only |
| S02 | Pattern picker | Ready-made patterns, each with a two-week preview | S01, S06, S20 |
| S03 | Pattern editor | A strip of days to fill, length 1 to 84 days | S02 |
| S04 | Start day | “Which day of the pattern is today?” with live preview | S02, S03 |
| S05 | Calendar | Next-shift card, then month, week, year or list | Tab |
| S06 | Paint mode | Brush bar with shift types, undo, redo, Done | S05 |
| S07 | Day sheet | Shifts, times, alarm, notes, leave and pay for one day | Tap a day |
| S08 | Shift editor | One shift on one day | S07 |
| S09 | Shift types | List, reorder, add | More, S06 |
| S10 | Shift type editor | Name, letter, colour, times, break, alarm, rate | S09 |
| S11 | Pay | Expected pay and hours for the current period, with a breakdown | Tab |
| S12 | Pay rules | Rate, overtime, extras, deductions, pay period | S11 |
| S13 | Reports | Any date range, by job and shift type, with export | S11 |
| S14 | Alarms | Next alarm, the coming 14 days, alarm check | Tab |
| S15 | Alarm check | Each setting that can stop an alarm, with a fix button | S14 |
| S16 | Alarm log | Last 60 alarms: set for, rang at, what the user did | S14 |
| S17 | Ringing | Full screen: time, shift, Snooze, Stop | An alarm |
| S18 | Leave | Balances and history by leave type | More, S07 |
| S19 | Compare | Two to four rosters together, shared days off marked | S05, More |
| S20 | Jobs and people | Add, edit, archive, change pattern | More |
| S21 | Share | Choose what, the dates and the format | S05, S13 |
| S22 | Backup | Last backup, save, restore | More |
| S23 | Settings | Week start, clock, theme, sounds, privacy | More |

### Rules for moving around

- Back closes a sheet, then leaves paint mode, then returns to Calendar, then leaves the app.
- Leaving a form with changes keeps them as a draft. It never asks “Discard?” for a form that was not touched.
- Widgets and notifications open the exact day or alarm they show.
- Every screen has a designed empty state with one clear action.

## 4. Flows: setup, calendar and shifts

### F01 First launch

1. S01 asks “How do you work?” with three large choices: **Same pattern repeats**, **Different every time**, **I have a backup**.
2. Same pattern goes to F02. Different every time goes to F03 with four starter types: Morning 06:00 to 14:00, Afternoon 14:00 to 22:00, Night 22:00 to 06:00, Off.
3. I have a backup goes to F18.
4. If Android has already restored a backup, S01 is skipped and a card says “Your roster is back” with its date.
5. After the first roster, one card offers alarms (F08). It can be dismissed, and does not come back.

No sign-up, tour, permission request or ad appears in this flow. Skipping lands on an empty calendar that works.

### F02 Set a repeating pattern

1. S02 lists the patterns below, and “Make my own”.
2. The user picks one, and checks the times of its shift types on the same screen.
3. S04 shows the pattern as a strip. The user taps the day that matches today, or picks another date.
4. The calendar behind it updates at once. **Save** applies the pattern with no end date.
5. For a job that already has a pattern, the app asks from which date. The old pattern ends the day before, so history stays.

| Pattern | Length in days | Sequence |
| --- | --- | --- |
| 5 on, 2 off | 7 | 5 work, 2 off |
| 4 on, 4 off | 8 | 4 work, 4 off |
| 4 on, 4 off, days and nights | 16 | 4 day, 4 off, 4 night, 4 off |
| 2-2-2-2 | 8 | 2 morning, 2 afternoon, 2 night, 2 off |
| 2-2-3 | 14 | 2 work, 2 off, 3 work, 2 off, 2 work, 3 off |
| 2-2-3, days and nights | 28 | The 14 days as day shifts, then as nights |
| DuPont | 28 | 4 night, 3 off, 3 day, 1 off, 3 night, 3 off, 4 day, 7 off |
| 24 on, 48 off | 3 | 1 work, 2 off |
| 48 on, 96 off | 6 | 2 work, 4 off |

**Own pattern (S03):** tap a shift type to add it to the strip, long-press to repeat it, drag to reorder, and save under a name.

### F03 Paint a roster

1. The user taps the brush on S05. The brush bar rises, and the month stays in view.
2. They choose a shift type, then tap days or drag across them. Each touched day fills at once, with a light tick.
3. A second tap with the same brush clears the day. **Off** and **Clear** are separate brushes: off is a decision, clear returns the day to the pattern.
4. “Next” moves the brush forward one day after each tap, for typing in a printed roster quickly.
5. Undo and redo work for the whole session. **Done** closes the bar and says “14 days changed” with Undo.
6. Every stroke is saved as it happens. Closing the app mid-way loses nothing.

### F04 Look at the calendar

- **Next-shift card:** “Night, today 22:00 to 06:00”, time until it starts, and its alarm. During a shift it shows time left. With nothing ahead it says “No shifts planned” and offers paint mode.
- **Month:** swipe between months. A day shows its colour band, letter, note dot and leave mark. Two shifts split the cell.
- **Week:** a 24-hour grid. **Year:** twelve small months. **List:** the next 90 days.
- **Today** button appears once today is off screen.
- **Find a date:** pick any date up to two years ahead, or “next free weekend”.

### F05 Change one day

1. Tap a day to open S07, then a shift to open S08.
2. The user can change times, type, job, break or alarm, add a second shift, or remove one.
3. The change belongs to that day only. The day shows a small corner mark and “Changed from pattern”.
4. **Back to pattern** removes the change. Every save offers Undo for 10 seconds.
5. If two shifts overlap, a line says so. Saving is still allowed, because on-call duties can overlap.

Quick actions on S07: **Sick**, **Leave**, **Swap to another day**, **Extra hours**, **Note**.

### F06 Swap and copy

1. **Swap to another day:** pick the other day. Both days exchange shifts, and both get the corner mark.
2. **Copy week or month:** choose the source and the target. The app shows how many filled days will be replaced before it copies.

### F07 Shift types

1. S10 holds name, letter (1 to 3 characters), colour, start, end, break, alarm and optional rate.
2. An end at or before the start means the next day, and the screen says “Ends next day”. Equal times mean 24 hours.
3. When times or pay change on a used type, the app asks: **From today** (default) or **All days**.
4. Deleting a used type archives it. Past days keep it, and it leaves the brush bar.

## 5. Flows: alarms, pay, leave, sharing and backup

### F08 Turn on alarms

1. The user switches alarms on in S14, S10 or the setup card.
2. They pick a lead time for each shift type, such as 90 minutes before. A second alarm and a leave-home reminder are optional.
3. Only now does the app ask for notification permission, after one sentence that says why.
4. S15 opens and checks each item in the table. Items that are fine show a tick.
5. **Test alarm** rings in 20 seconds. The app asks the user to lock the phone and wait.
6. If it rang, the user confirms and S14 shows “Alarms are ready”. If not, S15 shows what to try next.

| Check | If it fails |
| --- | --- |
| Notifications allowed | Button to the setting |
| Exact alarms allowed | Button to the setting |
| Full-screen alarms allowed | Button to the setting. Without it the alarm still sounds, as a notification |
| Alarm volume above zero | Slider on the same screen |
| Battery limits | Button to the battery setting |
| Phone maker’s own limits (Xiaomi, Vivo, Oppo, Realme, Samsung, Huawei) | Short steps for that maker. The app cannot read these settings, so it says so and relies on the test alarm |

### F09 An alarm rings

1. S17 opens over the lock screen with the time, the shift and its start time.
2. Sound rises over 20 seconds on the alarm channel, with vibration.
3. **Snooze** gives 5, 10 or 15 minutes. **Stop** needs a slide, so it is not pressed half asleep.
4. With no answer after 10 minutes it pauses, then rings again 5 minutes later, up to three times. After that a “Missed alarm” notification stays.
5. During a phone call it vibrates and shows a notification, and sounds after the call.
6. Every step goes into the alarm log (S16).

### F10 Alarms follow the roster

- Any change to a day, type, pattern, job or leave recalculates that day’s alarms at once.
- Leave, sick and off days have no alarm. If the user removes a shift less than 12 hours ahead, a line confirms “The 04:30 alarm was cancelled”.
- **Skip once** in S14 silences one alarm without changing the shift.
- **Pause all** needs an end date, so alarms cannot stay off by accident.

### F11 Set up pay

1. S11 starts with one question: the hourly rate, or “Only track hours”.
2. S12 then offers breaks, overtime, extras, deductions and pay period. Each starts off, and has a live example underneath.
3. Each job has its own rules and currency. Totals in different currencies are never added.
4. A new rate asks for a start date, so earlier periods do not change.

### F12 See and check pay

1. S11 shows the current period: expected pay, hours, and how much is already worked.
2. Tapping the total opens the breakdown: normal hours, overtime, each extra, deductions.
3. Tapping a line lists the shifts behind it.
4. **Compare with payslip:** the user types the amount received, and the app shows the difference.
5. The word “Estimate” stays beside every total.

### F13 Reports

The user picks dates and jobs in S13. The report shows hours, shifts by type, nights, weekends, overtime, leave and pay. It exports as PDF or CSV.

### F14 Leave

1. For each leave type, the user sets the yearly amount in days or hours, the date the leave year starts, and any carry-over.
2. Adding leave from S07 or by painting a range replaces shifts and lowers the balance. Days that were already off do not use up leave.
3. S18 shows used, booked and left. A balance below zero is allowed, and marked.

### F15 Notes and holidays

- A day note has text and an optional reminder time. Search covers all notes.
- The user marks a public holiday on a day, once or every year. Extra pay can apply to it.

### F16 Share a roster

1. S21 asks what (one job or all), which dates, and the format.
2. **Picture:** one month, designed to be read in a chat. **PDF:** a printable month or timesheet. **CSV:** rows for a spreadsheet. **Calendar file (.ics):** for other calendar apps. **Roster file:** for someone else with this app.
3. Pay, notes and leave reasons are left out unless the user ticks them.
4. A preview shows exactly what will be sent, then the phone’s share sheet opens.

### F17 Compare with a partner

1. **Add person** offers two ways: open a roster file they sent, or enter their pattern by hand.
2. S19 shows the rosters as stacked bands, and marks days when everyone is off.
3. **Next days off together** lists the coming ten.
4. Opening a newer file from the same person replaces the old one, after showing how many days changed.
5. Other people’s rosters never set alarms or count toward pay.

### F18 Backup and restore

1. **Automatic:** the app keeps one snapshot file that Android’s own backup copies to the user’s Google account, when backup is on. No sign-in in our app.
2. **By hand:** S22 saves one file to a place the user picks. It also offers a monthly reminder.
3. **Restore:** pick a file, see its date and contents, then choose **Replace** or **Add to what is here**.
4. Before any restore the app keeps a safety copy, and offers Undo for 7 days.
5. A damaged file, or one from a newer version, is refused with a clear reason. Current data is not touched.
6. Alarms are set again after a restore, and S15 opens because permissions do not travel to a new phone.

### F19 Widgets

| Widget | Shows | Tap |
| --- | --- | --- |
| Next shift, 2×2 | Type, start, time until, alarm | Opens that day |
| Week, 4×1 | Seven days with letters and colours | Opens the tapped day |
| Month, 4×4 | The month grid, with arrows | Opens the tapped day |

Widgets follow roster changes at once, and the date at midnight. They support light and dark, text scaling and a choice of job. Widgets and notifications never show ads.

### F20 Jobs

1. Add a job with a name, colour, pattern and pay rules.
2. With two or more jobs, chips above the calendar filter it.
3. **Archive** ends the pattern on a date and keeps history. **Delete** asks once, names what goes, and can be undone for 30 days in Settings.

### F21 Settings

Week start, 12 or 24-hour clock, theme (system, light, dark, black), sounds, vibration, how hours across midnight are counted, privacy choices, privacy policy, deleted items, and delete all data. Deleting everything needs the word DELETE typed in.

## 6. Design

**The idea is the light of the day.** Every shift is drawn as a band of the sky it covers: apricot at dawn, blue at noon, rose at dusk, indigo at night. A tired person can read a month from the colours alone, and nobody will mistake it for a default Material calendar.

### Colour

| Use | Light | Dark | Text on it |
| --- | --- | --- | --- |
| Background | #EEF2F6 | #0E1226 | #17203A / #E9EDF7 |
| Surface | #FFFFFF | #1A2140 | #17203A / #E9EDF7 |
| Action | #2B4BC9 | #9DB2FF | #FFFFFF / #0E1226 |
| Morning | #F6B04A | #F6B04A | #17203A |
| Day | #7CC4EC | #7CC4EC | #17203A |
| Evening | #E8879B | #E8879B | #17203A |
| Night | #343A86 | #8C97F2 | #FFFFFF / #0E1226 |
| Leave | #7CCBA8 | #7CCBA8 | #17203A |
| Off | #DDE4EB | #2A3257 | #17203A / #E9EDF7 |

Users can choose from 16 tested shift colours. Text contrast is at least 4.5 to 1 on each. Colour is never the only sign: the letter always shows, and leave and sick also have their own mark. There is also a black theme for OLED screens.

### Type, shape and icon

- **Type:** Atkinson Hyperlegible Next if its open licence is confirmed, otherwise the phone’s font. Digits line up in tables. Korean and Japanese use the system font.
- **Shape:** cells have 10dp corners, sheets 28dp. A shift that crosses midnight runs into the next cell, so a night looks like one piece.
- **Icon:** a square calendar cell split by a horizon, day above and night below. No text. It includes a themed one-colour version.

### Motion and sound

- Painting a day fills it from the touched point in 120 ms.
- The next-shift card’s sky moves slowly with the real time of day.
- Month changes follow the finger. Opening a day grows from its cell.
- With “remove animations” on, everything fades in 100 ms or less.
- Six alarm sounds, made in code for this app, from gentle to loud. The user can also pick a phone sound.

### Words

Short, plain and calm. “Alarm set for 04:30”, not “Success!”. Errors say what happened and what to do next.

### For everyone

- Works at 200% text size, with TalkBack, in landscape, on small phones and on tablets.
- TalkBack reads a cell as “Friday 25 December, night shift, 22:00 to 06:00, alarm 20:30”.
- Touch targets are at least 48dp. Painting also works by tapping, without dragging.
- Layouts mirror for right-to-left languages, and leave 40% extra room for longer words.

## 7. Data and rules

All rules live in plain Kotlin without Android code, and each has a unit test before its screen exists.

### Data model

| Record | Main fields |
| --- | --- |
| Job | id, name, colour, owner (me or a person), currency, time zone, archived date |
| ShiftType | id, job, letter, name, colour, kind (work, off, on call, training), order, archived |
| ShiftTypeVersion | type, valid from, start minute, end minute, break minutes, break start, rate override |
| Pattern | id, name, list of shift type ids, one per day |
| PatternUse | job, pattern, start date, day index on the start date, end date |
| DayChange | job, date, full list of shifts for that day, reason (manual, swap, sick, leave) |
| PayRules | job, valid from, base rate, overtime, extras, deductions, pay period |
| AlarmRule | shift type, minutes before, kind (wake, leave home), sound, snooze |
| AlarmEvent | planned time, rang at, result |
| LeaveType, LeaveEntry | yearly amount, unit, leave year start, carry-over; date, amount |
| DayNote, Holiday | date, text, reminder; date, name, every year or once |

### Rules for the calendar

1. A day’s shifts are its DayChange if there is one, otherwise the pattern in use on that date, otherwise nothing.
2. Pattern position = (days since the start date + start index) modulo length, always zero or more, also for dates before the start.
3. Shifts are calculated when shown. The app never writes years of rows to the database.
4. A shift belongs to the date it starts on.
5. Times are wall-clock times in the job’s time zone. Length is real elapsed time, so clock changes count correctly.
6. If a clock change skips a start time, the first valid minute after it is used. If a time happens twice, the first one is used.

### Rules for pay

1. Money is stored as whole numbers in the currency’s smallest unit, with 0, 2 or 3 decimals. Time is stored in whole minutes.
2. Paid minutes = length minus unpaid break. A break without a set time sits in the middle of the shift.
3. Daily overtime is the paid time above the daily limit. Weekly overtime is the paid time above the weekly limit, without hours that are already daily overtime.
4. Extras (night hours, weekend, holiday, shift type) apply to the minutes they cover, as a percentage of the base rate or an amount per hour.
5. When extras overlap, the user chooses **add together** (default) or **highest only**.
6. Overtime and extras are both calculated from the base rate, not from each other.
7. Percentage deductions come off the gross, then fixed amounts.
8. Rounding happens once per line, half up. The total is the sum of the lines shown.
9. Pay periods: weekly, every two weeks from a chosen date, twice a month, or monthly from a chosen day. A day that a month lacks becomes its last day.

### Test cases that must pass

| Case | Input | Expected |
| --- | --- | --- |
| Pattern ahead | 4 on, 4 off from 1 Jan 2027 | 25 Dec 2027 is off (position 6) |
| Pattern before its start | Same, asked for 31 Dec 2026 as a calculation | Position 7, off |
| Night over midnight | 22:00 to 06:00 | 8 hours, belongs to the first date |
| Clocks go forward | Berlin, 27 Mar 2027 22:00 to 06:00 | 7 hours |
| Clocks go back | Berlin, 30 Oct 2027 22:00 to 06:00 | 9 hours |
| Unpaid break | 09:00 to 17:00, 30 min, rate 20.00 | 7.5 h, 150.00 |
| Night extra | 19:00 to 07:00, 60 min break, rate 20.00, +25% from 22:00 to 06:00 | 11 h paid, 7 h night, 255.00 |
| Daily overtime | 08:00 to 18:30, 30 min break, rate 20.00, 1.5× after 8 h | 220.00 |
| Weekly overtime | Five shifts of 9 paid hours, 1.5× after 40 h | 950.00 |
| Both limits | Same week, also 1.5× after 8 h a day | 950.00, not more |
| Weekend extra | Friday 22:00 to 06:00, rate 20.00, +10% Saturday and Sunday | 172.00 |
| Deductions | Gross 1,000.00, 20%, then 30.00 | 770.00 |
| Alarm on the day before | Shift at 00:30, 90 minutes before | 23:00 the previous day |
| Rate change | New rate from 15 March | 1 to 14 March unchanged |
| Leave on an off day | Leave from Friday to Monday, weekend off | Uses 2 days |

Also run randomised tests: undo after any series of edits returns the same roster, and backup then restore returns the same data.

## 8. Ads, privacy and permissions

### Ads

| Place | Rule |
| --- | --- |
| Calendar, Pay and Reports | One banner in a fixed space at the bottom, above the tabs and with a gap. It never moves the content |
| Paint mode, day sheet, all forms | None |
| Alarms, alarm check, ringing, onboarding, backup | None |
| Widgets and notifications | None, ever |
| Full screen | Only after a finished PDF, CSV or picture export, once the user is back. At most one a day, and never in the first three days |

- The first session has no ads at all.
- With no network the banner’s space is empty and calm. Nothing waits for an ad.
- Consent uses Google’s UMP before any ad request. Settings keeps a “Privacy choices” row where the law asks for it.
- Debug and test builds use Google’s test ad IDs only.
- No feature is locked behind an ad. Version 1 has no purchases.

### Privacy

- The roster, pay and notes stay on the phone, in the user’s own Android backup, or in files the user makes.
- No account, server or analytics. The only network use is ads, consent and Android’s own backup.
- Ad requests carry no roster, job or pay data.
- The audience is adults: 18 and over.

### Permissions

The owner has to say yes to this list, because it goes beyond the other apps.

| Permission | Why | Asked |
| --- | --- | --- |
| `POST_NOTIFICATIONS` | Alarms and reminders | When the first alarm is turned on |
| `USE_EXACT_ALARM` (Android 13+) | Shift alarms to the minute | Granted at install |
| `SCHEDULE_EXACT_ALARM` (up to Android 12L) | Same | Setting opened from S15 |
| `USE_FULL_SCREEN_INTENT` | Alarm over the lock screen | Checked in S15 |
| `RECEIVE_BOOT_COMPLETED` | Set alarms again after a restart | None |
| `FOREGROUND_SERVICE` and the type chosen for alarms | Keep ringing until stopped | None |
| `VIBRATE`, `WAKE_LOCK` | Alarm vibration, waking the screen | None |
| `INTERNET`, `ACCESS_NETWORK_STATE`, `AD_ID` | Ads | None |

No location, contacts, camera, microphone, calendar or storage permission.

Google says [calendar and alarm clock apps](https://developer.android.com/about/versions/14/changes/schedule-exact-alarms) are the ones meant to use `USE_EXACT_ALARM`. Play still checks it, so alarms must be clear in the store text and screenshots. The full-screen alarm needs a declaration in Play Console, which the owner fills in.

## 9. Technical build

### Branch

The app lives alone on a new, empty branch, `app/shift-calendar`, in `unikdahal/app-factory`. It shares no history with `main` and is never merged into it.

```bash
git clone https://github.com/unikdahal/app-factory shift-calendar
cd shift-calendar
git switch --orphan app/shift-calendar
```

- The repo’s `CLAUDE.md` and folder layout do not apply here. This document is the rule book.
- Code from `main` may be copied when it helps: ad pacing, consent, `phone_run.py`, `ci_wait.sh` and the CI workflow.
- Save this document as `PRD.md` in the first commit. Write choices made along the way in `DECISIONS.md`.
- Do not touch any other branch, except `shots/shift-calendar` for CI pictures.

### Stack

| Part | Choice |
| --- | --- |
| Language and UI | Kotlin 2.4.10, Jetpack Compose (BOM 2026.12.00), own theme |
| Build | Gradle 9.6.0, Android Gradle Plugin 9.5.0, Java 21 to build, Java 17 target |
| Android versions | Minimum 26, target 36, compile 37 |
| Storage | Room for the roster, DataStore for settings |
| Widgets | Jetpack Glance |
| Ads and consent | play-services-ads 25.6.0, UMP 4.0.0 |
| Files | Android’s PdfDocument, own CSV and .ics writers, kotlinx.serialization for backups |

The versions named are the ones `main` builds with. For Room, DataStore and Glance, use the newest stable versions that work with them. No other library without a reason in `DECISIONS.md`.

### Modules

| Module | Holds | May use Android |
| --- | --- | --- |
| `:domain` | Rosters, patterns, pay, leave, alarm planning, file formats | No |
| `:data` | Room, DataStore, backup, migrations | Yes |
| `:alarm` | Planning, ringing, receivers, alarm log | Yes |
| `:app` | Screens, widgets, sharing, ads | Yes |

Each screen has one ViewModel with one immutable state. The clock and time zone are passed in, never read directly, so tests can set them.

### Alarm engine

1. After every roster change, plan the next 30 alarms. Compare them with those already set, then add and cancel only the difference.
2. Wake-up alarms use `setAlarmClock`. Leave-home reminders use `setExactAndAllowWhileIdle`.
3. Plan again after a restart, app update, clock change, time zone change, restored backup, permission change, and every alarm.
4. Copy the next alarms to storage that is readable before the first unlock. An alarm must ring after a night-time restart, even if the phone is still locked.
5. A foreground service plays the sound. Check the right service type on Android’s page: `systemExempted` is meant for this kind of app when it holds the exact alarm permission.
6. Each alarm has a fixed ID from job, date and rule, so it can never ring twice.
7. If the phone was off at alarm time, show “Missed while the phone was off” on start. If less than 15 minutes late and the shift has not begun, ring.
8. **Honest limit:** if the user force-stops the app, Android cancels its alarms. S15 says so, and the app plans them again when opened.

### Backup

- Within a minute of a change, write one compact snapshot file. Android’s backup includes only this file and settings, not the live database.
- The file has a version number and a checksum. Every older version stays readable, with a test file for each.
- Database changes always have a tested migration. Never wipe data to upgrade.

### Speed

| What | Limit |
| --- | --- |
| Cold start to a drawn month | 800 ms on a phone with 4 GB of memory |
| Changing month | No dropped frames at 60 Hz |
| Paint stroke to colour | Under 50 ms |
| Year view, 5 jobs | 300 ms |
| Download size | Under 12 MB |

### CI on this branch

1. The workflow file sits on this branch and runs on every push to it. A manual start does not work, because GitHub needs the file on the default branch for that.
2. First the unit tests, then lint, then a debug APK and a shrunk release build.
3. An emulator plays through the main flows and takes screenshots, in light, dark, landscape and 200% text.
4. An alarm test on the emulator sets a shift alarm two minutes ahead, turns the screen off, and checks the log. It repeats after a restart.
5. Pictures go to the branch `shots/shift-calendar`. The debug APK stays as a download for 14 days.
6. Signing keys and live ad IDs never enter the repo.

## 10. Build order, quality and launch

### Build order

Each step ends with a green build, and screenshots looked at in full size.

| Step | Contains | Done when |
| --- | --- | --- |
| 1. Rules | `:domain` and all test cases in section 7 | Every case passes |
| 2. Alarms | Alarm engine, ringing, check, log | The emulator alarm test passes, also after a restart |
| 3. Calendar | F01 to F07, data, undo | A 2-2-3 roster can be set up and changed |
| 4. Look | Section 6 on every screen so far | Better to look at than the leaders, side by side |
| 5. Pay and leave | F11 to F15 | Totals on screen match the test cases |
| 6. Sharing, people, backup | F16 to F18, F20 | A backup moves to a clean emulator with no difference |
| 7. Widgets, settings, ads | F19, F21, section 8 | Flight mode works everywhere |
| 8. Store ready | Texts, icon, pictures, privacy page | The checklist below is complete |

### Finished means

- [ ] Every flow F01 to F21 works as written, or `DECISIONS.md` says why not
- [ ] A first roster takes 60 seconds or less
- [ ] Alarms rang on real Xiaomi, Samsung and Vivo phones: locked, overnight, after a restart, and with battery saver on
- [ ] Closing the app at any moment loses nothing
- [ ] Every screen works in dark mode, landscape, 200% text and TalkBack
- [ ] No ad appears where section 8 says none
- [ ] Every sentence in the store listing is true in the app
- [ ] What could not be tested is listed openly

The agent cannot do the real-phone check. The owner and testers do it with the debug APK.

### Store listing

- **Title:** Shift Calendar: Work Roster. Search Play for the name before using it.
- **Short description:** Plan rotating shifts, set work alarms and track hours, breaks and pay. (70 characters)
- **Category:** Productivity.
- **First pictures:** the month, a ringing alarm, choosing a pattern, pay, days off together, widgets.
- No words such as best, top or free, and no brand names.
- Pay is described as an estimate for tracking hours. The owner answers Play’s financial features form.

### Launch and when to stop

1. Closed test with at least 12 people for 14 days in a row. Try to include five real shift workers.
2. Launch in English. Add languages one at a time, and compare installs from search.
3. Ask for a rating once, after a user has had 10 alarms ring and opened the app on 14 days. Use Google’s own rating window.

| When | Go on if | Otherwise |
| --- | --- | --- |
| 30 days after launch | 5 or more installs a day from search | Change title and pictures once, add German and Korean |
| 90 days after launch | 20 or more installs a day, or clear growth | Fix faults only, and move on to the next app |

### Owner’s decisions

| Question | Used until decided |
| --- | --- |
| Accept the permissions in section 8? | Yes, since shift alarms need them |
| Offer a one-time “remove ads” purchase? | No. Ads only |
| Keep the package prefix `com.inkfernstudio`? | Yes. It cannot change after the first upload |
| Which support email and website? | Placeholders, which block the store step |
