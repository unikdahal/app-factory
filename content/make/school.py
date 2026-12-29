"""Chapter 2. Reads the script as the author wrote it (content/school_script.txt), adds what people do with their hands, where things stand
(school_stage.py) and how a match is played (school_matches.py), and writes content/school.json. Never change a word of the script here.
python3 content/make/school.py [list]"""
import json, pathlib, re, sys

HERE = pathlib.Path(__file__).resolve().parent
MOOD = {'calm': 0, 'happy': 1, 'sad': 2, 'surprised': 3, 'shouting': 4, 'angry': 5}
WHO = {'You': 'you', 'Bablu': 'bablu', 'Rafi': 'rafi', 'Neel': 'neel', 'Omi': 'omi', 'Tej': 'tej', 'Coach Rana': 'coach', 'Auntie Kanta': 'kanta', 'Asha': 'sister', 'Mother': 'mother',
       'Father': 'father', 'Uncle Das': 'uncle', 'Tara': 'girl', 'Chotu': 'small', 'The machine': 'machine'}
IF = {'if Bablu came along': 'took_bablu', 'if Rafi came along': '!took_bablu', 'if you told Tej about the shoe': 'told_shoe', 'if you wanted to ask him in summer': 'ask_das', 'if you wanted to give him time': '!ask_das',
      'if you told him behind the bakery': 'told_rana', 'if you ate the bread': '!told_rana', 'if you gave him the socks': 'gave_socks'}
PLACE = {'school bus': 'bus', 'the door with the sheet': 'door', 'school ground': 'school', 'the room with sixteen beds': 'dorm', 'corridor with the telephone': 'corridor', 'ground by the river': 'river',
         'yard behind the bakery': 'yard', 'your street': 'pitch', 'your roof': 'roof', "Uncle Das's shop": 'shop', 'Hill School ground': 'hill', "Coach Rana's kitchen": 'kitchen', "Neel's garden": 'garden'}
say = re.compile(r'^(%s) \((%s)\)(?: \[([^\]]+)\])?: (.*)$' % ('|'.join(WHO), '|'.join(MOOD)))


def read():
    L = (HERE.parent / 'school_script.txt').read_text().split('\n')
    scenes, matches, i, cur, m = {}, [], 0, None, None

    def scene(id_, where):
        nonlocal cur
        p, h = where.rsplit(', ', 1)
        cur = dict(place=PLACE[p], hour=h.split(' ')[0], lines=[])
        scenes[id_] = cur
        return cur
    into, opt = None, None
    talk_n = 0
    while i < len(L):
        l = L[i].strip()
        i += 1
        if not l:
            continue
        if l == 'The bus':
            scene('s_open', L[i])
            into, opt = cur['lines'], None
            i += 1
            continue
        k = re.match(r'^(\d+)\. (.+)$', l)
        if k and L[i].startswith('Against:'):
            m = dict(id='s' + k[1], name=k[2], calls=[])
            matches.append(m)
            while re.match(r'^(Against|Target|Where|You bat|Extra star|New|Question at the end): ', L[i]):
                a, b = L[i].split(': ', 1)
                m[a] = b
                i += 1
            continue
        if l in ('Before the match', 'After the win', 'After a defeat') or l.startswith('In the break'):
            scene(m['id'] + {'Before the match': '', 'After the win': '_won', 'After a defeat': '_lost'}.get(l, '_mid'), L[i])
            if l.startswith('In the break'):
                m['mid'] = int(re.search(r'\d+', l)[0])
            into, opt = cur['lines'], None
            i += 1
            continue
        if l.startswith('Talk: '):
            k = re.match(r'^Talk: (.+) \((.+?)(?:, (if .+))?\)$', l)
            talk_n += 1
            id_ = 't2_%s%s' % (m['id'][1:], '' if m['id'] + 'x' not in [t.get('m') for t in talks] else 'b')
            t = dict(id=id_, m=m['id'] + 'x', after=int(m['id'][1:]), who=WHO[k[2]], title=k[1])
            if k[3]:
                t['if'] = IF[k[3]]
            talks.append(t)
            scene(id_, L[i])
            into, opt = cur['lines'], None
            i += 1
            continue
        if l == 'Calls during the match':
            i += 1                                                       # the head of the table
            while L[i].startswith('|'):
                a, b, c = [x.strip() for x in L[i].strip('|').split('|')]
                m['calls'].append((a, b, c))
                i += 1
            continue
        if l == 'The end of the chapter':
            continue
        if l in ('The pencil', 'Thirty names') and L[i].count(',') == 1 and 'night' in L[i]:
            scene('s_end' if l == 'The pencil' else 's_end2', L[i])
            cur['title'] = l
            into, opt = cur['lines'], None
            i += 1
            continue
        if l == "Asha's diary":
            break
        if cur is None:
            continue
        if l.startswith('You choose: '):
            opt = dict(ask=l[12:], options=[])
            cur['lines'].append(opt)
            into = None
            continue
        if l.startswith('▸ '):
            into = []
            opt['options'].append(dict(say=l[2:], does={}, then=into))
            into_n = 0
            continue
        x = say.match(l)
        cond = None
        if x:
            q = [WHO[x[1]], MOOD[x[2]], x[4]]
            cond = x[3]
        else:
            y = re.match(r'^\[(if [^\]]+)\] (.*)$', l)
            if y:
                cond, l = y[1], y[2]
            q = dict(show='', text=l[10:]) if l.startswith('Close-up: ') else dict(note=l)
        if cond:
            if isinstance(q, list):
                q.append({'if': IF[cond]})
            else:
                q['if'] = IF[cond]
        # After the answers the talk goes on for everybody. Where that is, only a reader can tell: see AFTER in school_stage.py.
        key = (l if not x else x[4])
        if into is None:
            into = cur['lines']
        if opt is not None and into is not cur['lines'] and any(key.startswith(a) for a in AFTER):
            into, opt = cur['lines'], None
        into.append(q)
    # the pages of the diary, the shelf, and what one knows about people
    book, shelf, who, part = [], [], [], None
    alias = {'Thirty names': 'end'}
    names = {m['name']: m['id'] for m in matches}
    i -= 1
    while i < len(L):
        l = L[i].strip()
        i += 1
        if l in ("Asha's diary", 'Your shelf', 'What you know about people'):
            part = l
            continue
        if not l:
            continue
        if part == "Asha's diary":
            if l.startswith('Or, after the other choice: '):
                book[-1]['other'] = l[28:]
                continue
            a, b = l.split(': ', 1)
            book.append(dict(id=names.get(a, alias.get(a, a)), title=a, text=b))
        elif part == 'Your shelf' and l.startswith('| Match'):
            a, b, c = [x.strip() for x in l.strip('|').split('|')]
            shelf.append(dict(after=int(a.split()[1]), name=b, line=c))
        elif part == 'What you know about people':
            if l in WHO:
                who.append(dict(who=WHO[l], lines=[]))
            else:
                k = re.match(r'^(?:From the start|After match (\d+)): (.+)$', l)
                who[-1]['lines'].append([int(k[1] or 0), k[2]])
    return scenes, matches, book, shelf, who


talks = []
AFTER = []
if __name__ == '__main__':
    sys.path.insert(0, str(HERE))
    import school_stage as st
    AFTER = st.AFTER
    scenes, matches, book, shelf, who = read()
    if len(sys.argv) > 1 and sys.argv[1] == 'list':
        only = sys.argv[2:]
        def out(ls, d=0):
            for n, l in enumerate(ls):
                if isinstance(l, list):
                    print('  ' * d + f'{n} {l[0]}{l[1]} {l[2][:90]}', l[3] if len(l) > 3 else '')
                elif 'ask' in l:
                    print('  ' * d + f'{n} ASK {l["ask"][:80]}')
                    for o in l['options']:
                        print('  ' * d + f'   > {o["say"]}')
                        out(o['then'], d + 2)
                else:
                    print('  ' * d + f'{n}', json.dumps(l)[:140])
        for k, s in scenes.items():
            if not only or k in only:
                print('==', k, s['place'], s['hour'])
                out(s['lines'], 1)
        print(len(scenes), 'scenes', len(matches), 'matches', len(talks), 'talks', len(book), len(shelf), len(who))
    else:
        st.finish(scenes, matches, talks, book, shelf, who)
