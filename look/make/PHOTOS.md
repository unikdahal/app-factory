# Where the real surfaces come from

All of it is CC0 1.0: free for any use, no name has to be given. We name them anyway. The exact versions are pinned in `tools/versions.txt`.
None of it goes into the game as it is. The scripts here cut, turn, recolour and pack it.

| In the game | Made by | From |
|---|---|---|
| `look/baked/photos.webp`, `relief.webp`: walls, brick, wood, tin, cloth, earth | `look/make/photos.py` | Poly Haven textures `brick_wall_006`, `weathered_planks`, `red_oak_veneer`, `worn_corrugated_iron`, `green_metal_rust`, `rough_linen`, `withered_grass`, `coast_sand_01`, `dense_sand`, `grass_path_2`, `grey_plaster_02`, `worn_mossy_plasterwall`, `bark_willow_02`; ambientCG `PaintedPlaster013`, `PaintedPlaster015`, `Leaking001`, `003`, `004` |
| `look/baked/sky_*.webp` | `look/make/sky.py` | Poly Haven skies `kloofendal_48d_partly_cloudy_puresky`, `belfast_sunset_puresky`, `kloofendal_overcast_puresky` |
| `look/baked/leaves.webp`, `look/make/tree.npz` | `look/make/treework/` (prep, clus, trunk, atlas) | Poly Haven model `jacaranda_tree` |
| `look/people/*_skin_c.png`, `skin_n.png` | `look/make/people/photoskin.py`, `skinbump.py` | MakeHuman system skins |
| `look/people/hair_c.png`, `*_hair.res` | `look/make/people/newhair.py` | MakeHuman hair `short01`, `short02`, `short04`, `ponytail01` |


Chapter 2 is made the same way, with more of them:

| In the game | Made by | From |
|---|---|---|
| `look/baked/far_*.webp`, `ring_*.webp`: hills, forest, villages, pavilion, fences around the grounds | `look/make/world/far.py`, `ring.py`, `pack.py` (Blender, light followed with real rays) | Poly Haven models `island_tree_01`, `island_tree_02`, `tree_small_02`, `fir_sapling`, `rock_07`, `painted_wooden_bench`, `painted_wooden_table`, `plastic_monobloc_chair_01`, `wooden_crate_01`; textures `broken_wall`, `brick_wall_006`, `brown_planks_03`, `weathered_planks`, `grey_plaster_02`, `worn_corrugated_iron`, `aerial_grass_rock`, `aerial_rocks_02`, `withered_grass`; ambientCG `RoofingTiles003`, `012A`, `012B`, `013A`, `PaintedPlaster013`, `015` |
| `look/baked/turf*.webp`, `ground_*.png`: mown grass, hard earth, clay | `look/make/world/turf.py` | ambientCG `Grass004`, `Grass005`; Poly Haven ground textures |
| `look/baked/room_*.res`, `room_*.webp`: dormitory, corridor, kitchen, bus, the green door | `look/make/world/rooms.py`, `room.gd`, `again.py` | Poly Haven models `painted_wooden_chair_02`, `painted_wooden_stool`, `painted_wooden_cabinet`, `korean_public_payphone_01`, `vintage_electric_kettle`, `croissant`, `plastic_crate_02`; textures `rough_linen`, `red_oak_veneer`, `bark_willow_02`; ambientCG `PaintedWood009C` |
| `look/baked/room_{roller,machine,machine_cover,scooter,crate,balls}*` | `look/make/world/props.py` | modelled here, surfaces as above |
| `look/story/*.jpg` | `tools/pictures.gd what=stills`, `look/make/bruise.py` | the game itself |
| new people and the whites | `look/make/people/` | MakeHuman, as before |

The letters in the diary, on the sheet and on the scoreboard are Kalam and Caveat (both SIL Open Font License, texts in `look/font/`).

The Poly Haven and ambientCG files were taken from the mirror `github.com/zuujis-cc0`, because the build machines reach GitHub.

Order: `photos.py`, `sky.py`, `street.py` (light and shade with real rays), `bake.gd`, then import.
