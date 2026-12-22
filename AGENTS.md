# Android factory

Read CLAUDE.md, docs/top-100/README.md and only the current numbered design.
Use apps/_template and core/{logic,ui} as references. Read docs/POLICY.md before
permissions, ads or listing work. Read docs/PUBLISH.md before store texts,
pictures, forms or releases, do only the agent's part and fill in its handover block. Keep private data, identities and credentials out
of the public repo and PRs. Never invent evidence, feedback or test results.

## Build one app at a time
- Branch app/<slug> from main. Check name conflicts and run
  `scripts/new-app.sh <slug> <package> "<Name>"`. Complete SPEC.md with examples,
  sources, licences and decisions. Test immutable seeded Kotlin rules before UI.
- Run `scripts/g.sh -PlogicOnly :apps:<slug>:logic:test`. Always use scripts/g.sh.
  Use an existing SDK/emulator if available. Never install one.
- One Compose activity, sealed screens, saved stack and BackHandler. Build all
  four main screens and full features. Keep the main job one tap away. Use
  strings.xml, accessible layouts, dark mode, versioned JsonStore or SQLite,
  undo and per-move saves. Bound and cancel heavy work off the UI thread.
- Keep generic logic in its own app logic package until a second consumer needs
  it. Then move it and its tests to a plain Kotlin core module, register it in
  settings.gradle.kts and preserve existing behavior. Versions only in the catalog.
- No accounts, servers or analytics. Use test IDs and blank ad settings.
  AppFrame banners only where unobtrusive. Ads.onTaskFinished only after a
  visible result. Keep rewarded features available without payment or video.

## When to ask
Decide design, names, code and wording. Commit, push and open one draft PR for
the first version. Get CI green before adding full features in small commits.
Leave new libraries, permissions, services, paid data and monetization changes
for owner approval. Record reasons and recommendations under Owner decisions.
Only the owner merges, releases, manages signing, secrets, store and ad accounts,
live IDs, payments, terms, declarations, website and testers.

## Done
Cover the design or document owner decisions. Update SPEC.md status, remove
all placeholders, pass rule tests and final CI including lint and shrunk release.
Run `python3 scripts/check_app.py <slug>` and repeat with `--store` after listing
texts and art. Only phone captures, site URL and privacy page may remain.
Describe features, screens, decisions, checks, gaps, five phone trials and four
populated screenshot suggestions in the PR. Say if unseen running. Mark ready
after green CI. Never weaken checks, tests, lint or shrinking.
