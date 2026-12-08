"""Steady tones made in code: binaural beats and soft drones. freq.py <out.wav> <kind> <seconds>"""
import sys, numpy as np, wave
SR = 44100
rng = np.random.default_rng(3)
def pink(n):
    X = np.fft.rfft(rng.standard_normal((n, 2)), axis=0); f = np.fft.rfftfreq(n, 1 / SR); f[0] = 1
    X /= np.sqrt(f)[:, None]; X[f < 30] = 0; X[f > 2500] *= 0.3
    y = np.fft.irfft(X, n, axis=0); return y / np.abs(y).max()
def build(kind, secs):
    n = int(secs * SR); t = np.arange(n) / SR
    # make every frequency a whole number of cycles over the loop, so it repeats without a click
    fit = lambda f: round(f * secs) / secs
    swell = 0.85 + 0.15 * np.sin(2 * np.pi * fit(1 / 12) * t)
    if kind.startswith("binaural"):
        base, beat = {"binaural_delta": (110, 2.0), "binaural_theta": (150, 6.0), "binaural_alpha": (200, 10.0)}[kind]
        l = np.sin(2 * np.pi * fit(base) * t); r = np.sin(2 * np.pi * fit(base + beat) * t)
        tone = np.stack([l, r], 1) * 0.5
        bed = pink(n) * 0.06
        return (tone + bed) * swell[:, None]
    root = {"drone_432": 432 / 4, "drone_528": 528 / 4, "drone_om": 136.1}[kind]
    out = np.zeros((n, 2))
    for k, (mult, amp) in enumerate([(1, 1), (2, 0.5), (3, 0.28), (1.5, 0.3), (4, 0.12), (0.5, 0.35)]):
        for side, det in ((0, -0.3), (1, 0.3)):
            f = fit(root * mult + det)
            lfo = 0.7 + 0.3 * np.sin(2 * np.pi * fit(1 / (9 + 3 * k)) * t + k)
            out[:, side] += amp * lfo * np.sin(2 * np.pi * f * t)
    out = out / np.abs(out).max() * 0.6 + pink(n) * 0.03
    return out * swell[:, None]
if __name__ == "__main__":
    out, kind, secs = sys.argv[1], sys.argv[2], float(sys.argv[3])
    y = build(kind, secs); y /= np.abs(y).max() / 0.8
    with wave.open(out, "wb") as w:
        w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes((y * 32767).astype(np.int16).tobytes())
    print(out)
