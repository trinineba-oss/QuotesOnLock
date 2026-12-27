#!/usr/bin/env python3
"""The sounds made or mastered rather than recorded for the app: singing bowls, brown noise, tones, lofi and the piano pieces.

    python3 tools/quiet_build.py bowl|brown|tones|lofi OUT
    python3 tools/quiet_build.py music OUT ORIGINALS      (bach.mp3, satie.mp3, nocturne.m4a, moonlight.ogg)

Everything is stereo and set to the loudness in SoundLevels without squeezing it. What must repeat without a gap (lofi
and tones) is Ogg Vorbis; the rest is Opus in WebM, which is smaller. Needs numpy and ffmpeg.
"""
import importlib.util, os, re, subprocess, sys
import numpy as np

SR = 48000
HERE = os.path.dirname(os.path.abspath(__file__))


def load(name):
    spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, name + ".py"))
    m = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(m)
    return m


def finish(x, path, q, sr=SR, target=-26.0, ceiling=-2.0):
    """Sets [x] to [target] LUFS, or as near as its peaks allow; [q] is the Vorbis quality for .ogg, or kbps for Opus."""
    x = x / (np.abs(x).max() + 1e-9) * 0.5
    raw = x.astype(np.float32).tobytes()
    pipe = ["ffmpeg", "-nostats", "-y", "-f", "f32le", "-ar", str(sr), "-ac", "2", "-i", "-"]
    out = subprocess.run(pipe + ["-af", "ebur128=peak=true", "-f", "null", "-"], input=raw, capture_output=True).stderr.decode()
    out = out[out.rindex("Summary"):]
    i = float(re.search(r"I:\s+(-?[\d.]+)", out).group(1)); p = float(re.search(r"Peak:\s+(-?[\d.]+)", out).group(1))
    gain = min(target - i, ceiling - p)
    codec = ["-c:a", "libvorbis", "-q:a", str(q)] if path.endswith(".ogg") else ["-c:a", "libopus", "-b:a", f"{q}k", "-compression_level", "10", "-frame_duration", "60"]
    subprocess.run(pipe + ["-v", "error", "-af", f"volume={gain}dB", "-map_metadata", "-1", *codec, path], input=raw, check=True)
    print(f"{os.path.basename(path):20s} {len(x) / sr:5.0f} s  {i + gain:6.1f} LUFS  peak {p + gain:5.1f}  {os.path.getsize(path) / 1e6:5.2f} MB", flush=True)


def wrap_reverb(x, rng, secs, mix, low=5000):
    """A quiet room with its tail wrapped onto the start, so a loop stays seamless."""
    n = int(secs * SR); t = np.arange(n) / SR
    ir = rng.standard_normal((n, 2)) * np.exp(-t * 6.9 / secs)[:, None]
    ir[: int(.012 * SR)] = 0
    f = np.fft.rfftfreq(n, 1 / SR)
    ir = np.fft.irfft(np.fft.rfft(ir, axis=0) * (1 / (1 + (f / low) ** 4) * (1 - np.exp(-(f / 150) ** 2)))[:, None], n, axis=0)
    ir /= np.sqrt((ir ** 2).sum(0))
    full = np.zeros((len(x), 2)); full[:n] = ir
    wet = np.fft.irfft(np.fft.rfft(x, axis=0) * np.fft.rfft(full, axis=0), len(x), axis=0)
    return x + wet * mix


# Partials of a hand-beaten bronze bowl: ratio to the lowest, level, seconds to fade by 60 dB (for a bowl near 200 Hz).
PARTIALS = [(1, 1.0, 34), (2.76, .34, 19), (5.2, .085, 9), (8.2, .03, 4.5), (11.7, .010, 2.2)]


def strike(f0, secs, force, pan, rng):
    """One soft mallet stroke. A bowl is never quite round, so every partial is a close pair that beats slowly."""
    n = int(secs * SR); t = np.arange(n) / SR
    out = np.zeros((n, 2))
    for k, (r, a, t60) in enumerate(PARTIALS):
        f = f0 * r * (1 + rng.uniform(-.002, .002))
        beat = rng.uniform(.18, .42) * (1 + .7 * k)
        fade = np.exp(-6.9 * t / (t60 * (200 / f0) ** .5))
        rise = 1 - np.exp(-t / (.030 / (1 + k * .8)))              # felt, not wood: no click
        amp = a * force ** (1 + .45 * k)                            # a harder stroke is a brighter one
        for d, side, share in ((-beat / 2, -.55, 1.0), (beat / 2, .55, .62)):
            ph = rng.uniform(0, 2 * np.pi)
            th = (np.clip(pan + side * (.5 + .1 * k), -1, 1) + 1) * np.pi / 4
            s = np.sin(2 * np.pi * (f + d) * t + ph) * fade * rise * amp * share
            out[:, 0] += s * np.cos(th); out[:, 1] += s * np.sin(th)
    m = int(.09 * SR)                                              # the breath of the mallet itself
    puff = np.cumsum(rng.standard_normal(m)); puff -= np.linspace(puff[0], puff[-1], m)
    out[:m] += (puff / np.abs(puff).max() * np.hanning(m) * .02 * force)[:, None]
    end = int(3 * SR); out[-end:] *= np.cos(np.linspace(0, np.pi / 2, end))[:, None]
    return out


def bowls(out):
    rng = np.random.default_rng(11)
    G, C, D, LOW = 196.0, 261.63, 293.66, 130.81
    # (seconds in, pitch, force, where it sits)
    score = [(1, C, .8, .15), (20, G, .85, -.25), (41, LOW, 1.0, 0), (63, D, .55, .35), (80, G, .75, -.25), (101, C, .7, .15),
             (120, LOW, .95, 0), (143, G, .7, -.25), (161, D, .5, .35), (178, C, .75, .15), (199, LOW, 1.0, 0), (221, G, .6, -.25)]
    L = 240 * SR; x = np.zeros((L, 2))
    for at, f, force, pan in score:
        s = strike(f, 46, force, pan, rng) * (f / 200) ** -.15
        i = (int(at * SR) + np.arange(len(s))) % L
        x[i] += s
    finish(wrap_reverb(x, rng, 4.5, .30), os.path.join(out, "bowl.webm"), 48, target=-27.0)
    ring = np.concatenate([strike(C, 9, .8, 0, np.random.default_rng(11)), np.zeros((SR // 2, 2))])
    n = int(5 * SR); ring[9 * SR - n: 9 * SR] *= np.cos(np.linspace(0, np.pi / 2, n))[:, None] ** 2
    ring = wrap_reverb(np.concatenate([ring, np.zeros((5 * SR, 2))]), np.random.default_rng(4), 3.5, .28)[: 9 * SR]
    ring[-SR:] *= np.cos(np.linspace(0, np.pi / 2, SR))[:, None]
    finish(ring, os.path.join(out, "snd_bowl_ring.ogg"), 3, target=RING)


RING = -25.4


def brown(out):
    rng = np.random.default_rng(5); n = 120 * SR
    f = np.fft.rfftfreq(n, 1 / SR); f[0] = 1
    g = 1 / f / (1 + (28 / f) ** 4) / np.sqrt(1 + (f / 9000) ** 4)
    a, b = (np.fft.rfft(rng.standard_normal(n)) * g for _ in range(2))
    share = np.clip((f - 60) / 200, 0, 1) * .75                     # the deep part in the middle, the air around you
    l, r = a + b * share, a - b * share
    x = np.stack([np.fft.irfft(l, n), np.fft.irfft(r, n)], 1)
    finish(x, os.path.join(out, "brown.webm"), 56, target=-28.0)


def tones(out):
    t = load("tones_build")
    for name, kind in (("delta", "binaural_delta"), ("theta", "binaural_theta"), ("alpha", "binaural_alpha"), ("hz432", "drone_432"), ("hz528", "drone_528"), ("om", "drone_om")):
        finish(t.build(kind, 36), os.path.join(out, f"{name}.ogg"), 0, sr=t.SR)


def lofi(out):
    for p in ("window", "night", "sunday"):
        m = load("lofi_build")
        x = m.build(p, 32)
        f = np.fft.rfftfreq(len(x), 1 / m.SR)
        side = np.fft.irfft(np.fft.rfft((x[:, 0] - x[:, 1]) / 2) * (1 + 1.6 / (1 + (220 / np.maximum(f, 1)) ** 4)), len(x))
        mid = x.mean(1)                                            # keys and room a little wider, the bass still in the middle
        finish(np.stack([mid + side, mid - side], 1), os.path.join(out, f"lofi_{p}.ogg"), 2, sr=m.SR)


def music(out, src):
    for name, f in (("bach", "bach.mp3"), ("satie", "satie.mp3"), ("nocturne", "nocturne.m4a"), ("moonlight", "moonlight.ogg")):
        p = os.path.join(src, f)
        if not os.path.exists(p):
            print("no", p); continue
        x = np.frombuffer(subprocess.run(["ffmpeg", "-v", "error", "-i", p, "-map", "0:a", "-f", "f32le", "-ac", "2", "-ar", str(SR), "-"], capture_output=True).stdout, np.float32).reshape(-1, 2).astype(np.float64)
        quiet = np.convolve((x ** 2).mean(1)[::480], np.ones(5) / 5, "same") > 10 ** (-60 / 10)
        a, b = np.flatnonzero(quiet)[[0, -1]] * 480
        x = x[max(0, a - SR // 4): b + SR * 2].copy()
        n = min(int(1.5 * SR), len(x)); x[-n:] *= np.cos(np.linspace(0, np.pi / 2, n))[:, None]
        x[: SR // 50] *= np.linspace(0, 1, SR // 50)[:, None]
        finish(np.concatenate([x, np.zeros((4 * SR, 2))]), os.path.join(out, f"{name}.webm"), 64, target=-25.0)


if __name__ == "__main__":
    what, out = sys.argv[1:3]
    os.makedirs(out, exist_ok=True)
    {"bowl": bowls, "brown": brown, "tones": tones, "lofi": lofi}[what](out) if what != "music" else music(out, sys.argv[3])
