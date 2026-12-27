#!/usr/bin/env python3
"""Builds the app's nature and place sounds from the original field recordings listed in SOURCES.md.

    python3 tools/nature_build.py ORIGINALS OUT [name ...]

ORIGINALS holds one file per name (birds.flac, falls.mp3 and so on). Each becomes a seamless 48 kHz stereo loop:
  1. the best stretch is cut out, and hum is notched;
  2. rumble a phone or earbud can only turn into mud is rolled off, with a gentle high-pass;
  3. sudden moments (a pop, a knock, a peak of thunder) are eased down by a slow look-ahead gain that both channels
     share, so nothing startles a sleeper, nothing pumps, and the stereo picture stays where it was;
  4. the end is crossfaded into the start at equal power;
  5. it is set to -26 LUFS (or lower where the peaks need the room) and encoded as Opus in WebM. 56 kbps measures the
     same as 96 for these, the stereo picture included; below 48 it narrows, so nothing goes under 56.
Needs numpy and ffmpeg.
"""
import os, re, subprocess, sys
import numpy as np

SR = 48000
TARGET = -26.0   # LUFS, as SoundLevels.TARGET_LUFS
CEILING = -3.0   # dB, the highest peak

# name: seconds to skip, seconds kept, high-pass Hz, dB over the running level before easing, kbps
RECIPES = {
    "birds": (4, 214, 90, 9, 64), "cafe": (2, 162, 70, 9, 56), "chimes": (4, 228, 90, 12, 56),
    "forest": (6, 188, 90, 8, 64), "frogs": (4, 188, 80, 9, 56), "leaves": (4, 188, 60, 8, 56),
    "river": (4, 158, 50, 8, 56), "storm": (20, 248, 40, 8, 56), "tent": (6, 158, 60, 8, 56),
    "waves": (6, 218, 40, 9, 56), "falls": (6, 158, 45, 8, 56), "fire": (2, 140, 50, 13, 64),
    "nightstorm": (60, 248, 40, 8, 56), "stream": (4, 158, 60, 8, 56), "train": (4, 184, 48, 8, 56),
    "umbrella": (2, 125, 60, 8, 56), "wind": (4, 185, 50, 8, 64),
}
NOTCH = {"tent": (120, 6)}   # hum and how many harmonics


def read(path, start, secs):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-ss", str(start), "-t", str(secs), "-i", path, "-f", "f32le", "-ac", "2",
                          "-af", f"aresample={SR}:resampler=soxr:precision=28" if SOXR else f"aresample={SR}", "-"], capture_output=True, check=True).stdout
    return np.frombuffer(raw, np.float32).reshape(-1, 2).astype(np.float64)


SOXR = "enable-libsoxr" in subprocess.run(["ffmpeg", "-version"], capture_output=True, text=True).stdout


def shape(x, hp, notch):
    """High-pass (24 dB an octave) and hum notches, without moving anything in time."""
    f = np.fft.rfftfreq(len(x), 1 / SR)
    g = 1 / np.sqrt(1 + (hp / np.maximum(f, 1e-3)) ** 8)
    if notch:
        for k in range(1, notch[1] + 1):
            g *= 1 - 0.98 * np.exp(-0.5 * ((f - notch[0] * k) / 1.2) ** 2)
    return np.fft.irfft(np.fft.rfft(x, axis=0) * g[:, None], n=len(x), axis=0)


def smooth(v, n):
    """Circular moving average, twice, so the gain has no corners and still matches across the loop."""
    k = np.zeros(len(v)); k[:n] = 1 / n; k = np.roll(k, -(n // 2))
    K = np.fft.rfft(k)
    return np.fft.irfft(np.fft.rfft(v) * K * K, n=len(v))


def ease(x, over):
    """Turns down whatever stands more than [over] dB above the running level, starting just before it arrives."""
    hop = SR // 200                                             # 5 ms
    n = len(x) // hop
    p = (x[: n * hop] ** 2).reshape(n, hop, 2).mean((1, 2)) + 1e-12
    pk = np.abs(x[: n * hop]).reshape(n, hop * 2).max(1) + 1e-9
    level = 10 * np.log10(smooth(np.minimum(p, np.percentile(p, 97)), 1200) + 1e-12)   # six seconds around
    loud = np.maximum(10 * np.log10(p) - level - over, 20 * np.log10(pk) - level - over - 9)
    cut = np.maximum(loud, 0) * 0.85
    ahead = np.max([np.roll(cut, -k) for k in range(0, 5)] + [np.roll(cut, k) * (1 - k / 40) for k in range(1, 40)], axis=0)
    slow = np.median(level) - level                              # even out long swings, by half and at most 6 dB
    g = -smooth(ahead, 3) + np.clip(slow * 0.5, -6, 6)
    pos = (np.arange(len(x)) + 0.5) / hop - 0.5
    return x * (10 ** (np.interp(pos, np.arange(n), g) / 20))[:, None], float(cut.max())


def loop(x, secs):
    n = int(secs * SR)
    a = np.linspace(0, np.pi / 2, n)[:, None]
    body = x[: len(x) - n].copy()
    body[:n] = body[:n] * np.sin(a) + x[len(x) - n:] * np.cos(a)
    return body


def lufs(path):
    out = subprocess.run(["ffmpeg", "-nostats", "-i", path, "-af", "ebur128=peak=true", "-f", "null", "-"], capture_output=True, text=True).stderr
    s = out[out.rindex("Summary"):]
    return float(re.search(r"I:\s+(-?[\d.]+)", s).group(1)), float(re.search(r"Peak:\s+(-?[\d.]+)", s).group(1))


def limit(x, ceiling):
    """A last, very short look-ahead limiter for the few samples still above the ceiling."""
    top = 10 ** (ceiling / 20)
    hop = 48
    n = len(x) // hop
    pk = np.abs(x[: n * hop]).reshape(n, hop * 2).max(1)
    need = np.minimum(1, top / np.maximum(pk, 1e-9))
    held = np.min([np.roll(need, k) for k in range(-4, 5)], axis=0)
    g = smooth(held, 3)
    pos = (np.arange(len(x)) + 0.5) / hop - 0.5
    return np.clip(x * np.interp(pos, np.arange(n), g)[:, None], -top, top)


def write(x, path):
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ar", str(SR), "-ac", "2", "-i", "-", "-c:a", "pcm_s24le", path],
                   input=x.astype(np.float32).tobytes(), check=True)


def build(name, src, out):
    start, secs, hp, over, kbps = RECIPES[name]
    path = next(os.path.join(src, name + e) for e in (".flac", ".mp3") if os.path.exists(os.path.join(src, name + e)))
    x = shape(read(path, start, secs), hp, NOTCH.get(name))
    x = loop(x, 8 if secs > 180 else 6)
    x, most = ease(x, over)
    wav = os.path.join(out, name + ".wav")
    x *= 0.25 / (np.abs(x).max() + 1e-9)
    write(x, wav)
    x *= 10 ** ((TARGET - lufs(wav)[0]) / 20)
    write(limit(x, CEILING), wav)
    webm = os.path.join(out, f"{name}.webm")
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", wav, "-map_metadata", "-1", "-c:a", "libopus", "-b:a", f"{kbps}k", "-vbr", "on",
                    "-compression_level", "10", "-frame_duration", "60", "-application", "audio", webm], check=True)
    i, p = lufs(webm)
    print(f"{name:11s} {len(x) / SR:5.0f} s  eased {most:4.1f} dB  {i:6.1f} LUFS  peak {p:5.1f}  {os.path.getsize(webm) / 1e6:5.2f} MB", flush=True)


if __name__ == "__main__":
    os.makedirs(sys.argv[2], exist_ok=True)
    for n in sys.argv[3:] or RECIPES:
        build(n, sys.argv[1], sys.argv[2])
