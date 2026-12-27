#!/usr/bin/env python3
"""Builds app/src/main/res/raw/readings.txt from tools/readings/<quote type>.txt, and shortens the quotes marked X.

In a source file, numbers count the quotes of that type in quotes.txt, from 0:
  R|writer|title|subtitle|tint   (writer left empty for a group of writers)
  P|a linking paragraph          S|a section's name
  Q12                            the quote, followed by its comment:
  C|the comment
  X12|first words|last words     cut the quote down to this stretch, word for word
Run with --todo to list the types still without a reading, --show TYPE to print one type's quotes.
"""
import glob, os, re, sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
RAW = os.path.join(ROOT, "app/src/main/res/raw/")
LONGEST = 300

def words(t): return "".join(c for c in t.replace("\\n", "\n").lower() if c.isalnum())
def h36(t):
    v = 0
    for c in words(t): v = (v * 31 + ord(c)) & 0xFFFFFFFF
    if v >= 1 << 31: v -= 1 << 32
    n, s = abs(v), ""
    while n: s = "0123456789abcdefghijklmnopqrstuvwxyz"[n % 36] + s; n //= 36
    return ("-" if v < 0 else "") + (s or "0")
def curly(t):
    t = re.sub(r'(^|[\s(—])"', r"\1“", t).replace('"', "”")
    return re.sub(r"(^|[\s(—“])'", r"\1‘", t).replace("'", "’")
def modern():
    src = open(os.path.join(ROOT, "app/src/main/java/com/trinineba/quotesonlock/Quote.kt")).read()
    block = src[src.index("val MODERN"):]; block = block[:block.index(")\n")]
    return [re.search(r"\b" + n + r'\(\s*"([^"]+)"', src).group(1) for n in re.findall(r"\b[A-Z][A-Z_]{2,}\b", block) if n != "MODERN"]

lines = open(RAW + "quotes.txt").read().split("\n")
at = {}
for i, l in enumerate(lines):
    if l and not l.startswith("#") and "|" in l: at.setdefault(l.split("|")[0], []).append(i)
text = lambda c, n: lines[at[c][n]].split("|")[1]
files = {os.path.basename(f)[:-4]: f for f in glob.glob(os.path.join(ROOT, "tools/readings/*.txt"))}

if "--todo" in sys.argv:
    left = [c for c in modern() if c not in files]
    print(len(left), "to do,", sum(len(at[c]) for c in left), "quotes:", " ".join(f"{c}:{len(at[c])}" for c in left)); sys.exit()
if "--show" in sys.argv:
    for c in sys.argv[sys.argv.index("--show") + 1:]:
        print("##", c, len(at[c])); last = ""
        for n in range(len(at[c])):
            p = lines[at[c][n]].split("|"); print(f"{n}{'!' + str(len(p[1])) if len(p[1]) > LONGEST else ''} {p[1]}" + (f" [{p[2]}]" if p[2] != last else "")); last = p[2]
    sys.exit()

moved, out, problems = {}, ["# Readings of one writer, written for the app. Built by tools/readings_build.py from tools/readings.",
    "# R|writer|title|subtitle|tint, S|section, P|linking paragraph, Q|exact quote text, C|comment on the quote above (also its \"About this line\" note)"], []
for c in sorted(files, key=lambda c: c):
    src = [l for l in open(files[c]).read().split("\n") if l.strip()]
    for l in src:                                   # cuts first
        m = re.match(r"X(\d+)\|(.+)\|(.+)$", l)
        if not m: continue
        n, a, b = int(m[1]), m[2], m[3]; old = text(c, n)
        if old.startswith(a) and old.endswith("…") and len(old) <= LONGEST: continue   # cut already
        if a not in old or b not in old[old.index(a):]: problems.append(f"{c} X{n}: not found"); continue
        s = old.index(a); new = old[s:old.index(b, s) + len(b)]
        if new[0].islower(): problems.append(f"{c} X{n}: starts in the middle of a sentence")
        if new[-1] not in ".?!”\"’'…)": new = new.rstrip(",;:- ") + "…"
        if new != old:
            p = lines[at[c][n]].split("|"); p[1] = new; lines[at[c][n]] = "|".join(p); moved[old] = new
    seen, prev = [], ""
    for l in src:
        k = l[0]
        if k == "Q":
            n = int(l[1:]); seen.append(n)
            if n >= len(at[c]): problems.append(f"{c} Q{n}: no such quote"); continue
            if len(text(c, n)) > LONGEST: problems.append(f"{c} Q{n}: still {len(text(c, n))} long")
            out.append("Q|" + text(c, n))
        elif k in "RSPC" and l[1] == "|":
            if k == "C" and prev != "Q": problems.append(f"{c}: comment without a quote: {l[:50]}")
            if k == "C" and len(l) < 90: problems.append(f"{c}: thin comment: {l}")
            if "—" in l or "–" in l: problems.append(f"{c}: dash: {l[:70]}")
            if k == "R": w = l.split("|"); out.append("|".join(w[:2] + [curly(x) for x in w[2:]]))   # the writer's name stays as the byline has it
            else: out.append(curly(l))
        elif k != "X": problems.append(f"{c}: {l[:60]}")
        if prev == "Q" and k != "C": problems.append(f"{c}: Q{seen[-1]} without a comment")
        if k != "X": prev = k
    missing = sorted(set(range(len(at[c]))) - set(seen)); twice = sorted({n for n in seen if seen.count(n) > 1})
    if missing or twice: problems.append(f"{c}: missing {missing} twice {twice}")
if problems: print("\n".join(problems)); sys.exit(1)

open(RAW + "quotes.txt", "w").write("\n".join(lines))
open(RAW + "readings.txt", "w").write("\n".join(out) + "\n")
if moved:                                           # everything that points at a shortened quote follows it
    keys = {h36(o): h36(n) for o, n in moved.items()}
    s = open(RAW + "similar.txt").read().split("\n")
    open(RAW + "similar.txt", "w").write("\n".join(l if l.startswith("#") else " ".join(keys.get(w, w) for w in l.split(" ")) for l in s))
    for f in ("essays", "dialogues", "themes", "comfort", "paths", "trails", "occasions"):
        t = u = open(RAW + f + ".txt").read()
        for o, n in moved.items(): u = u.replace(o, n)
        if u != t: open(RAW + f + ".txt", "w").write(u)
    for f in ("notes", "context", "attribution"):
        t = u = open(RAW + f + ".txt").read()
        for o, n in moved.items():
            if words(o)[:80] != words(n)[:80]: u = u.replace("\n" + words(o)[:80] + "\t", "\n" + words(n)[:80] + "\t")
        if u != t: open(RAW + f + ".txt", "w").write(u)
done = sum(len(at[c]) for c in files); print(f"{len(files)} readings, {done} quotes with comments, {len(moved)} shortened")
