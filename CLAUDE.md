# App factory

One repo, many Android apps and games. Kotlin, Jetpack Compose, AdMob, fully offline. GitHub Actions builds each app, plays through it on an emulator, and takes its store screenshots.

**The goal is an app people keep.** Build the whole experience, from first launch to the hundredth. There is no fixed number of screens or features. `docs/EXPERIENCE.md` is the bar.

## Most important rule: the UI and UX must be the highest level possible
This outranks speed, scope and the number of apps. Every screen has to look and feel like the work of a top studio: distinctive, polished, fluid, and obvious to use the first time.
- Design before you code: palette, type, shapes, motion and sound, written in `SPEC.md`. Never ship default Material screens, stacked plain buttons or the template's layout.
- Every touch gets an answer, every change moves, and every state is designed: empty, loading, winning, losing, error.
- Look at every picture from the phone run at full size, and compare it with the best app in the category. If ours isn't clearly better to look at and to use, keep working.
- **A green build with an average interface is a failed build. Don't mark it ready and don't merge it.**

## Map
- `apps/<slug>/SPEC.md`: what the app does. Read it first.
- `apps/<slug>/logic/`: plain Kotlin rules and their unit tests. No Android imports.
- `apps/<slug>/app/`: Compose screens and resources.
- `apps/<slug>/shots.txt`: the walk that CI plays on an emulator.
- `apps/<slug>/listing/en-US/`: store texts and pictures.
- `core/logic`, `core/ui`: saving, ad pacing, ads, consent, age question, parental gate, frame.
- `docs/EXPERIENCE.md`: how good an app has to be. Read it before designing.
- `docs/PORTFOLIO.md`: the seven games being built now, in order. `docs/top-100/`: the longer list of ideas.
- `docs/PUBLISH.md`: packaging and publishing. Read it before store, listing or release work.
- `private/`: tester logs and my numbers. Git ignores it. The repo is public, so never copy anything from here into a tracked file.

## Commands
- Logic tests, no Android SDK needed: `scripts/g.sh -PlogicOnly :apps:<slug>:logic:test`
- New app: `scripts/new-app.sh <slug> <package> "<Name>"`. The slug may have hyphens, the package may not.
- Checks: `python3 scripts/check_app.py <slug> --store`
- Script tests: `python3 -m unittest discover -s scripts/tests`
- Use `scripts/g.sh`, not `./gradlew`. It prints only the errors.
- Wait for CI and read its short error report: `scripts/ci_wait.sh <branch>`
- Android builds and phone runs happen in CI. After a run, `git fetch origin shots/<slug>` has the pictures and `facts.md`.

## Where you probably are
A cloud machine without an Android SDK, and often without access to Maven, Google or Gradle's servers. Then CI is your compiler, for the logic tests too.
- Push the logic with its tests first (about two minutes), then the screens. A full run with the emulator takes 10 to 15 minutes, so write in large, careful steps.
- Logs and artifacts often can't be downloaded. Errors come through `ci_wait.sh`, pictures through the branch `shots/<slug>`.
- Start with `git fetch --unshallow` if the clone is shallow, or merges go wrong.

## How to build
- A game draws its whole screen on `AppStage`, with its own theme and `rememberPrivacyLinks` in its settings. `AppFrame` with its title bar is for tools.
- In a `MIXED_AUDIENCE` app, `shots.txt` has to answer the birth date question first. See `apps/two-player-pack/shots.txt`.
- Decide design, names, features and wording yourself. Write the reasons in SPEC.md.
- Rules first: every rule in SPEC.md gets a unit test in `logic/` before its screen exists.
- One branch and one pull request per app. Small commits. Don't mix two apps in one branch.
- Look at good patterns in other apps, but don't copy a layout, a palette or a text. Two apps of ours must never feel like one app twice.
- When two apps need the same logic, move it and its tests to a core module.
- Shared code may change when an app needs it. Do that in its own commit, and keep the other apps green.
- After each CI run, look at every screenshot, and at the landscape, dark and large-text ones. Fix what looks weak, then run again. A green run with an ugly picture isn't done.

## Lines that stay
These come from Google's rules, the law or my privacy, so no design reason outweighs them.
- No accounts, server or analytics. Ads only through `BottomBanner` and `Ads.onTaskFinished`, after a visible result.
- Set the audience in `AdConfig`. It has to match who the app is really for.
- No permission except `VIBRATE`, unless I say yes. Use the photo picker, the file picker and the share sheet.
- A new library needs a yes from me. Versions live only in `gradle/libs.versions.toml`.
- User-visible text goes in `strings.xml`.
- Never invent facts, official limits, reviews, tester feedback or Play Console answers. Say what you couldn't test.
- Never put keys, passwords, tester names or live IDs that I didn't give you in the repo.
- You may merge your own pull request into `main` when all of "Done means" is true. Never merge red, never force-push `main`, never merge someone else's work.
- Releases, signing, store forms, payments and accounts are mine.
- Never weaken a check, a test, lint or shrinking to get green. If a check is wrong, say why and fix the check in its own commit.

## Done means
The bar in `docs/EXPERIENCE.md` is met. Logic tests and CI are green, phone run included. `check_app.py <slug> --store` lists only what I have to supply. SPEC.md's status line is current, and the handover block is in the pull request.

## When you compact
Keep the slug, the failing test or error, and the open items in SPEC.md. Drop file listings and logs.
