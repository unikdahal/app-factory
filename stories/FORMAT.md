# Choices in the opening

`childhood.json` holds two choices in story order. The game reads prices, labels, outcomes, memories and the later cart price from this file. The first chapter still has custom scenes and a fixed order. The opening uses the exact rupee amounts from its story.

* Each entry has a permanent `id`, a played `age`, a `place`, a `cast` and a `strange` flag.
* `lines` and optional `gentle` point to English keys. Write action words in `text/en.json`.
* Keep the two `acts` in order. Their indices are saved. `do` names a rules action. `word` labels the button. `cost` is paid once on confirmation.
* An act's `then` names a result line and an outcome object. The object's `remember` points to the later quote. `photo` records the expected slot. The goat's outcomes set `cart_price`, which Bir uses eight story years later.
* Run `python3 tests/stories.py` for reference, length, price, cast and ending checks. Run `tools/test.sh` to play both branches in the rules as well.

A future story pool will need conditions, relative money, later steps, death fallbacks and checks across lives. This small format covers the first home only.
