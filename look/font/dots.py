"""The dot of the small i and j stands higher, so that it is seen in small letters too: "Flick" read like "Fllck". Run once on the original font.
python3 look/font/dots.py (Khand is under the Open Font License without a reserved name, see OFL.txt)"""
import pathlib

from fontTools.ttLib import TTFont

F = pathlib.Path(__file__).parent / "khand-latin-700.ttf"
t = TTFont(F)
for ch in "ij":
    g = t["glyf"][t.getBestCmap()[ord(ch)]]
    for k, (x, y) in enumerate(g.coordinates):
        if y in (607, 764):
            g.coordinates[k] = (x, {607: 652, 764: 800}[y])
        elif y == 574:
            g.coordinates[k] = (x, 562)
    g.recalcBounds(t["glyf"])
    t["glyf"][t.getBestCmap()[ord(ch)]] = g
t.save(F)
