"""Puts scenes that were written as plain text into content/street.json. One file may hold many scenes:

SCENE e1_won | place: the roof | time: dusk
NOTE: ...            Name (feeling) [only if: ...]: ...            SHOWS: ticket | ...
CHOICE: ...          and under it, indented:  > What the button says / remembers: Asha +1, a_word / the lines that follow

python3 content/make/lines.py scenes.txt      What people do and hold in a scene stands in STAGE below."""
import json, os, re, sys
F = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'street.json')
D = json.load(open(F)); S = D['scenes']
WHO = {v.lower(): k for k, v in D['people'].items()}
HEART = {'uncle': 'das', 'sister': 'asha', 'sunny': 'golu', 'girl': 'tara', 'small': 'chotu', 'boy': 'imran'}
MOOD = ['calm', 'happy', 'sad', 'surprised', 'shouting', 'angry']
THING = {'tickets': 'ticket'}
IF = {'you asked about the M': 'asked', 'you gave Father the bat': '!asked', 'Bablu came along': 'took_bablu', 'Rafi came along': 'took_rafi'}
SIT = dict(act='sit')
STAGE = {
    'e1_won': {"It's too hot": dict(see='mat'), "She opens a new page": dict(hold={'sister': 'book'}, see='hands:sister'), "Come here. M plus R": dict(act='bat')},
    'e5_won': {"You. Come here": dict(act='crossed'), "I'll be": dict(act='away'), "He says it as if": dict(acts={'coach': 'fist'}, see='hands:coach'),
               "I know what he's called": dict(act='away'), "I was, I think": dict(act='away')},
    'e8_won': {"Shoes off": dict(act='tea')},
    'e10': {"That morning": SIT, "He couldn't talk": SIT, "I wrote to Rana": dict(act='sit', hold={'father': 'letters'}), "Now that train": SIT, "That was quick": SIT,
            "He's holding the letters": dict(see='hands:father'), "He'll send you back": SIT, "You sound like": SIT, "Who did this tape": dict(act='bat', hold={'father': ''})},
    'e11_won': {"The others have gone": dict(see='open_letters'), "Who won": SIT, "I missed it": SIT, "He's trying to fold": dict(hold={'coach': 'sheet'}, see='hands:coach'),
                "You take one side": dict(hold={'coach': 'sheet', 'you': 'sheet'}, see='hands:coach'), "So. I said I'd ask": dict(act='crossed', hold={'coach': 'letters', 'you': ''}),
                "Down the street a window": dict(sound='hinge')},
}


def plain(t):
    for a, b in (('\u2019', "'"), ('\u2018', "'"), ('\u201c', '"'), ('\u201d', '"'), ('\u2026', '...')): t = t.replace(a, b)
    return re.sub(r'(\w) \.\.\.', r'\1...', t)


def one(t):
    t = t.strip()
    if t.startswith('NOTE:'): return dict(note=t[5:].strip())
    if t.startswith('SHOWS:'):
        a, b = t[6:].split('|', 1); a = a.strip(); return dict(show=THING.get(a, a), text=b.strip())
    m = re.match(r'([A-Z][A-Za-z ]+?) \((\w+)\)(?: \[only if: ([^\]]+)\])?: (.+)$', t); assert m, t
    l = [WHO[m[1].lower()], MOOD.index(m[2]), m[4]]
    if m[3]: l.append({'if': IF[m[3]]})
    return l


def remembers(t):
    out = {}
    for x in t.split(','):
        m = re.match(r'(.+?) ([+-]\d+)$', x.strip())
        if m: k = WHO[m[1].lower()]; out[HEART.get(k, k)] = int(m[2])
        else: out[x.strip()] = 1
    return out


def walk(ls):
    for l in ls:
        yield l
        if isinstance(l, dict):
            for o in l.get('options', []): yield from walk(o['then'])


def put(id_, lines):
    for start, k in STAGE.get(id_, {}).items():
        hit = [l for l in walk(lines) if (l[2] if isinstance(l, list) else l.get('note') or l.get('ask') or l.get('text')).startswith(start)]
        assert len(hit) == 1, (id_, start, len(hit))
        if isinstance(hit[0], list): hit[0][3:] = [dict(hit[0][3] if len(hit[0]) > 3 else {}, **k)]
        else: hit[0].update(k)
    S[id_]['lines'] = lines
    print(id_, len(list(walk(lines))), 'lines')


now, lines, ask = '', [], None
for raw in plain(open(sys.argv[1], encoding='utf-8').read()).split('\n') + ['SCENE']:
    t = raw.strip()
    if not t or t.startswith('MATCH'): continue
    if t.startswith('SCENE'):
        if now: put(now, lines)
        if t == 'SCENE': break
        now = re.sub(r'_before$', '', t.split('|')[0].split()[1]); assert now in S, now
        lines, ask = [], None
    elif t.startswith('CHOICE:'):
        ask = dict(ask=t[7:].strip(), options=[]); lines.append(ask)
    elif raw[0] == ' ' and ask is not None:
        if t.startswith('>'): ask['options'].append(dict(say=t[1:].strip(), does={}, then=[]))
        elif t.startswith('remembers:'): ask['options'][-1]['does'] = remembers(t[10:])
        else: ask['options'][-1]['then'].append(one(t))
    else:
        ask = None; lines.append(one(t))
json.dump(D, open(F, 'w'), ensure_ascii=False, indent=1)
