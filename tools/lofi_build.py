"""Original lofi loops, made entirely in code (no samples, nothing to license).
lofi.py <out.wav> <preset> [bars]"""
import sys, numpy as np, wave
SR = 44100
rng = np.random.default_rng(7)

def midi(n): return 440.0 * 2 ** ((n - 69) / 12)

def ep_note(f, dur, vel=0.6, bright=1.0):
    """Electric-piano tone: two-operator FM with a decaying index, slight detune, soft attack."""
    n = int(dur * SR); t = np.arange(n) / SR
    env = np.exp(-t * 1.3) * (1 - np.exp(-t * 90))
    idx = bright * (1.1 * np.exp(-t * 5) + 0.18)
    out = np.zeros(n)
    for det in (-0.0018, 0.0018):
        ff = f * (1 + det)
        out += np.sin(2 * np.pi * ff * t + idx * np.sin(2 * np.pi * ff * t))
    out += 0.15 * np.sin(2 * np.pi * 2 * f * t) * np.exp(-t * 3)
    return out * env * vel * 0.5

def bell(f, dur, vel=0.4):
    n = int(dur * SR); t = np.arange(n) / SR
    env = np.exp(-t * 2.5) * (1 - np.exp(-t * 300))
    return vel * env * (np.sin(2*np.pi*f*t + 0.8*np.exp(-t*4)*np.sin(2*np.pi*3.5*f*t)) )

def bass(f, dur, vel=0.7):
    n = int(dur * SR); t = np.arange(n) / SR
    env = (1 - np.exp(-t * 60)) * np.exp(-t * 0.9)
    return vel * env * (np.sin(2*np.pi*f*t) + 0.2*np.sin(2*np.pi*2*f*t))

def kick():
    n = int(0.45 * SR); t = np.arange(n) / SR
    f = 48 + 70 * np.exp(-t * 28)
    ph = 2 * np.pi * np.cumsum(f) / SR
    return np.sin(ph) * np.exp(-t * 7) * 0.9

def lowpass(x, cutoff):
    a = np.exp(-2 * np.pi * cutoff / SR); y = np.empty_like(x); s = 0.0
    for i in range(len(x)):  # one-pole, run on short drum hits only
        s = (1 - a) * x[i] + a * s; y[i] = s
    return y

def snare():
    n = int(0.3 * SR); t = np.arange(n) / SR
    noise = rng.standard_normal(n)
    body = np.sin(2*np.pi*185*t) * np.exp(-t*25)
    return (lowpass(noise, 3500) * np.exp(-t * 14) * 0.5 + body * 0.35) * 0.7

def hat(open_=False):
    n = int((0.18 if open_ else 0.05) * SR); t = np.arange(n) / SR
    noise = rng.standard_normal(n); noise = noise - lowpass(noise, 6000)
    return noise * np.exp(-t * (18 if open_ else 70)) * 0.18

def fft_lowpass(x, cutoff):
    X = np.fft.rfft(x, axis=0); f = np.fft.rfftfreq(x.shape[0], 1 / SR)
    g = 1 / np.sqrt(1 + (f / cutoff) ** 4)
    return np.fft.irfft(X * g[:, None] if x.ndim > 1 else X * g, n=x.shape[0], axis=0)

def reverb(x, mix=0.25, decay=1.8):
    n = int(decay * SR); t = np.arange(n) / SR
    ir = rng.standard_normal((n, 2)) * np.exp(-t * 3.5 / decay)[:, None]
    ir = fft_lowpass(ir, 4000); ir /= np.abs(ir).sum(axis=0) ** 0.5 * 8
    L = x.shape[0]; N = L + n
    wet = np.fft.irfft(np.fft.rfft(x, N, axis=0) * np.fft.rfft(ir, N, axis=0), N, axis=0)
    # wrap the tail onto the start so the loop is seamless
    out = wet[:L].copy(); out[:n] += wet[L:L+n]
    return x * (1 - mix) + out * mix

PRESETS = {
    # name: bpm, swing, chords (lists of midi notes, one chord per bar), melody scale
    "window": dict(bpm=72, swing=0.58, cutoff=5200, chords=[[53,57,60,64,67],[52,55,59,62,65],[50,53,57,60,64],[48,52,55,59,62]]),   # Fmaj9 Em7 Dm9 Cmaj7
    "night":  dict(bpm=78, swing=0.6, cutoff=4200, chords=[[50,53,57,60,64],[55,59,62,65,69],[48,52,55,59,62],[45,48,52,55,59]]),    # Dm9 G9 Cmaj7 Am7
    "sunday": dict(bpm=84, swing=0.56, cutoff=6000, chords=[[51,55,58,62,65],[48,51,55,58,62],[44,48,51,55,58],[46,50,53,56,60]]),   # Ebmaj9 Cm9 Abmaj9 Bb7
}

def build(preset, bars=16):
    p = PRESETS[preset]; beat = 60 / p["bpm"]; bar = 4 * beat
    L = int(bars * bar * SR); buses = {k: np.zeros((L, 2)) for k in ('keys', 'bass', 'drums', 'mel')}
    def add(sig, at, pan=0.0, gain=1.0, bus='keys'):
        mix = buses[bus]
        i = int(at * SR) % L; sig = sig * gain
        st = np.stack([sig * (1 - max(0, pan)), sig * (1 + min(0, pan))], 1)
        end = min(L, i + len(sig)); mix[i:end] += st[:end - i]
        if i + len(sig) > L: mix[:i + len(sig) - L] += st[end - i:]   # wrap for a seamless loop
    K, S, H, HO = kick(), snare(), hat(), hat(True)
    scale = sorted({n % 12 for c in p["chords"] for n in c})
    for b in range(bars):
        t0 = b * bar; ch = p["chords"][b % len(p["chords"])]
        # chord: soft strum
        for k, n in enumerate(ch):
            add(ep_note(midi(n), bar * 1.1, 0.33), t0 + k * 0.018 + 0.01, pan=(k - 2) * 0.15)
        # a second, quieter stab on the "and" of 3 every other bar
        if b % 2 == 1:
            for k, n in enumerate(ch[1:4]): add(ep_note(midi(n + 12), beat * 1.2, 0.12, 0.7), t0 + 2.5 * beat + k * 0.012, pan=0.3)
        add(bass(midi(ch[0] - 12), bar * 0.9), t0, bus='bass')
        add(bass(midi(ch[0] - 12 + (7 if b % 2 else 0)), beat * 1.3, 0.45), t0 + 2.5 * beat, bus='bass')
        if b >= 1 or bars <= 4:
            for s in range(16):
                at = t0 + (s // 2) * beat / 2 + (s % 2) * beat / 4 * (2 * p["swing"]) / 1.0 * 1.0
                at = t0 + (s // 2) * (beat / 2) + ((s % 2) * (beat / 2) * p["swing"])
                if s in (0, 10) or (s == 7 and b % 2 == 1): add(K, at, gain=0.9, bus='drums')
                if s in (4, 12): add(S, at + 0.012, pan=0.05, gain=1.0, bus='drums')
                if s % 2 == 0: add(H, at, pan=-0.25, gain=0.35 + 0.25 * rng.random(), bus='drums')
                if s == 14 and b % 4 == 3: add(HO, at, pan=-0.25, bus='drums')
        # sparse melody from the chord's notes, an octave up
        if b % 4 in (1, 3):
            for k in range(3):
                n = ch[int(rng.integers(1, len(ch)))] + 12
                add(bell(midi(n), beat * 2, 0.10), t0 + (k * 1.25 + 0.5) * beat, pan=0.35, bus='mel')
    def norm(x, r):  # bring each bus to a target loudness (RMS), so the balance is set here and not by chance
        cur = np.sqrt((x ** 2).mean()) or 1.0
        return x * (r / cur)
    mix = norm(buses['keys'], 0.10) + norm(buses['bass'], 0.06) + norm(buses['drums'], 0.045) + norm(buses['mel'], 0.022)
    mix = reverb(mix, 0.28)
    # tape wobble: resample along a slowly wandering clock (whole cycles per loop, so it stays seamless)
    tt = np.arange(L) / SR; dur = L / SR
    wob = 0.0016 * np.sin(2 * np.pi * round(dur / 1.6) / dur * tt) + 0.0008 * np.sin(2 * np.pi * round(dur / 7) / dur * tt)
    src = np.arange(L) + np.cumsum(wob) * 0 + wob * SR * 0.4
    mix = np.stack([np.interp(src % L, np.arange(L), mix[:, c], period=L) for c in range(2)], 1)
    mix = fft_lowpass(mix, p["cutoff"])
    # vinyl: soft hiss and sparse crackle
    hiss = fft_lowpass(rng.standard_normal((L, 2)), 3000) * 0.006
    crack = np.zeros((L, 2)); idx = rng.integers(0, L, int(dur * 7))
    crack[idx] = rng.standard_normal((len(idx), 2)) * 0.35
    crack = fft_lowpass(crack, 2500)
    mix = mix + hiss + crack
    mix = np.tanh(mix * 1.6) / 1.6
    mix /= np.abs(mix).max() / 0.8
    return mix

if __name__ == "__main__":
    out, preset = sys.argv[1], sys.argv[2]; bars = int(sys.argv[3]) if len(sys.argv) > 3 else 16
    y = build(preset, bars)
    with wave.open(out, "wb") as w:
        w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((y * 32767).astype(np.int16).tobytes())
    print(out, round(len(y) / SR, 1), "s")
