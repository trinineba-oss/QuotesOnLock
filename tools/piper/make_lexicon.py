#!/usr/bin/env python3
"""
Builds the Piper voices' pronunciation list (lexicon-en.txt): "word || phonemes" for every word in the app's texts
plus a large general English word list, in the phonemes the voices were trained on (espeak-ng, voice "en").

The voice library on the phone (sherpa-onnx 2.x) has no espeak of its own: it looks each word up in this list and
skips words it can't find. espeak-ng is only run here, at build time.

Little words ("a", "the", "of") sound different alone than in a sentence ("ˈeɪ" vs "ɐ"), so words that occur often
in the texts take the form espeak gives them most often inside the app's own sentences; every other word is said
on its own.

Usage: make_lexicon.py RAW_DIR WORDLIST OUT   (WORDLIST: one word per line, or a cmudict.dict file)
"""
import collections
import re
import subprocess
import sys
import tempfile

raw_dir, wordlist, out = sys.argv[1:4]

WORD = re.compile(r"[a-zà-öø-ÿ]+(?:['-][a-zà-öø-ÿ]+)*'?|'[a-z]+")


def clean(text):
    t = text.replace("’", "'").replace("‘", "'").replace("“", '"').replace("”", '"')
    t = re.sub(r"\s*[—–]\s*", ", ", t)
    return t.lower()


def espeak(lines):
    """Phonemes for each line (one clause each), or None where espeak's output didn't line up."""
    res = []
    for i in range(0, len(lines), 2000):
        chunk = lines[i:i + 2000]
        with tempfile.NamedTemporaryFile("w", suffix=".txt", delete=False) as f:
            f.write("".join(l + ".\n" for l in chunk))
        got = subprocess.run(["espeak-ng", "-v", "en", "-q", "--ipa", "-f", f.name],
                             capture_output=True, text=True, check=True).stdout.splitlines()
        got = [g.strip() for g in got if g.strip()]
        if len(got) == len(chunk):
            res += got
        else:  # fall back to one call per line
            for l in chunk:
                r = subprocess.run(["espeak-ng", "-v", "en", "-q", "--ipa", l + "."],
                                   capture_output=True, text=True).stdout.split("\n")
                r = " ".join(x.strip() for x in r if x.strip())
                res.append(r or None)
    return res


# The app's texts, as clauses.
import glob
clauses, counts = [], collections.Counter()
for path in sorted(glob.glob(raw_dir + "/*.txt")):
    for line in open(path, encoding="utf-8"):
        for c in re.split(r"[.,;:!?()\[\]{}\"|…/]+", clean(line)):
            words = WORD.findall(c)
            if not words or re.search(r"\d", c):
                continue
            counts.update(words)
            if 2 <= len(words) <= 30:
                clauses.append(" ".join(words))

# Every word the voice should know.
vocab = set(counts)
for line in open(wordlist, encoding="utf-8", errors="ignore"):
    w = line.split()[0] if line.strip() else ""
    w = re.sub(r"\(\d+\)$", "", w).lower()
    if WORD.fullmatch(w):
        vocab.add(w)
vocab = sorted(vocab)

alone = dict(zip(vocab, espeak(vocab)))

# In-sentence forms of frequent words.
common = {w for w, n in counts.items() if n >= 40}
seen = collections.defaultdict(collections.Counter)
uniq = sorted(set(clauses))
for c, ph in zip(uniq, espeak(uniq)):
    if not ph:
        continue
    ws, ps = c.split(), ph.split()
    if len(ws) != len(ps):
        continue
    for w, p in zip(ws, ps):
        if w in common:
            seen[w][p] += 1

lex = {}
for w in vocab:
    p = alone.get(w)
    if w in seen and seen[w]:
        best, n = seen[w].most_common(1)[0]
        if n >= 10:
            p = best
    if p and " " not in p:
        lex[w] = p
    elif p:  # espeak split it (e.g. a hyphenated word): keep the parts as one entry
        lex[w] = p.replace(" ", "")

with open(out, "w", encoding="utf-8") as f:
    f.write("# Pronunciations for the Piper voices, made by tools/piper/make_lexicon.py with espeak-ng (voice en).\n")
    for w in sorted(lex):
        f.write(f"{w} || {lex[w]}\n")
print(f"{len(lex)} words; {len(common)} frequent; {len(seen)} with sentence forms", file=sys.stderr)
