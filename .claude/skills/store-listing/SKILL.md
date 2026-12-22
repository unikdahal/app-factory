---
name: store-listing
description: Write an app's Play Store texts, graphics and privacy page. Use before a closed test.
argument-hint: "<slug>"
disable-model-invocation: true
---
App: $ARGUMENTS. Read its SPEC.md, and steps 1 to 5 of `docs/PUBLISH.md`, which has the limits and sizes.

1. `title.txt`: 30 characters at most. The main search phrase, then the name if it fits. No "best", "free", "new", "#1", emoji or all caps.
2. `short_description.txt`: 80 at most. What it does and for whom.
3. `full_description.txt`: 1,200 to 2,000 characters. First two lines use the search phrases as a person would say them. Then what it does, what it doesn't do, and where the data stays. Write it from scratch, never from another app's text. No keyword lists, no quotes from users.
4. Pictures: write `icon.svg` and `feature.svg` in the images folder from the app's own color and icon path, then export with `rsvg-convert` to `icon.png` (512x512) and `featureGraphic.png` (1024x500). Remove the second one's transparency with `magick mogrify -alpha off`.
5. Screenshots come from CI. `git fetch origin shots/$0`, look at each picture, and change `shots.txt` until four to eight show the app at its best. Copy those into `images/phoneScreenshots/`, never the `check-` ones. Write alt text for each, and for the feature graphic.
6. Run `python3 scripts/make_privacy.py $0 <support email>`, read the page, and compare it line by line with what the app does.
7. Write `changelogs/default.txt`, 500 characters at most.
8. Run `python3 scripts/check_app.py $0 --store` and fix what it reports.
9. Fill in "Handover from the agent" from `docs/PUBLISH.md`. Suggest the age groups, and leave the decision to me.
