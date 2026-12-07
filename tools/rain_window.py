"""Builds "Rain on the window" (res/raw/snd_rain.webm) entirely in code: no recording, nothing to license.

What you hear, from far to near:
  * the rain outside: a soft, grainy hiss heard through the glass (highs muffled by the pane);
  * drops striking the window: short bright ticks, most of them soft, a few heavy, spread across the pane,
    each ringing the same glass very faintly so they sound like one window;
  * a slow drip from the frame onto the sill, coming and going;
  * the room: a low, warm stillness under it all.
The rain swells and eases on slow cycles. Everything is built on a circle (noise is shaped with a circular FFT,
events wrap around the end), so the loop has no seam at all.

    python3 tools/rain_window.py out.wav [--seconds 180] [--seed 7]
then encode:  ffmpeg -i out.wav -c:a libopus -b:a 44k -vbr on -application audio snd_rain.webm
"""
import argparse

import numpy as np
from scipy.io import wavfile
from scipy.signal import butter, sosfilt

SR = 48000


def shaped_noise(rng, n, shape):
    """Circular coloured noise: white noise whose spectrum is multiplied by shape(freqs). Loops seamlessly."""
    spec = np.fft.rfft(rng.standard_normal(n))
    f = np.fft.rfftfreq(n, 1 / SR)
    out = np.fft.irfft(spec * shape(f), n)
    return out / np.sqrt(np.mean(out ** 2))


def periodic_curve(rng, n, cycles, depth):
    """A slow smooth curve that ends where it starts: a few sinusoids with whole numbers of cycles."""
    t = np.arange(n) / n
    c = np.zeros(n)
    for k, d in zip(cycles, depth):
        c += d * np.sin(2 * np.pi * k * t + rng.uniform(0, 2 * np.pi))
    return c


def add_wrapped(buf, start, sig):
    """Adds sig into buf at start, wrapping past the end (so events near the end spill into the start)."""
    n = len(buf)
    i = np.arange(len(sig)) + start
    np.add.at(buf, i % n, sig)


def pan(x, p):
    """Equal-power pan, p in [-1, 1]."""
    a = (p + 1) * np.pi / 4
    return x * np.cos(a), x * np.sin(a)


def bandpass(x, lo, hi, order=2):
    return sosfilt(butter(order, [lo, hi], btype="band", fs=SR, output="sos"), x)


def build(seconds, seed):
    rng = np.random.default_rng(seed)
    n = int(seconds * SR)
    t_norm = np.arange(n) / n
    L = np.zeros(n)
    R = np.zeros(n)

    # How hard it is raining, 0.55..1.25, on slow cycles (about 3 min, 1 min and 25 s here).
    k = max(1, round(seconds / 180))
    intensity = 0.9 + periodic_curve(rng, n, [k, 3 * k, 7 * k], [0.18, 0.1, 0.05])
    intensity = np.clip(intensity, 0.55, 1.25)

    # --- The rain outside, through the glass. Grainy: noise whose level flickers fast, like countless tiny hits.
    def outside(f):
        f = np.maximum(f, 1.0)
        pink = 1 / np.sqrt(f)
        hp = 1 / np.sqrt(1 + (180 / f) ** 4)            # nothing below the rain itself
        glass = 1 / np.sqrt(1 + (f / 4200) ** 3)        # the pane takes the edge off the highs
        presence = 1 + 0.8 * np.exp(-((np.log(f / 1800)) ** 2) / 0.6)  # the patter lives around 1-3 kHz
        return pink * hp * glass * presence * f ** 0.35

    flick_shape = lambda f: 1 / np.sqrt(1 + (f / 60) ** 2)
    shared = shaped_noise(rng, n, outside)
    for ch, out in ((0, L), (1, R)):
        own = shaped_noise(rng, n, outside)
        bed = 0.55 * shared + 0.835 * own                # partly shared, so it sits wide but not hollow
        flicker = 1 + 0.45 * shaped_noise(rng, n, flick_shape)
        out += 0.012 * bed * np.clip(flicker, 0.2, None) * intensity

    # --- Drops on the window.
    # The pane's own ring: a few low, heavily damped modes shared by every drop, so they belong to one window.
    modes = [(212, 0.020), (466, 0.014), (803, 0.010), (1290, 0.007), (1960, 0.005)]
    rate = 24.0  # drops a second at intensity 1
    expected = rate * seconds * float(np.mean(intensity))
    count = rng.poisson(expected)
    # Place drops by thinning: more where it rains harder.
    cand = rng.uniform(0, n, int(count * 1.4)).astype(int)
    keep = rng.uniform(0, 1.25, len(cand)) < intensity[cand]
    starts = np.sort(cand[keep])
    for s in starts:
        big = rng.random() < 0.08
        amp = np.exp(rng.normal(-1.0, 0.55)) * (1.8 if big else 1.0)
        amp = min(amp, 1.6)
        p = np.clip(rng.normal(0, 0.55), -0.95, 0.95)
        # the tick: a tiny burst of noise, bright for small drops, a little duller for big ones
        dur = rng.uniform(0.0015, 0.004) * (2.2 if big else 1.0)
        m = int(dur * SR) + 1
        tt = np.arange(m) / SR
        burst = rng.standard_normal(m) * np.exp(-tt / (dur / 4))
        fc = rng.uniform(1300, 4800) * (0.65 if big else 1.0)
        tick = bandpass(np.concatenate([burst, np.zeros(int(0.006 * SR))]), fc / 2.2, min(fc * 2.2, 15000))
        # the glass answering, very softly
        mm = int(0.05 * SR)
        tb = np.arange(mm) / SR
        body = np.zeros(mm)
        for f0, tau in modes:
            f = f0 * rng.uniform(0.97, 1.03)
            body += rng.uniform(0.2, 1.0) * np.sin(2 * np.pi * f * tb) * np.exp(-tb / (tau * 0.5))
        body *= 0.09 * (1.8 if big else 1.0)
        drop = np.zeros(max(len(tick), mm))
        drop[: len(tick)] += tick / (np.max(np.abs(tick)) + 1e-9)
        drop[:mm] += body
        # a heavy drop splashes: a short wet smear after the hit
        if big:
            sm = int(rng.uniform(0.02, 0.05) * SR)
            ts = np.arange(sm) / SR
            smear = bandpass(rng.standard_normal(sm), 900, 5000) * np.exp(-ts / (sm / SR / 4))
            smear *= 0.35 / (np.max(np.abs(smear)) + 1e-9)
            d2 = np.zeros(max(len(drop), sm + 40))
            d2[: len(drop)] += drop
            d2[40 : 40 + sm] += smear
            drop = d2
        l, r = pan(drop * amp * 0.30, p)
        add_wrapped(L, s, l)
        add_wrapped(R, s, r)

    # --- A drip from the frame onto the sill: a soft wet "plip", every couple of seconds, coming and going.
    drip_pan = 0.45
    drip_on = 0.5 + 0.5 * np.sin(2 * np.pi * (2 * k) * t_norm + rng.uniform(0, 2 * np.pi))  # in and out, ~90 s
    s = 0
    f_base = 1450.0
    while s < n:
        s += int(rng.uniform(1.4, 3.2) * SR)
        if s >= n:
            break
        g = drip_on[s] ** 2
        if g < 0.08:
            continue
        m = int(0.06 * SR)
        tt = np.arange(m) / SR
        f0 = f_base * rng.uniform(0.88, 1.12)
        freq = f0 * (1 + 2.5 * tt)                       # a water drop's ring rises in pitch as it dies
        phase = 2 * np.pi * np.cumsum(freq) / SR
        ring = np.sin(phase) * np.exp(-tt / 0.012)
        hit = bandpass(rng.standard_normal(m), 1500, 7000) * np.exp(-tt / 0.0015)
        plip = 0.55 * ring + 0.35 * hit / (np.max(np.abs(hit)) + 1e-9)
        plip *= 0.16 * g * rng.uniform(0.7, 1.1)
        l, r = pan(plip, drip_pan + rng.normal(0, 0.03))
        add_wrapped(L, s, l)
        add_wrapped(R, s, r)

    # --- The room: a warm, low stillness.
    room = lambda f: 1 / np.maximum(f, 20) / np.sqrt(1 + (f / 140) ** 4) / np.sqrt(1 + (30 / np.maximum(f, 1)) ** 4)
    rl = shaped_noise(rng, n, room)
    rr = 0.7 * rl + 0.714 * shaped_noise(rng, n, room)
    L += 0.0035 * rl
    R += 0.0035 * rr

    out = np.stack([L, R], axis=1)
    out *= 0.037 / np.sqrt(np.mean(out ** 2))        # about -24 LUFS, like the other sounds; the app evens them out
    return (np.tanh(out / 0.9) * 0.9).astype(np.float32)  # a soft guard so no heavy drop ever clips


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("out")
    ap.add_argument("--seconds", type=float, default=180)
    ap.add_argument("--seed", type=int, default=7)
    a = ap.parse_args()
    wavfile.write(a.out, SR, build(a.seconds, a.seed))
