"""Copies the pictures of the people into the game, each no larger than the phone needs. You are seen from near, the others less."""
import cv2, glob, os, sys
src, to = sys.argv[1:3]
for m in glob.glob(src + '/*.man'):
    n = os.path.basename(m)[:-4]
    for part, own, other in (('skin_c', 1024, 768), ('cloth_c', 2048, 640), ('cloth_n', 1024, 384), ('eye_c', 256, 128)):
        im = cv2.imread(f'{src}/{n}_{part}.png', cv2.IMREAD_UNCHANGED); s = own if n == 'you' else other
        cv2.imwrite(f'{to}/{n}_{part}.png', cv2.resize(im, (s, s), interpolation=cv2.INTER_AREA) if s < im.shape[0] else im, [cv2.IMWRITE_PNG_COMPRESSION, 9])
cv2.imwrite(f'{to}/skin_n.png', cv2.resize(cv2.imread(f'{src}/you_skin_n.png'), (1024, 1024), interpolation=cv2.INTER_AREA))
