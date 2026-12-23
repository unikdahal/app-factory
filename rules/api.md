# Opening chapter rules

Load `rules/life.gd` and create one instance per family. It extends RefCounted. Keep rendering, gestures, sound and network calls outside it. `s` is the versioned save dictionary. Currency is an integer number of rupees. Set `transient` for simulations before any other call.

| Method | Contract |
|---|---|
| `load_game()` | Merge a valid pending write or the latest readable copy into defaults. |
| `act(name, value=0)` | Return true and save if an action changed state. Unsupported or repeated actions can return false. |
| `tick(seconds)` | Supply foreground frame time in seconds while the game is active. Menus suspend this clock. |
| `away(unix_seconds)` | Advance the last seen timestamp monotonically. Offer capped stall profit and up to three visits. |
| `save_game()` | Flush to a pending file, rotate the previous three files, and report write errors via `failed`. |

Call `open_shop()` after `load_game()` for the current game. This migrates the previous save in memory. The first subsequent save persists it. The market uses `act("sell", product)`, `act("order")`, `act("upgrade", row)`, `act("game", index)`, `act("story")` and `act("leave")`. Sales update the wallet synchronously. The screen batches saves during holds and flushes at an order, purchase, story, pause or close. All prices and rates are in `rules/shop.gd`. A paid-off goal only opens the next choice when the player asks. Completed story beats archive the photo automatically.

### Original chapter input and output

The screen reads `s.step` and sends an action. Check the new step after each accepted action. The rules are synchronous. Screens do not need to subscribe to events.

* `pot` opens the cloth selection. `dye` takes a number from 0 through 7.
* The input layer writes `s.fill` as a fraction from 0 to 1 and sets `s.guided` for assisted cups. `cup` commits a pour. `tin` banks the pending coin exactly once.
* `time` takes a place from 0 through 2. `answer` takes the selected index. `quick` completes a task or fills the unchosen slots for a quiet year. The seeded board and progress are in `s.task`.
* `pick` takes option 0 or 1. `back` reverses the selection until `give`. `leaf` reveals the rent choice. `rent` resolves option 0 or 1.
* `part` must use the next index in the current repair. `pull` opens the negotiation. `bid` takes whole rupees and rejects an offer above cash or ₹500. After three low bids, accept only the exact floor.
* `next` takes a picture or advances from it. `room` spends ₹150 and starts the view. `photo` commits the last portrait. `earn` returns to the stall. `finish` returns from extra rounds. `wish` buys the next visible upgrade.
* `collect` banks away profit. `visitor` resolves one waiting visitor. The screen owns volume, touch preferences and the monotonic suspend timestamp.

Keep ordering of age, choice, colour and photo indices stable. Existing families contain those indices. Add default keys for additive schema changes. Provide a migration and a recovery test before changing existing meanings.
