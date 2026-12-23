"""Sets how the pictures of the people are packed: small on the phone, with smaller copies for far away."""
import glob, re, pathlib
def params(f):
    s=open(f).read(); n=f.endswith('_n.png.import'); hair='hair_c' in f or 'lash_c' in f
    s=re.sub(r"compress/mode=\d","compress/mode=2",s); s=re.sub(r"mipmaps/generate=\w+","mipmaps/generate=true",s); s=re.sub(r"detect_3d/compress_to=\d","detect_3d/compress_to=0",s)
    s=re.sub(r"compress/normal_map=\d","compress/normal_map=%d"%(1 if n else 2),s); s=re.sub(r"process/fix_alpha_border=\w+","process/fix_alpha_border=%s"%("true" if hair else "false"),s)
    s=re.sub(r"mipmaps/preserve_alpha_test_coverage=\w+","mipmaps/preserve_alpha_test_coverage=%s"%("true" if hair else "false"),s); s=re.sub(r"mipmaps/alpha_test_threshold=[\d.]+","mipmaps/alpha_test_threshold=0.38",s)
    open(f,'w').write(s)
for f in glob.glob(str(pathlib.Path(__file__).resolve().parents[2]/'people'/'*.png.import')):
    if not f.endswith('_face.png.import'): params(f)
