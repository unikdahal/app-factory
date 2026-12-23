# The family shop • second playtest

The first build moved between a pour, a coin, three activities, a choice, a result and a photo. The owner reported that it felt unplayable. This revision puts earning, spending, the customer and the house together.

* In Progress Knight, switching work changed what I could earn and buying shelter changed my training. Here the first few sales bring a choice between better pay, help and improvements at home. School shoes add ₹2 per sale. Medicine adds ₹4 per second.
* In Idle Startup Tycoon, the first purchase changed the building and let me put someone to work in it. Here a helper moves to the counter. Swipe up to serve a whole order or ask the helper with a tap. Matching earns a tip. Other sales always pay.
* The family has one setting around the house. A half-second camera move brings the room closer. The menu and stories use a short transition. Photos go straight into the album. The tea challenge and the three table games are optional. Winning doubles the next eight sales without a deadline.
* Prices allow an early purchase after three sales. The school goal uses available money. Later earnings goals keep counting through purchases. Rent, the cart and the new room still need money in hand. Paying the rent saves ₹4,000 later. A stall doubles sale value and helper pay.
* Six deterministic paths in tests/shop.gd finish in roughly 10 to 16 minutes at different sale rates. These include six seconds per story and 0.8 seconds per purchase. Whole-order gestures, game winnings and reading time change this. Only a player can judge the result. The simulated calendar runs for 900 foreground seconds per year and at 20 times normal calendar time while away. Completing a story chooses the next childhood age. Time alone never makes that choice.

## Original playtest notes

# The first home

A leaking roof gives the hand a job before the game asks for a word. The first coin goes into a tin. Later the same gesture takes money out, in front of a face. The last picture keeps the old room intact under the new one.

## Choices that stay visible

* At six, choose a family colour. The door, scarf, stripe on the stall, bedding and final light make the home recognisable. Eight cloths have different dot counts as well as colours.
* Each played age offers three visits. Counting fruit helps at market, filling orders adds family income after age six, and playing with Maya helps with the kite. A quiet year fills the remaining slots. Wrong answers and missed pours never take money away.
* Three cups put ₹60 in the tin. Choose school shoes or medicine for Raju. Each costs ₹50. You can change your mind before paying. Raju remembers either choice. Gentle stories softens the illness.
* A goat eats the rent paper. ₹30 paid without a receipt lowers Bir's later minimum by ₹40. Keeping the money preserves cash now. Bir remembers both paths. After three low offers he names his lowest price. The player confirms it.
* Finish a kite, pack fruit and tile the roof by hand. Pull the cart, buy the stall, then earn the last ₹150 for a bedroom. A shortfall always has a way out through selling tea.
* The camera holds the lamp in view on the way out to the valley and back. Pinch, slide or tap to visit again. Finish with a photo and a choice of where to spend the next few minutes.
* Five cups make a round. Different fill lines reward timing. An unaided score of 94% or higher earns a star. Guided pours still earn coins. The best round stays. Cushions, a radio and lights cost ₹80, ₹200 and ₹400, each appearing in its place at home. No streak, missed-day loss, countdown or purchase is needed.

## Pacing

The owner gave a specific example of fifteen minutes per year with the app open and twenty times normal time while away. That example sets the shop clock. The opening has six playable ages at 6, 8, 10, 12, 14 and 16. They advance only at a photo. The first fifteen minutes are a playtest target. You can move faster, especially with Quiet year. There is no forced wait. Adult life pacing still needs human timing and later content.

After buying the stall, 900 seconds in active gameplay earns ₹500. Menus and suspension pause the active clock. For each second away, the stall earns 20 game seconds toward a 365-day year. Away earnings carry fractions, never charge the player, ignore clock rollback and stop at ₹250 uncollected. At 20× that is just over nine days away. The earlier twelve-hour cap in the brief would imply a different rate. Calendar age, choices and photos stay still. The game queues at most three visitors.

### Tests and numbers

The rules suite plays 100 complete childhood paths. Eight use all three board games at every age, then repeat to check determinism. The rest use quiet years. The tests include low tea scores, both family decisions, rejected prices and successful offers up to ₹500. All reached a home with two rooms. End cash ranged from ₹4 to ₹160 before decorations. These are scripted paths, not an estimate of the average player.

Run `godot --headless --script tests/calendar.gd` to project a single stall over 180 days. Each session starts with a collection. The simulation counts the final return on day 181. It excludes manual sales, purchases, visitors, expenses and ageing. An income year in this table is one payment of ₹500.

| Schedule | Active days | Sessions per day | Minutes per active day | Income years | Away income | Total stall income |
|---|---:|---:|---:|---:|---:|---:|
| Light | 180 | 2 | 10 | 120 | ₹4,897 | ₹64,897 |
| Regular | 180 | 4 | 30 | 360 | ₹4,828 | ₹184,828 |
| Heavy | 180 | 6 | 90 | 1,080 | ₹4,623 | ₹544,623 |
| Regular with ten days away | 170 | 4 | 30 | 340 | ₹4,803 | ₹174,803 |

The regular schedule would pay for far more than the three home items available here. This build is for a first sitting. The figures cannot establish six months of variety, later trade balance or how fast a player buys the family dream. Those require the adult economy, story pool and real timings.

## Picture and sound

The base canvas is 360 points wide. The full portrait scene has room above and below its main action for short and tall phones. Original code draws the tiled roofs, woven borders, sky, clouds, river and buildings. The night uses indigo and warm brass. The family has separate face and body poses with moving arms. Tea, paper scraps, splashes and camera movement use scene time. A two-second slowdown reduces rain and flecks. Calm pictures removes major motion and flash effects.

The game uses original generated sounds. Sound, vibration, gentle stories, larger words, tap controls and calmer movement are separate choices. Large text grows up to 200% within a label's bounds. The label can shrink to fit. Noto Sans has a Devanagari fallback. Only English is written. The first commercial decisions, age rating and any services for younger players need separate review. This playtest has no ads, purchase prompts, account, analytics or notifications.
