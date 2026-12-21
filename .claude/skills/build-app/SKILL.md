---
name: build-app
description: Build or change one app from its SPEC.md, logic first, then screens. Use for any feature work inside apps/<slug>.
argument-hint: "<slug>"
---
App: $ARGUMENTS. Read `apps/$0/SPEC.md` and that app's own files only.

1. If SPEC.md has a TODO, stop and ask me.
2. List the files you'll change, in five lines or fewer. For a new app, wait for my yes.
3. Write failing tests in `logic/` for each rule, including empty input, huge input, zero, wrong format, and a date in a leap year if dates matter.
4. Write the logic. Run `scripts/g.sh -PlogicOnly :apps:$0:logic:test` until it passes.
5. Replace the template screen. Requirements:
   - The main job works on first launch, in under 10 seconds, with no intro screens.
   - Something useful is saved, and can be shared or exported.
   - Every delete can be undone. Every empty state says what to do.
   - Text scales to 200%, touch targets are 48dp or larger, icons have descriptions, and it works in dark mode and landscape.
6. Give the app its own seed color, icon path and layout. It must not look like the template.
7. Commit on a branch named `app/$0`, open a pull request if I asked for one, and stop. CI builds it.
