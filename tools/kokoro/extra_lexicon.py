"""
Builds kokoro_extra.txt: pronunciations, in Kokoro's British phonemes, for every word in the app's text that Kokoro's
own lexicon (lexicon-gb-en.txt) doesn't have. Kokoro skips any word it can't find, so without this, "lived",
"makes", "Marcus" and "'tis" would simply go silent.

Sources, in order: hand-written names and old forms (names.txt), CMUdict (BSD licence), the lexicon's own base word
plus an ending (-s, -ed, -ing, ...), and last the g2p_en model (Apache 2.0) for anything left.

usage: extra_lexicon.py LEXICON RAW_DIR NAMES OUT [--check]
"""
import re, sys, os, unicodedata, collections

lex_path, raw_dir, names_path, out_path = sys.argv[1:5]
check = '--check' in sys.argv
US = '--us' in sys.argv

LEX = {}
for line in open(lex_path, encoding='utf-8'):
    w, ph = line.rstrip('\n').split(' ', 1)
    LEX[w] = ph

import cmudict
CMU = {}
for w, prons in cmudict.dict().items():
    CMU[w] = prons[0]

VOWELS = {'AA', 'AE', 'AH', 'AO', 'AW', 'AY', 'EH', 'ER', 'EY', 'IH', 'IY', 'OW', 'OY', 'UH', 'UW'}
CONS = {'B': 'b', 'CH': 'ʧ', 'D': 'd', 'DH': 'ð', 'F': 'f', 'G': 'ɡ', 'HH': 'h', 'JH': 'ʤ', 'K': 'k', 'L': 'l', 'M': 'm',
        'N': 'n', 'NG': 'ŋ', 'P': 'p', 'R': 'ɹ', 'S': 's', 'SH': 'ʃ', 'T': 't', 'TH': 'θ', 'V': 'v', 'W': 'w', 'Y': 'j',
        'Z': 'z', 'ZH': 'ʒ'}


US_VOWEL = {'AA': 'ɑ', 'AE': 'æ', 'AO': 'ɔ', 'AW': 'W', 'AY': 'I', 'EH': 'ɛ', 'EY': 'A', 'IH': 'ɪ', 'IY': 'i', 'OW': 'O',
            'OY': 'Y', 'UH': 'ʊ', 'UW': 'u'}


def vowel(v, stress, before_r):
    if US:
        if v == 'AH': return 'ʌ' if stress else 'ə'
        if v == 'ER': return 'ɜ ɹ' if stress else 'ə ɹ'
        return US_VOWEL[v]
    """One ARPAbet vowel in British (non-rhotic) form; before_r: an R follows that is not itself before a vowel."""
    if before_r:
        r = {'IH': 'ɪ ə', 'IY': 'ɪ ə', 'EH': 'ɛ ː', 'EY': 'ɛ ː', 'UH': 'ʊ ə', 'UW': 'ʊ ə', 'AA': 'ɑ ː', 'AO': 'ɔ ː',
             'OW': 'ɔ ː', 'AY': 'I ə', 'AW': 'W ə', 'AE': 'ɑ ː', 'AH': 'ʌ ɹ' if stress else 'ə ɹ', 'ER': 'ɜ ː' if stress else 'ə'}
        if v in r:
            return r[v]
    return {
        'AA': 'ɑ ː', 'AE': 'a', 'AH': 'ʌ' if stress else 'ə', 'AO': 'ɔ ː', 'AW': 'W', 'AY': 'I', 'EH': 'ɛ',
        'ER': 'ɜ ː' if stress else 'ə', 'EY': 'A', 'IH': 'ɪ', 'IY': 'i ː' if stress else 'i', 'OW': 'Q', 'OY': 'Y',
        'UH': 'ʊ', 'UW': 'u ː',
    }[v]


def after_is_vowel(p):
    return p is not None and p in VOWELS


def arpabet(seq, word=''):
    out = []
    # American AA is both the British "lot" vowel (ɒ, spelled o) and "father" (ɑː): use the spelling to choose.
    groups = re.findall(r'[aeiouy]+', word)
    nvow = sum(1 for q in seq if q.rstrip('012') in VOWELS)
    k = -1
    n = len(seq)
    i = 0
    while i < n:
        p = seq[i]
        base = p.rstrip('012')
        if base in VOWELS:
            k += 1
            lot = ('o' in groups[k]) if len(groups) == nvow else ('o' in word and 'a' not in word)
            st = p[-1] if p[-1] in '012' else '0'
            nxt = seq[i + 1].rstrip('012') if i + 1 < n else None
            after = seq[i + 2].rstrip('012') if i + 2 < n else None
            before_r = (not US) and nxt == 'R' and (after is None or after not in VOWELS)
            mark = {'1': 'ˈ ', '2': 'ˌ '}.get(st, '')
            if base == 'ER' and after_is_vowel(nxt) and not US:
                out.append(mark + ('ɜ ː ɹ' if st in '12' else 'ə ɹ'))
            elif base == 'AA' and not before_r and lot and not US:
                out.append(mark + 'ɒ')
            else:
                out.append(mark + vowel(base, st in '12', before_r))
            if before_r:
                i += 1  # the R is swallowed into the vowel, as in British speech
            i += 1
            continue
        out.append(CONS[base])
        i += 1
    return ' '.join(out)


VOICELESS = set('p t k f θ s ʃ ʧ'.split())
SIBILANT = set('s z ʃ ʒ ʧ ʤ'.split())


def last_sound(ph):
    toks = [t for t in ph.split() if t not in ('ˈ', 'ˌ', 'ː')]
    return toks[-1] if toks else ''


def morph(w):
    """A word made of a lexicon word plus a common ending."""
    def s_ending(stem_ph):
        l = last_sound(stem_ph)
        return stem_ph + (' ɪ z' if l in SIBILANT else ' s' if l in VOICELESS else ' z')

    def ed_ending(stem_ph):
        l = last_sound(stem_ph)
        return stem_ph + (' ɪ d' if l in ('t', 'd') else ' t' if l in VOICELESS else ' d')

    tries = []
    if w.endswith('ies') and len(w) > 4: tries.append((w[:-3] + 'y', s_ending))
    if w.endswith('es'): tries.append((w[:-2], s_ending))
    if w.endswith('s') and not w.endswith('ss'): tries.append((w[:-1], s_ending))
    if w.endswith('ied'): tries.append((w[:-3] + 'y', ed_ending))
    if w.endswith('ed'):
        tries += [(w[:-2], ed_ending), (w[:-1], ed_ending)]
        if len(w) > 4 and w[-3] == w[-4]: tries.append((w[:-3], ed_ending))
    if w.endswith('ing'):
        tries += [(w[:-3], lambda p: p + ' ɪ ŋ'), (w[:-3] + 'e', lambda p: p + ' ɪ ŋ')]
        if len(w) > 5 and w[-4] == w[-5]: tries.append((w[:-4], lambda p: p + ' ɪ ŋ'))
    if w.endswith('ly'): tries.append((w[:-2], lambda p: p + ' l i'))
    if w.endswith('ness'): tries.append((w[:-4], lambda p: p + ' n ə s'))
    if w.endswith('er'): tries.append((w[:-2], lambda p: p + ' ə'))
    if w.endswith('est'): tries.append((w[:-3], lambda p: p + ' ɪ s t'))
    for stem, f in tries:
        if stem in LEX:
            return f(LEX[stem])
    return None


def strip_accents(w):
    return ''.join(c for c in unicodedata.normalize('NFD', w) if unicodedata.category(c) != 'Mn')


NAMES = {}
for line in open(names_path, encoding='utf-8'):
    line = line.strip()
    if not line or line.startswith('#'): continue
    w, arp = line.split(None, 1)
    NAMES[w.lower()] = arpabet(arp.split(), w.lower()) if arp.split()[0].rstrip('012').isupper() and arp.split()[0].rstrip('012') in (VOWELS | set(CONS)) else arp

G2P = None


def neural(w):
    global G2P
    if G2P is None:
        from g2p_en import G2p
        G2P = G2p()
    return arpabet(G2P.predict(w), w)


def pron(w):
    """(phonemes, source)."""
    if w in NAMES: return NAMES[w], 'names'
    for v in (w, strip_accents(w)):
        if v in LEX: return LEX[v], 'lexicon'
    v = strip_accents(w)
    if v.endswith("'d") and v[:-2] + 'ed' in CMU: return arpabet(CMU[v[:-2] + 'ed'], v), 'cmu'
    if v.endswith("'st") and v[:-3] + 'est' in CMU: return arpabet(CMU[v[:-3] + 'est'], v), 'cmu'
    if v.endswith("'s"):
        p, src = pron(v[:-2])
        l = last_sound(p)
        return p + (' ɪ z' if l in SIBILANT else ' s' if l in VOICELESS else ' z'), src + "+'s"
    if v.endswith("s'"):
        return pron(v[:-1])
    if v in CMU: return arpabet(CMU[v], v), 'cmu'
    m = morph(v)
    if m: return m, 'morph'
    if v.replace("'", '') in CMU: return arpabet(CMU[v.replace("'", '')], v), 'cmu'
    return neural(v.replace("'", '')), 'g2p'


if check:
    # How closely the CMU conversion matches the lexicon, on words both have.
    same = total = 0
    diffs = []
    for w in list(LEX)[::40]:
        if w in CMU and w.isalpha():
            a = LEX[w].replace('ˌ ', '').replace('ˈ ', '').replace('ᵊ', 'ə')
            b = arpabet(CMU[w], w).replace('ˌ ', '').replace('ˈ ', '')
            total += 1
            if a == b: same += 1
            elif len(diffs) < 25: diffs.append(f'{w}: lex[{a}] cmu[{b}]')
    print(f'{same}/{total} identical once stress is ignored')
    print('\n'.join(diffs))
    sys.exit()

WORD = re.compile(r"[A-Za-zÀ-ÿĀ-žḀ-ỿ']+")
words = collections.Counter()
for f in sorted(os.listdir(raw_dir)):
    if not f.endswith('.txt'): continue
    text = open(os.path.join(raw_dir, f), encoding='utf-8').read().replace('’', "'").replace('‘', "'")
    for w in WORD.findall(text):
        w = w.strip("'").lower()
        if len(w) > 1 or w in ('a', 'i'):
            words[w] += 1

missing = [w for w in words if w not in LEX]
print('distinct words', len(words), 'not in the lexicon', len(missing))
src = collections.Counter()
lines = []
for w in sorted(missing):
    p, s = pron(w)
    src[s.split('+')[0]] += 1
    lines.append(f'{w} {p}')
open(out_path, 'w', encoding='utf-8').write('\n'.join(lines) + '\n')
print(src)
print('wrote', out_path, os.path.getsize(out_path), 'bytes')
