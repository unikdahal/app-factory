"""Can the five contacts be told apart with closed eyes? Numbers for each: loudness, brightness, length. And: are all files whole?"""
import pathlib, subprocess, sys
import numpy as np
d = pathlib.Path(__file__).resolve().parent / "made"
SR = 44100


def read(f):
    n = int(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "stream=channels", "-of", "csv=p=0", str(f)], capture_output=True, check=True, text=True).stdout.strip())
    raw = subprocess.run(["ffmpeg", "-loglevel", "error", "-i", str(f), "-ar", str(SR), "-f", "s16le", "-"], capture_output=True, check=True).stdout
    x = np.frombuffer(raw, "<i2").reshape(-1, n) / 32768
    return np.repeat(x, 2, 1) if n == 1 else x


print("| Sound | Loudness | Brightness, Hz | Below 150 Hz | Length, ms |\n|---|---|---|---|---|")
for title, n in [("Perfect", "bat_perfect"), ("Good", "bat_good"), ("Edge", "bat_edge"), ("Block", "bat_block"), ("Missed: air", "air"), ("Missed: gloves", "gloves"), ("Out: stumps", "stumps")]:
    x = read(next(f for f in d.glob(n + "_1.*") if f.suffix != ".import"))[:, 0]
    p = np.abs(np.fft.rfft(x)) ** 2; f = np.fft.rfftfreq(len(x), 1 / SR)
    e = np.cumsum(x ** 2) / (x ** 2).sum()
    print(f"| {title} | {20*np.log10(np.sqrt((x[:int(.06*SR)]**2).mean())):.0f} dB | {(p*f).sum()/p.sum():.0f} | {100*p[f<150].sum()/p.sum():.0f}% | {1000*np.argmax(e>.95)/SR:.0f} |")
bad = 0
short, alike = {}, 0
for f in sorted(list(d.glob("*.wav")) + list(d.glob("*.ogg"))):
    x = read(f)
    peak = 20 * np.log10(np.abs(x).max())
    song = f.stem.startswith(("music_", "end_"))
    if not song and not (-3.6 if f.stem.startswith("whistle") else -2.2) < peak < .1:
        print("PEAK", f.name, round(peak, 1)); bad += 1
    if song or f.stem.rsplit("_", 1)[0] in ("cheer", "big_cheer", "ooh", "aww", "hey", "clap", "clap_big", "whistle", "beat") or f.stem == "evening":
        if np.abs(x[:, 0] - x[:, 1]).max() < .02:
            print("ONE POINT", f.name); bad += 1
    if f.stem.startswith("music_") and len(x) < 55 * SR:
        print("SHORT", f.name, round(len(x) / SR)); bad += 1
    if not song and f.stem not in ("evening", "night", "morning"):
        short.setdefault(f.stem.rsplit("_", 1)[0], []).append(x)
for n, all_ in short.items():
    if len(all_) != (6 if n.startswith("voice_") else 4):
        print("VERSIONS", n, len(all_)); bad += 1
    for i in range(1, len(all_)):
        m = min(len(all_[0]), len(all_[i]))
        if np.corrcoef(all_[0][:m, 0], all_[i][:m, 0])[0, 1] > .90:
            print("ALIKE", n, i + 1); bad += 1
    for i, x in enumerate(all_):
        top = np.abs(x).max(); one = x.mean(1)
        if np.sqrt((one ** 2).mean()) < .55 * np.sqrt((x ** 2).mean()):
            print("LOST ON ONE SPEAKER", n, i + 1); bad += 1
        if np.abs(x[0]).max() > .15 * top:
            print("CLICK", n, i + 1); bad += 1
        if n not in ("breath", "air", "page", "cloth", "hinge", "lift") and np.argmax(np.abs(x).max(1) > .05 * top) > .025 * SR:
            print("LATE", n, i + 1); bad += 1
print(len(short), "sounds in four versions,", len(list(d.glob("music_*"))), "songs, wrong:", bad)
sys.exit(bad > 0)
