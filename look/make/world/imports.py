"""Writes the import settings of the pictures made here: long pictures are arrays of three pieces, the pictures of rooms and things are
packed for the graphics chip and get smaller copies for the distance."""
import pathlib, re
B = pathlib.Path(__file__).resolve().parents[2] / 'baked'
far = (B / 'photos.webp.import').read_text()
for f in sorted(B.glob('far_*.webp')) + sorted(B.glob('ring_*.webp')):
    import cv2
    h, w = cv2.imread(str(f)).shape[:2]
    n = 3 if h / w > .18 * 3 / 3 and w == 4096 else 1 if w <= 2048 else 2 if w == 2048 else 3
    if w == 2048:
        n = 1
    t = far.replace('photos.webp', f.name)
    t = re.sub(r'slices/horizontal=\d+', 'slices/horizontal=1', t)
    t = re.sub(r'slices/vertical=\d+', f'slices/vertical={n}', t)
    t = re.sub(r'uid="[^"]*"\n', '', t)
    t = re.sub(r'path(\.\w+)?="res://\.godot[^\n]*\n', '', t)
    t = re.sub(r'dest_files=\[[^\]]*\]\n', '', t)
    i = f.with_name(f.name + '.import')
    if not i.exists() or f'slices/vertical={n}\n' not in i.read_text():
        i.write_text(t)
        print(f.name, w, h, n)
for f in sorted(B.glob('room_*.webp')):
    i = f.with_name(f.name + '.import')
    t = i.read_text() if i.exists() else (B / 'ground_school_far.png.import').read_text().replace('ground_school_far.png', f.name)
    if 'compress/mode=2' in t:
        continue
    t = re.sub(r'compress/mode=\d', 'compress/mode=2', t)
    t = t.replace('mipmaps/generate=false', 'mipmaps/generate=true').replace('"vram_texture": false', '"vram_texture": true')
    t = re.sub(r'uid="[^"]*"\n', '', t)
    t = re.sub(r'path(\.\w+)?="res://\.godot[^\n]*\n', '', t)
    t = re.sub(r'dest_files=\[[^\]]*\]\n', '', t)
    i.write_text(t)
    print(f.name)
