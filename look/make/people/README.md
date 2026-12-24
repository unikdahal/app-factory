# How the people are made

Every person in the game is an invented adult or child of the story, always modelled dressed. Nobody is a copy of a real person.

1. `cast.py name` builds one person in Blender (as a Python library): body, painted skin, single hairs of the brows, strand hair, cloth that is really draped, shoes. About two minutes each.
2. `export.py` makes it light: fewer triangles, folds and shadows baked into pictures, 55 bones, six expressions. Result: `out/name.man` and seven pictures.
3. `collar.py` lays the collar on the neck. Then `lods.py` adds lighter versions for people far away, and `mend.py` takes small dark slits out of the cloth.
4. Copy the pictures to `look/people/`, then `godot --headless --path . -s look/make/people.gd -- <folder out>`.

Needs: `pip install bpy trimesh embreex scipy opencv-python meshoptimizer`, `gcc -O3 -shared -fPIC raster.c -o raster.so -lm`,
and copies of `makehumancommunity/mpfb2` (as a Blender extension) and `makehumancommunity/makehuman`. Set `PEOPLE_SRC` to the folder that holds both.

| Source | Used for | Licence |
|---|---|---|
| MakeHuman / MPFB2 assets | body shape, expressions, eyes | CC0 1.0 |
| Blender 5.3 (`bpy`) | cloth, light, mesh work. Not part of the game | GPL, tool only |
