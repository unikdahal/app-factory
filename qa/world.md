# Notes of World

Play reads this before each new item. Newest on top. Per item: done, what Play should know, what I need.

## 1 • First opening

- Trimmed unused rows from both scenery layers and clipped the geometry to match. Kept the near panoramas at 2048 pixels per slice, including the existing hand-cleared river. Limited room imports to 3072 pixels. Matched the indoor shadow texture format to the outdoor one, reused the five spectators' poses and reduced the radius of individual grass blades at low resolution.
- Raised detail in night shadows in the dorm and garden and softened the lamp on standing faces. The title draws the street and prepares small samples of other materials over the next frames. The tester copy reports first visible frame and additional preparation separately. The Android tour still times every stop from the scene request through the first draw, now with a build/draw breakdown.
- Both Android drivers completed all 12 stops in run 53093626147. One 64-bit phone dropped from 207 to 199 MB. The reported texture peak fell from 342 to 298 MB. SwiftShader opened every place in 2012 ms or less. On host, the street fell to 1800 ms and the dormitory to 1230 ms. School still took 3444 ms including 2481 ms for the first draw. The first visible title took 7564 ms on SwiftShader and 9144 ms on host, then 5288 and 3240 ms of preparation behind it.
- Second pass draws the real mesh formats on the same render target while the title is opaque. Leaving the title hides the samples immediately. The landscape strips decode together with the pitch maps. Waiting on a repeat of both drivers.
- Play can continue. No shared physics, sound or save changes. Phone readings requested. The cold software renderer spends substantial time compiling materials, so check total startup as well as transitions.

## Starting pictures • b905b0f

- Godot 4.8. All 64 rules passed. Sight passed for both friends in both chapters at the default headless size. That window reports **800 × 800**. With the same test at **360 × 800** logical pixels on a 720 × 1600 phone, Bablu's route has 44 hidden samples in eight street scenes and 33 at school (22 on the bus in s4_won, seven in s10_won, three in s12_won, one at the door).
- Full-size review of the 59 + 57 openings and extra close-ups, in order of visibility
    1. The bus loses both outer riders. The coach disappears behind Tej in s3_lost and behind the introductory banner in s_open. Wider groups, especially the shop, roof, door and hill, lose shoulders, arms and sometimes entire faces.
    2. Fingers pierce Asha's letter (t2_7), both friends' cards, the coach's book and seated legs. Shirt edges show spikes and pinholes. There are abrupt changes of colour on Tej and other wrists, elbows and necks.
    3. The old street has broad bare ground, flat window interiors and shop shelves, weak contact shadows, washed-out walls, a floating sheet and an unlit-looking roof. The same background repeats across the defeats. In the hills some houses appear to float. At night dorm beds disappear into shadow while foreground faces can be too bright.
- Android baseline in run 52612535247 across both graphics drivers. School up to 7299 ms, street 7660, dormitory 4265, river 2681. Textures up to 342 MB. One 64-bit install 207 MB.
- Play can continue. No request for collision, match, save or story changes.

## In Play's files
Path and reason, before the merge.
