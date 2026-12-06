# Grades every line in res/raw/quotes.txt by how well its attribution is backed, and writes docs/attribution-report.md.
#   text:      the line was found in a public-domain edition of the author's work (res/raw/context.txt)
#   work:      the byline names the work or the translation it comes from
#   noted:     reviewed by hand, with a note (res/raw/attribution.txt): doubtful, or a paraphrase
#   name only: only the author is named; still to be traced to a source
# Run from the repository root: python3 tools/attribution_report.py
import collections, os
R = 'app/src/main/res/raw/'
def key(t): return ''.join(c for c in t.lower() if c.isalnum())[:80]
ctx = {l.split('\t')[0] for l in open(R + 'context.txt', encoding='utf-8') if not l.startswith('#')}
notes = {}
for l in open(R + 'attribution.txt', encoding='utf-8'):
    if l.startswith('#') or not l.strip(): continue
    k, kind, _ = l.rstrip('\n').split('\t', 2)
    notes[k] = kind
grade = collections.Counter(); todo = collections.defaultdict(list)
for l in open(R + 'quotes.txt', encoding='utf-8'):
    if l.startswith('#') or not l.strip(): continue
    cat, text, author = l.rstrip('\n').split('|')[:3]
    k = key(text)
    if k in notes: grade['noted (' + notes[k] + ')'] += 1
    elif k in ctx: grade['text'] += 1
    elif ',' in author or '(tr.' in author: grade['work'] += 1
    else:
        grade['name only'] += 1
        todo[author or '(no author)'].append(text.replace('\\n', ' / '))
total = sum(grade.values())
out = ['# Attribution report', '',
       'Built by `tools/attribution_report.py` from the quote files. Run it again after changing them.', '',
       '| Grade | Lines | Share |', '|---|---:|---:|']
labels = {'text': 'Found in the source text', 'work': 'Work or translation named', 'name only': 'Author named only (to trace)'}
for g, n in sorted(grade.items(), key=lambda x: -x[1]):
    out.append(f'| {labels.get(g, "Reviewed: " + g[7:-1])} | {n:,} | {n * 100 / total:.1f}% |')
out += ['', f'{total:,} lines in all.', '',
        '## Still to trace, by author', '',
        'These lines name only an author. Each needs a work (book, letter, speech or interview, with a year) added to its byline, or, if no source turns up, a "doubtful" note in `res/raw/attribution.txt`. Authors with the most lines come first.', '']
for author, lines in sorted(todo.items(), key=lambda x: (-len(x[1]), x[0])):
    out.append(f'### {author} ({len(lines)})')
    out += [f'- {t[:140]}{"…" if len(t) > 140 else ""}' for t in lines]
    out.append('')
open('docs/attribution-report.md', 'w', encoding='utf-8').write('\n'.join(out))
print(dict(grade))
