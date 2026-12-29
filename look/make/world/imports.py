"""Writes the import settings of the pictures made here: long pictures are arrays of three pieces, those of rooms and things get smaller
copies for the distance.

The wide pictures and the rooms go into the app as photographs (WebP), not packed for the graphics chip. Packed, five grounds and five
rooms are 190 MB of download; as photographs they are 30. Only one place is in memory at a time, at most 120 MB of it."""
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
    t = t.replace('compress/mode=2', 'compress/mode=1').replace('compress/lossy_quality=0.7', 'compress/lossy_quality=0.9').replace('"vram_texture": true', '"vram_texture": false')
    t = re.sub(r'"imported_formats": \[[^\]]*\],\n', '', t)
    if f.name.startswith('far_'):                                # never smaller than it is
        t = t.replace('mipmaps/generate=true', 'mipmaps/generate=false')
    i = f.with_name(f.name + '.import')
    if not i.exists() or f'slices/vertical={n}\n' not in i.read_text() or 'compress/mode=1' not in i.read_text():
        i.write_text(t)
        print(f.name, w, h, n)
for f in sorted(B.glob('room_*.webp')):
    i = f.with_name(f.name + '.import')
    t = i.read_text() if i.exists() else (B / 'ground_school_far.png.import').read_text().replace('ground_school_far.png', f.name)
    mode = 2 if f.name.endswith('_own.webp') else 1
    if f'compress/mode={mode}' in t:
        continue
    t = re.sub(r'compress/mode=\d', f'compress/mode={mode}', t)
    t = re.sub(r'compress/lossy_quality=[\d.]+', 'compress/lossy_quality=0.9', t)
    t = t.replace('mipmaps/generate=false', 'mipmaps/generate=true')
    t = t.replace('"vram_texture": false', '"vram_texture": true') if mode == 2 else t.replace('"vram_texture": true', '"vram_texture": false')
    t = re.sub(r'"imported_formats": \[[^\]]*\],\n', '', t).replace('detect_3d/compress_to=1', 'detect_3d/compress_to=0') if mode == 1 else t
    t = re.sub(r'uid="[^"]*"\n', '', t)
    t = re.sub(r'path(\.\w+)?="res://\.godot[^\n]*\n', '', t)
    t = re.sub(r'dest_files=\[[^\]]*\]\n', '', t)
    i.write_text(t)
    print(f.name)
