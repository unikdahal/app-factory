"""What one reads is also seen. Puts the things people hold, the things that stand beside them and the near pictures into content/street.json.
It may be run again and again: python3 content/make/shown.py"""
import json, os
F = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'street.json')
D = json.load(open(F)); S = D['scenes']


def all_lines(ls):
    for l in ls:
        yield l
        if isinstance(l, dict):
            for o in l.get('options', []): yield from all_lines(o['then'])


def words(l): return l[2] if isinstance(l, list) else l.get('note') or l.get('ask') or l.get('text') or ''


def at(scene, start, **k):
    """The line that begins like this gets these fields. None takes a field away."""
    hit = [l for l in all_lines(S[scene]['lines']) if words(l).startswith(start)]
    assert len(hit) == 1, (scene, start, len(hit))
    l = hit[0]
    if isinstance(l, list):
        d = l[3] if len(l) > 3 else {}
        d.update(k); d = {a: b for a, b in d.items() if b is not None}
        l[3:] = [d] if d else []
    else:
        l.update(k)
        for a in [a for a, b in l.items() if b is None]: del l[a]


def text(scene, start, new):
    for l in all_lines(S[scene]['lines']):
        if words(l).startswith(start):
            if isinstance(l, list): l[2] = new
            else: l['note' if 'note' in l else 'ask' if 'ask' in l else 'text'] = new


def before(scene, start, line):
    ls = S[scene]['lines']
    if any(words(l) == words(line) for l in ls): return
    i = next(i for i, l in enumerate(ls) if words(l).startswith(start)); ls.insert(i, line)


def ask(q, *opts): return dict(ask=q, options=[dict(say=o[0], does=o[1], then=list(o[2:])) for o in opts])


def scene(name, **k): S[name].update(k)


# ---- who holds what, and what stands there: [thing, along the house, away from it, height, turn, size]
at('intro', "It's... sort of a bat.", hold={'you': 'bat'})
at('e1', "He holds out his hand.", hold={'bablu': 'chalk'}, see='hands:bablu')
at('e1', "Now we're partners.", hold={'bablu': ''}, act='shake', acts={'you': 'shake'}, see='shake:bablu,you')
at('e1', "NEW KID IS GOING", acts={'you': ''})
scene('e1_won', holds={'you': 'bat'}, set=[['mat', -1.05, -3.35, 0.035, 0.12], ['mat', 2.45, -3.30, 0.035, -0.18], ['candle', -0.35, -2.95, 0, 0, 1.3]])
at('e1_won', "It's too hot", see='mat')
at('e1_won', "You did! How many?", act=None, hold={'sister': 'book'})
at('e1_won', "You touched your nose.", act=None)
scene('e2', set=[['empty_glass', 1.02, 0.98, 0.045, 0.0, 1.2]])
at('e2', "Behind him a glass", see='empty_glass', sound='tap')
at('e2', "The tea is very sweet.", hold={'you': 'tea'}, see='hands:you')
text('e2', "Did you see that?", "Did you see his hands? He counts those glasses. Every evening. He gives them NAMES.")
at('e2', "Did you see his hands?", hold={'you': ''})
scene('e3', holds={'sister': 'book'})
at('e3', "Mama says home", act=None)
at('e3', "She holds up the book.", see='hands:sister')
scene('e3_won', holds={'you': 'bat'})
at('e3_won', "He only looks at the bat.", see='hands:you')
at('e3_won', "I'm sorry. I should have asked.", act='bat')
at('e3_won', "He takes it.", hold={'father': 'bat', 'you': ''}, acts={'you': '', 'father': ''}, see='hands:father')
at('e3_won', "Somebody has put new tape", act=None)
at('e3_won', "It goes back in the trunk.", hold={'father': 'bat', 'you': ''})
at('e4', "He comes back with something", hold={'bablu': 'door'})
at('e4', "It weighs as much", hold={'bablu': '', 'you': 'door'}, see='hands:you')
at('e4_won', "My grandfather never threw", act=None, hold={'girl': 'paper'})
at('e4_won', "She's still holding out", see='hands:girl')
at('e4_won', "And the one next to him?", hold={'girl': '', 'you': 'paper'})
at('e5_won', "He says it as if", see='hands:coach')
scene('e6_won', holds={'rafi': 'stone'})
at('e6_won', "Everybody has gone in", see='hands:rafi', sound='ground')
scene('e7', dark=1, holds={'you': 'book'}, set=[['candle', 0.98, -2.10, 0, 0, 1.6], ['tea', 1.60, -2.55, 0.475, 0, 1.3]])
at('e7', "The power is gone", see='candle')
at('e7', "You start page forty", see='tea')
at('e7', "Only ten swings", hold={'you': 'broom'}, acts={'you': ''})
at('e7', "You're strangling it.", hold={'you': 'broom'}, acts={'you': ''})
at('e7', "With a broom?", act=None, hold={'father': 'broom', 'you': ''})
at('e7', "You swing. It makes", hold={'father': '', 'you': 'broom'}, see='hands:you', sound='air')
scene('e7_won', set=[['onions', 1.75, 0.55, 0, -0.2, 1.1]])
at('e7_won', "Look behind you.", see='onions')
at('e7_won', "Three bags of onions.", see='onions')
scene('e8', set=[['stove', 1.95, 0.85, 0, -0.15], ['pan', 1.95, 0.85, 0.795, 0.4]])
at('e8', "It has rained since", see='pan')
scene('e8_won', acts={'bablu': 'sit', 'you': 'sit'})
scene('e9_won', holds={'bablu': 'bowls'})
at('e9_won', "You hear him on the stairs", see='hands:bablu')
at('e9_won', "The second bowl is", hold={'bablu': 'bowl', 'you': 'bowl'}, see='hands:you')
at('e10', "I tried. Eleven times.", hold={'father': 'letters'})
at('e10', "He's holding them like", see='hands:father')
at('e10', "He starts to laugh", hold={'father': ''}, acts={'father': 'sit_wipe'})
at('e10', "Who did this tape?", hold={'father': ''})
scene('e10_won', holds={'mother': 'shirt_arm'})
at('e10_won', "Something white is lying", see='hands:mother')
at('e10_won', "I started the night", hold={'mother': ''})
at('e11', "His thumb is on", hold={'coach': 'letters'}, acts={'you': '', 'father': ''}, see='hands:coach')
at('e11', "What is everybody looking", hold={'coach': ''})
at('e11_mid', "Five minutes.", act=None, hold={'coach': 'sheet'})
at('e11_mid', "He's been on the same page", see='hands:coach')
scene('e11_won', set=[['open_letters', -0.50, 0.10, 1.172]])
at('e11_won', "The others have gone.", see='open_letters')
at('e11_won', "He's trying to fold", hold={'coach': 'sheet'}, see='hands:coach')
at('e11_won', "You take one side", hold={'coach': 'sheet', 'you': 'sheet'}, see='hands:coach')
at('e11_won', "This changes nothing", hold={'coach': 'letters', 'you': ''})
at('e12', "He looks at it. Then he shakes", acts={'rafi': 'shake', 'you': 'shake'}, see='shake:rafi,you', sound='gloves')
at('e12', "I'm at the other end", acts={'rafi': '', 'you': ''})
at('e12_mid', "Halfway. Your father comes", hold={'father': 'water'}, see='hands:father')
at('e12_mid', "Drink. And give me that", hold={'father': '', 'you': 'water'})
at('e12_won', "They're both standing there.", see='faces:bablu,rafi')
scene('end', extras=[['father', 0.0, -0.4, 'long', 3.14], ['coach', 0.5, -13.2, 'stand', 0.0]], holds={'father': 'bat'})
at('end', "They play until nobody", see='far')
at('end', "She has a candle", hold={'sister': 'candle_sheet'}, see='hands:sister')
at('end', "Are you asleep?", act=None)
scene('t_bablu', set=[['goat', 2.7, 2.25, 0, -1.57]])
at('t_bablu', "You asked CHOTU", see='goat')
at('t_golu', "Here. With a biscuit.", hold={'you': 'biscuit_tea'}, see='hands:you')
at('t_golu', "With a biscuit you get", act=None, hold={'you': '', 'sunny': 'biscuit_tea'})
at('t_golu', "He couldn't run", hold={'sunny': 'tea'})
at('t_golu', "I needed two years", hold={'sunny': 'empty_glass'})
at('t_golu', "He turns his empty glass", see='hands:sunny')
scene('t_mother', set=[['boxes', 1.45, 0.85, 0, -0.25]])
at('t_mother', "This one says", hold={'you': 'box'}, see='hands:you')
at('t_mother', "Something is rolling", see='hands:you', sound='ground')
at('t_mother', "I'm putting it back.", hold={'you': ''})
at('t_mother', "Don't push him.", hold={'you': '', 'mother': 'cable'})
scene('t_tara', set=[['hole', -1.86, 0.168, 0.74]])
at('t_tara', "See that hole?", see='hole')
at('t_tara', "She's picking old brick", see='hole', sound='ground')
scene('t_das', holds={'you': 'spoon_tea'}, set=[['sugar', -0.35, 1.02, 1.02]])
at('t_das', "He's wiping a glass", hold={'uncle': 'wiped_glass'}, see='hands:uncle')
scene('t_washing', set=[['sheet_blue', 2.15, -2.95, 0.05, 0.25]])
at('t_washing', "Drip. Drip.", act=None, hold={'sister': 'book'})
at('t_washing', "A wet sheet moves.", see='sheet_blue')
text('t_washing', "Look through this gap.", "Look through this gap. Tell me what's out there.")
scene('t_rafi', holds={'you': 'bat'})
at('t_rafi', "You hold out the bat.", hold={'you': '', 'rafi': 'bat'}, see='hands:rafi')
for l in all_lines(S['t_asha']['lines']):
    if isinstance(l, list) and len(l) > 3 and l[3].get('act') == 'book': del l[3:]
scene('t_asha', holds={'sister': 'book'})
at('t_asha', "She's drawing a very straight", see='hands:sister')
scene('t_father', set=[['stove', 1.35, 1.10, 0, -0.30], ['pan', 1.35, 1.10, 0.795, 0.5]])
at('t_father', "Your father is cooking.", see='pan')
at('t_father', "He's stirring very hard", see='pan')
scene('t_mother2', holds={'mother': 'sewing'})
at('t_mother2', "She smells of soap", see='hands:mother')
scene('t_imran', set=[['goat', 2.7, 1.75, 0, -1.57]])
at('t_imran', "Minister the goat walks", see='goat')
at('t_imran', "He peels an orange", hold={'boy': 'orange'}, see='hands:boy')
at('t_imran', "You laugh so hard", hold={'boy': '', 'you': 'orange'})
at('t_imran', "You eat the orange.", hold={'boy': '', 'you': 'orange'}, see='hands:you')
at('t_coach', "He turns the old ticket", hold={'coach': 'ticket'}, see='hands:coach')
scene('t_bag', set=[['bag', 0.72, -1.55, 0, 0.15]])
at('t_bag', "The bag is open", see='bag')
for a in ("I borrowed Uncle's", "Look at the stamp."): at('t_stamp', a, act=None)
scene('t_stamp', holds={'sister': 'lens'})
at('t_stamp', "Look at the stamp.", see='hands:sister')

# ---- a button is a thought, not the sentence that comes next
SAY = {('intro_won', "It could be worse."): 'Shrug', ('e1', "And if you shout wrong?"): 'Ask what can go wrong', ('e2', "You do know it."): "Don't believe him", ('e3', "Don't write it yet."): 'Better not',
       ('e3_won', "Is it yours, Papa? There's an M on it."): 'Ask about the M', ('e4', "Isn't there a smaller door?"): 'Look at your arms', ('e6', "Then stand a bit closer."): 'Answer him', ('e6_won', "I won't tell anybody."): 'Give him your word',
       ('e7_won', "How many did he buy?"): 'Ask about the onions', ('e8_won', "Maybe he was scared."): 'He got scared', ('e10', "Let me take them to him. He'll be there on Friday."): 'Offer to carry them', ('e11', "Do you want to sit down, sir?"): 'Offer him a seat',
       ('e11_won', "He's on our roof every night. Around nine. He pretends he's fixing something."): 'Tell him where Papa is', ('t_golu', "I'd have liked him."): 'Think of his grandpa', ('t_das', "You could still say something. To one of them."): "It's not too late",
       ('t_washing', "Next time I'll look up. Third sheet from the left?"): 'Promise to look up', ('t_coach', "He'd still open with you. If you asked."): 'Speak for Papa', ('t_coach', "Why did you keep the ticket?"): 'Ask about the ticket', ('t_stamp', "We'll ask him tomorrow."): 'Go to him',
       ('t_stamp', "Maybe he had a reason."): 'Wait with him', ('e4', "It's perfect."): 'Lift it anyway', ('e9_won', "Okay."): 'Take it', ('e3', "Write thirteen. Now."): 'Show off a little', ('intro_won', "Please don't."): 'Fight it', ('intro_lost', "Tuesday is fine."): 'Take the name',
       ('e10_won', "What's that?"): 'Peek', ('end', "I won't shout."): 'Promise', ('e12', "Then bowl properly."): 'Answer him', ('e5_won', "Are you R?"): 'Ask what you really want to know', ('t_rafi', "Ask him to come. Just once."): 'Think of his father'}
done = 0
for (sc_, first), new in SAY.items():
    for l in all_lines(S[sc_]['lines']):
        for o in l.get('options', []) if isinstance(l, dict) else []:
            t = o['then'][0] if o['then'] else None
            if isinstance(t, list) and t[0] == 'you' and t[2] == first: o['say'] = new; done += 1
assert done == len(SAY), (done, len(SAY))

# ---- something to decide in the two scenes that had nothing
before('e5', "Then what does he want today?", ask("The man looks straight at you.",
       ("Nod to him", {"coach": 1}, ["bablu", 3, "You NODDED? Nobody nods at him!"], ["bablu", 1, "Wait. He nodded back. Did he? He did."]),
       ("Look at your shoes", {"bablu": 1}, ["bablu", 0, "Good. Shoes are good. Everybody looks at shoes when he comes."])))
before('e8', "Uncle Das. What happened", ask("There's a plate in front of you.",
       ("Eat first", {"das": 1}, ["uncle", 1, "Good. Whoever eats can listen. That's an old rule. It's mine."]),
       ("Push it to Bablu", {"bablu": 1}, ["bablu", 4, "He's my best friend! I've always said it!"], ["uncle", 5, "I saw that."])))
# ---- after a defeat: up again, or a breath first
MINUTE = {'e1': ["bablu", 1, "Take two. I'll look the other way."], 'e2': ["sunny", 1, "Take ten. I'm still walking back to my mark."], 'e3': ["sister", 0, "I'll write: he's thinking."],
          'e4': ["girl", 1, "Sure. The door needs a break, too."], 'e5': ["bablu", 0, "One minute. Then you hit it, and he falls off that wall."], 'e6': ["neel", 0, "My trainer never gives me one. Take it."],
          'e7': ["girl", 0, "Close your eyes. Not too long, or you'll sleep."], 'e8': ["uncle", 0, "Wring out your socks. It helps. I don't know why."], 'e9': ["bablu", 5, "Fine. Sixty seconds. I'm counting. Not talking. Counting."],
          'e10': ["father", 1, "Good. I used to need three."], 'e11': ["coach", 0, "Breathe through the nose. That's all I know about life."], 'e12': ["rafi", 1, "Take it. I've got all evening."]}
for k, v in MINUTE.items():
    ls = S[k + '_lost']['lines']
    if not any(isinstance(l, dict) and 'ask' in l for l in ls): ls.append(ask("The sticks are standing again.", ("Again. Now.", {"stubborn": 1}), ("One minute", {"patient": 1}, v)))

json.dump(D, open(F, 'w'), ensure_ascii=False, indent=1)
print(sum(1 for s in S.values() for l in all_lines(s['lines']) if (l[3] if isinstance(l, list) and len(l) > 3 else l if isinstance(l, dict) else {}).get('see')), 'near pictures', len(S), 'scenes')
