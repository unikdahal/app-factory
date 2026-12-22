# App factory

One repo, many small Android apps. Kotlin, Jetpack Compose, AdMob. GitHub Actions does the Android builds.

## Map
- `apps/<slug>/SPEC.md`: what the app does. Read this first, and nothing else until you need it.
- `apps/<slug>/logic/`: plain Kotlin rules and their unit tests. No Android imports.
- `apps/<slug>/app/`: Compose screens and resources.
- `apps/<slug>/listing/en-US/`: store texts and pictures.
- `core/logic`, `core/ui`: shared saving, ad pacing, ads, consent, frame. Don't edit them while building an app.
- `docs/top-100/README.md`: the 100 apps and games in build order. Each one has its own file there. Read only the one you're building.
- `docs/PUBLISH.md`: everything needed to package and publish an app. Read it before any store, listing or release work.
- `docs/`: read other files there only when a skill or that guide points to them.
- `private/`: tester logs and my numbers. Git ignores it. The repo is public, so never copy anything from here into a tracked file.

## Commands
- Logic tests, no Android SDK needed: `scripts/g.sh -PlogicOnly :apps:<slug>:logic:test`
- New app: `scripts/new-app.sh <slug> <package> "<Name>"`
- Store checks: `python3 scripts/check_app.py <slug> --store`
- Always use `scripts/g.sh`, never `./gradlew`. It prints only the errors.
- Android builds run in CI. Don't install an SDK or an emulator here.

## Rules
- Work in one app folder at a time. Don't open other apps for examples; the template is the example.
- Every rule in SPEC.md gets a unit test in `logic/` before its screen exists.
- Build all four main screens and full features. Keep the main job one tap from launch.
- No accounts, no server, no analytics SDK, no new library without asking. Versions live only in `gradle/libs.versions.toml`.
- No permissions. Use the photo picker, the file picker and the share sheet. A new permission needs a yes from me and a read of `docs/POLICY.md`.
- User-visible text goes in `strings.xml`.
- Ads only through `BottomBanner` and `Ads.onTaskFinished`. Never call the ads SDK from an app.
- Never invent facts, sizes, tax rules or official limits. If SPEC.md has no source for a number, ask me.
- Never write reviews, tester feedback or Play Console answers as if they happened.

## Done means
Logic tests pass, CI is green, `check_app.py` passes, and SPEC.md's status line is updated.

## When you compact
Keep the slug, the failing test or error, and the open items in SPEC.md. Drop file listings and logs.
