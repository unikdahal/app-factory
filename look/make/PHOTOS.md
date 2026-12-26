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

The Poly Haven and ambientCG files were taken from the mirror `github.com/zuujis-cc0`, because the build machines reach GitHub.

Order: `photos.py`, `sky.py`, `street.py` (light and shade with real rays), `bake.gd`, then import.
