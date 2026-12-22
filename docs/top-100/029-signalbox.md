# 29. Signal box: dispatch trains without a crash

Slug: `signalbox`. Strong group: build in order. [Back to the list](README.md)

**In plain words:** A puzzle game about the person who controls trains at a busy station. A signal box is the small building beside the railway where this work was done with levers. You see the tracks as coloured lines on a dark board, like a real control room.

**What makes it more than basic:** A true railway simulator with a correct safety system, a network of stations and real-looking control desks from several eras.

**Who uses it and when:** Railway fans, many of them in Europe, and people who like exact puzzles. A shift takes about ten minutes.

**How you play:** Trains arrive from different directions with a time and a platform. You tap the start and the end of a route. The points, which are the moving pieces of rail that send a train left or right, switch over, and the signal turns green. The train moves. If two routes cross, one must wait. You lose points for delays, and the game never lets you set two trains on a crash course, just as real equipment wouldn't.

**Example:** The 9:05 express is six minutes late. If you hold the local train, it will be late as well. If you let it go first, the express has to crawl behind it. You find a free side track, and both get through.

**The main screens:**

1. **Stations:** 25 stations from two tracks to twelve, with a rating for each.
2. **Control board:** dark, with thin lines for tracks. Trains are red bars with a number. You tap a start and an end, and the route lights up.
3. **Timetable:** which train comes next, from where, to which platform and how late it is.
4. **End of shift:** punctuality in percent, and the train that caused the longest delay.

**More in the full version:**

- **Network:** 12 stations linked by lines, where one delay travels to the next.
- **Eras:** levers and wires in 1920, buttons in 1960 and a screen in 2020.
- **Timetable editor:** you plan trains, platforms and connections, and then run your own plan.
- **Incidents:** a broken signal, snow, a sick passenger and repair work on a track.
- **Cab view:** a simple picture from the driver's seat of the train that you just let pass.
- **Station builder:** track pieces on a grid, with automatic safety rules.
- **Training:** 20 lessons on real signalling, explained without special words.
- **Service record:** punctuality, promotions and stations that you may run.

**What the first test version has:** 25 stations, an endless mode with a timetable that never stops, three speeds, faults such as a stuck point, and undo. All stations are invented.

**What brings people back:** The endless mode, and stations that you want to finish without a single late train.

**The research:** Game, big build. Score 84 of 100. Evidence B.

**Unmet need:** "make an sandbox or endless section" (Jun 2026). "Every time I send a train off on time is still says that it's wrong" (Nov 2026). "Even if you have a red signal on, the trains will still pass" (Aug 2026).

**Demand:** Rail Dispatch: Train Simulator took in about 2.2K new installs in 30 days, out of about 31K so far.

**Main rivals:**

- [Rail Dispatch: Train Simulator](https://play.google.com/store/apps/details?id=com.raildispatch.bohumin): 10K+ installs, 2.5 stars, 75 reviews, updated Dec 2026. [2.2K new installs in 30 days](https://www.appbrain.com/app/rail-dispatch-train-simulator/com.raildispatch.bohumin).
- [Train Dispatcher Game: Segnalo](https://play.google.com/store/apps/details?id=com.appymole.segnalo): 100+ installs, no rating yet, 0 reviews, updated Nov 2026.

**How you win:** Interlocking that is always right, plus an endless timetable. Correct logic is the whole product here.

**How people find it:** "train dispatcher", "railway signal game", "train control game".

**How it earns:** Interstitial between shifts, rewarded hint. European railway fans pay above the world average in ads.

**Build:** For the first version: 5 to 7 weeks. The interlocking rules need exhaustive tests. The full version adds about 4 to 8 weeks.

**Risks:** Low. Invent stations and avoid real operators' names.

**First version, in short:** 25 track layouts, endless mode, 3 speeds, fault events, undo.

**Why it is number 29:** A game rated 2.5 still takes in about 2.2K installs a month. A smaller crowd than cars, so it follows Junction control and reuses its timetable and queue code.
