"""Can the five contacts be told apart with closed eyes? Numbers for each: loudness, brightness, length."""
import pathlib, wave
import numpy as np
d = pathlib.Path(__file__).resolve().parent / "made"
print("| Sound | Loudness | Brightness, Hz | Below 150 Hz | Length, ms |\n|---|---|---|---|---|")
for title, n in [("Perfect", "bat_perfect"), ("Good", "bat_good_1"), ("Edge", "bat_edge"), ("Block", "bat_block"), ("Missed: air", "air"), ("Missed: gloves", "gloves"), ("Out: stumps", "stumps")]:
    w = wave.open(str(d / f"{n}.wav")); x = np.frombuffer(w.readframes(w.getnframes()), "<i2") / 32768; sr = w.getframerate()
    p = np.abs(np.fft.rfft(x)) ** 2; f = np.fft.rfftfreq(len(x), 1 / sr)
    e = np.cumsum(x ** 2) / (x ** 2).sum()
    print(f"| {title} | {20*np.log10(np.sqrt((x[:int(.06*sr)]**2).mean())):.0f} dB | {(p*f).sum()/p.sum():.0f} | {100*p[f<150].sum()/p.sum():.0f}% | {1000*np.argmax(e>.95)/sr:.0f} |")
