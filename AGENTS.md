# Android factory

`CLAUDE.md` has the rules for every coding agent, not only Claude. Read it first, then `docs/EXPERIENCE.md`, then the entry for the app you're building in `docs/PORTFOLIO.md` or `docs/top-100/`.

**Most important rule: the UI and UX must be the highest level possible.** It outranks speed and scope. A green build with an average interface is a failed build. The full rule is at the top of `CLAUDE.md`.

1. Branch `app/<slug>` from `main`. Search Play and the web for the name, then run `scripts/new-app.sh`.
2. Fill in `SPEC.md`: the whole experience, the rules with examples, the audience, the ads, where every asset comes from.
3. Write and test the rules in `logic/`, then build the screens.
4. Write `shots.txt`. Push, open a draft pull request, and get CI green.
5. Look at the pictures on the branch `shots/<slug>`. Improve the app and repeat until you'd be glad to pay for it.
6. Write the listing, copy the best four to eight pictures into it, and run `check_app.py <slug> --store`.
7. Put the handover block from `docs/PUBLISH.md` in the pull request, with `facts.md` from the phone run. Say what nobody has tested on a real phone. Mark it ready, and merge it once everything under "Done means" is true.

If you can't build Android on your machine, let CI do it. Don't install an SDK or an emulator just for this repo.
