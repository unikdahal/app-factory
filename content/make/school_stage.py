"""What stands beside the script of chapter 2: hands, places, close-ups, who is there, and how each match is played."""
import json, pathlib, re

HERE = pathlib.Path(__file__).resolve().parent
# After the second answer these are the first words that everybody hears again.
AFTER = ['Listen. I have sixteen beds', "He didn't say good morning", 'My name would look good', 'New ones, to the nets', '"16." And behind it', 'What if they find out', 'My father has the night shift',
         'And wait for it. In the morning', 'One tip. Learn', "Tomorrow at six. I'm not asking", 'Drink. Yours is the one without', "Your first line in the school", "Are you eating? I'm not worried", 'Strong wind up there. You two',
         "The sheet's on Thursday. There's one", "You know what's stupid", 'Look at me. Not at the ball', 'Thursday. Number 7.', "Eleven lines. He's never said", 'Nine pages. I can still hear', 'I tie it before every ball now',
         'Hard ground, new ball', 'You stood further back after that', "Second team. Three o'clock", 'Go home on Sunday', '"P.S. You don\'t have', 'Show me. Bat up.', "I'm afraid of telephones", "That story's theirs",
         "It's strange. If I'm good", "Three, sir? That's high up", 'In the first week I put your glass', "What do you say when there's a run", 'What does he write in there', 'In the garden something stands',
         'Thursday. "1. Neel"', "What do you do when you're afraid", 'Two pairs of socks!', "I've got nothing more to say", 'Number 2. Your name.', 'The next one who comes will ask', 'He gives you the pencil']

S = {}


def scene(id_, *notes, **more):
    """notes: (the first words of a line, what is added to it)"""
    S[id_] = (notes, more)


H = lambda **k: dict(hold=k)
VOICE = dict(voice=1)
HOME = dict(at='home')

scene('s_open', ("Don't look at me", dict(act='')), ("It's chalk, sir", dict(act='sit')), ("I've never been on this side", dict(act='sit_wave', hold=dict(bablu=''))), ("Rafi's on the wall", dict(act='sit')), ("Don't look back", dict(act='sit')), ("He's still running", dict(act='sit')),
      ('And which one am I', dict(act='sit')), ('On the roof, behind', dict(show='roofwave')), ('Listen. I have', dict(act='crossed')),
      acts=dict(you='sit', bablu='sit', rafi='sit'), holds=dict(bablu='pan'), music='hope')
scene('s1', ("That's the sheet", dict(act='point')), ("That's me. Hi.", H(omi='bottle')), ('And he has a very good rubber', {}), ('My name would look good', dict(act='crossed')), ('New ones, to the nets', H(coach='notebook')), ("Careful, that's Neel's", H(omi='', you='bottle')),
      late=['coach', 'omi'], music='tense', show_first='sheet16')
scene('s1_won', ('You wait. Good.', {}), ("I'm standing RIGHT here", dict(act='hips')), ("I'm not shouting for anybody", dict(act='crossed')), ('"16." And behind it', dict(show='page16')), ('Who left FOOTPRINTS', dict(act='hips')), ("That's Auntie Kanta", H(omi='crate')),
      holds=dict(coach='notebook'), late=['kanta', 'omi'], where='school_pav', music='warm')
scene('s1_lost', ('Take two.', H(omi='bottle')), holds=dict(coach='notebook'), music='soft')
scene('t2_1', ('He pulls the pan out', dict(hold=dict(bablu='pan'))), acts=dict(you='sit', bablu='sit'), music='soft')
scene('t2_1b', ('Something clicks', dict(hold=dict(rafi='torch'))), ('Here. Mathematics.', H(you='', rafi='book')), acts=dict(you='sit', rafi='sit'), music='soft')
scene('s2', ('Shoes! Show me!', dict(act='hips')), ("He throws you the ball", dict(hold=dict(you='redball'), see='hands:you', sound='gloves')), ("It's hard!", {}), ("I'm the captain. I'm standing", {}), ("I can't hear anything", dict(gear='you')), ('And wait for it. In the morning', dict(act='hips')),
      holds=dict(omi='helmet'), late=['omi'], kit='w', music='hope')
scene('s2_won', ('PENCIL BEAT INK', dict(act='cheer')), ('A white shirt with a 14', dict(show='shirt14')), ('On Saturday River', H(coach='notebook')), ('Water, towels', H(omi='crate')), ('How heavy can water BE', H(omi='', you='crate')), ('Thank you, sir.', H(omi='', you='crate')), ('And this one doesn', dict(act='hips')),
      kit='w', late=['kanta'], where='school_pav', music='hope')
scene('s2_lost', kit='w', music='soft')
scene('t2_2', ("You're standing there", {}), ('You pull. For a long time', dict(see='roller')), ('In front of the sticks', {}), set=[['roller', 1.35, -1.25, 0, 0.35]], music='soft')
scene('s3', ('Chicken pox', {}), ("It doesn't go well", {}), ('One ball. You never saw it', dict(show='zero')), ('Zero. On the way back', dict(hold=dict(you='bat'))), ('Drink. Yours is', H(omi='bottle')), ("There's no blue sheet up there", dict(show='kite')),
      kit='w', holds=dict(you='crate'), late=['omi'], where='school_pav', music='tense', zero=1)
scene('s3_won', ('From ZERO to NOT OUT', dict(act='cheer')), ('You saw it. The fast one', {}), ('You TOLD him?', dict(act='cheer')), ("Your first line in the school", dict(show='page0')), kit='w', late=['tej', 'neel'], music='warm')
scene('s3_lost', kit='w', music='soft')
scene('t2_3', ('HOW MANY? I', HOME), ('Hello, HOW MANY', HOME), ('Zero is round', dict(at='home', act='book')), ('And in the first innings', HOME), ("It's dry on the whole map", dict(at='home', act='hips')), ('Are you eating', dict(at='home', hold=dict(sister='', mother='receiver'))), ('Which beans', HOME), ('Hello. ... So.', dict(at='home', hold=dict(mother='', father='receiver'))), ('Then it comes fast', HOME),
      ('The sand has run through', dict(show='timer')), holds=dict(you='receiver'), alone=['you'], home=['sister', 'mother', 'father'], home_holds=dict(sister='receiver'), music='soft')
scene('s4', ('Omi and Fourteen', {}), ('Only one of you stays', {}), ("That's not how numbers work", H(omi='banana', you='banana')), ('Strong wind up there', H(coach='notebook')), late=['coach'], holds=dict(omi='banana'), kit='w', music='tense', show_first='sheet10')
scene('s4_mid', ('You push the ball', dict(show='run1')), ("You don't say anything", {}), ("He's one whole bat too late", dict(show='sticks')), ("You didn't call", {}), place='hill', kit='wk', music='sad', gone='omi')
scene('s4_won', ("It's fine. I'm used to sitting", dict(act='sit')), ('Who called', dict(act='crossed')), ('Nobody, sir. It was my run', dict(act='')), ("I DIDN'T CALL", dict(act='')), ('Thursday. One name in pencil', dict(show='sheet11')), acts=dict(you='sit', omi='sit', neel='sit'), late=['coach'], kit='w', music='sad')
scene('s4_lost', place='hill', kit='w', music='soft')
scene('t2_4', ('Is that a potato', {}), ('He breaks the potato', H(omi='potato', you='potato')), holds=dict(you='potato'), acts=dict(omi='sit'), music='soft')
scene('s5', ('Nine are out', {}), ('Me. I\'m left', {}), ("It's wood. You hold it", {}), ("Now the flat side is in front", dict(see='hands:seat15')), ("Look at me. Not at the ball", {}), holds=dict(bablu='bat', rafi='bat'), late=['bablu', 'rafi'], kit='w', where='school_pav', music='tense')
scene('s5_won', ("I didn't hit ONE ball", dict(act='cheer')), ('Zero, NOT OUT', dict(act='cheer')), ('Thursday. Number 7.', dict(show='sheet7')), kit='wk', late=['coach'], music='hope')
scene('s5_lost', kit='w', music='soft')
scene('t2_5', ("It's from RAFI", {}), ('Eleven lines. Four of them', dict(show='eleven')), ('"It\'s flat here', dict(at='wall')), ('"They have a team', dict(at='wall')), ('"My father watched', dict(at='wall')), ('"The lamp still works', dict(at='wall')), holds=dict(bablu='paper'), acts=dict(you='sit', bablu='sit'), home=['rafi'], far='wall', music='soft')
scene('t2_5b', ("It's from Bablu", {}), ('"Dear Tuesday', dict(at='shop')), ('"Every morning I run', dict(at='shop')), ('"I asked at your gate', dict(at='shop')), ('"So now I', dict(at='shop')), ("On page eight he's drawn", dict(show='busstop')), holds=dict(rafi='paper'), acts=dict(you='sit', rafi='sit'), home=['bablu'], far='shop', music='soft')
scene('s6', ("I'm still first. One moment", dict(act='tie', see='tie')), ('I tie it before every ball', dict(act='tie', see='tie')), ('Hard ground, new ball', dict(act='crossed')), kit='w', late=['coach'], music='tense')
scene('s6_mid', ('The shoe. The long run', dict(show='sky')), ('Yes. ... Now, yes', dict(act='ribs')), ('It doesn\'t hurt', dict(act='ribs')), ('It hurts. I want', dict(act='ribs')), kit='wk', music='sad')
scene('s6_won', ('Blue and green', dict(show='bruise')), ("Later everybody's asleep", dict(hold=dict(you='bat'))), ('You lift it, and you wait', dict(see='feet')), acts=dict(bablu='sit', rafi='sit'), music='sad')
scene('s6_lost', kit='w', music='soft')
scene('t2_6', ('These are my brother', dict(act='point')), ('He lifts one foot', {}), ('Here. Two pairs on top', H(you='socks')), ('That\'s so simple', H(you='', tej='socks')), kit='w', music='warm')
scene('s7', ('Your page in the school', dict(show='page301')), ('Thursday. Eleven names', dict(show='sheet_gone')), ("I'm back on it", {}), holds=dict(omi='bottle'), late=['coach'], kit='w', music='sad')
scene('s7_won', ('Nobody claps', dict(hold=dict(you='roll', omi='roll'))), ("You've got flour", dict(hold=dict(coach='roll'))), ('An old scooter', dict(see='scooter')), ('Say that again. Slowly', {}), set=[['scooter', 1.9, -1.4, 0, -0.5]], late=['coach'], music='soft')
scene('s7_lost', music='soft')
scene('t2_7', ("It's a letter from Asha", dict(hold=dict(you='paper'), see='hands:you')), ('"Nobody sends me numbers', dict(at='home', act='book', show='boxes')), ('"Nobody sends me', dict(at='home', act='book')), ('"One: write', dict(at='home', act='book')), ('"Four: be bad', dict(at='home', act='book')), ("\"I'm the official", dict(at='home', act='book')), ('"The girls with', dict(at='home', act='book')), ('Three small numbers', dict(show='boxes301')), ('"P.S.', dict(at='home', act='book')), acts=dict(you='sit'), alone=['you'], home=['sister'], music='soft')
scene('s8', ("Smell that!", dict(act='cheer')), ("YOU'RE LATE!", dict(act='cheer')), ("I've got your place now", dict(act='hips')), ('So. The star', dict(act='crossed')), ('Show me. Bat up.', dict(act='')), ('A tall one. In the ribs', dict(act='ribs')), late=['small', 'girl'], music='warm')
scene('s8_won', ('Arm up. Higher.', {}), ('Three C.', dict(act='book')), ("Three weeks. It", {}), ("I'm afraid of telephones", {}), ('He gets up and shows it', dict(acts=dict(father=''), see='feet:father')), acts=dict(father='sit'), late=['father'], music='soft')
scene('s8_lost', music='soft')
scene('t2_8', ('Sit. This is a new one', H(uncle='empty_glass')), ('You knew about', H(uncle='wiped_glass')), acts=dict(you='sit'), music='soft')
scene('s9', ('Look there, behind the line', dict(act='point')), ('One place, two names', H(coach='notebook')), ('I bowl, sir', H(omi='redball')), late=['omi', 'coach'], kit='w', set=[['roller', 1.7, -1.6, 0, 0.35]], music='hope')
scene('s9_won', ("Well. That's that", H(omi='crate')), ('Put it down', H(omi='', coach='notebook')), ('For two YEARS', {}), ('Number 3: your name', dict(show='sheet3')), kit='w', music='warm')
scene('s9_lost', kit='w', music='soft')
scene('t2_9', ("I don't need my three", {}), ('Somebody has put the egg timer', dict(show='timer2')), ('Hello. ... Happy birthday', HOME), ('Forty-eight? ... For what', HOME), ('On Saturdays, when you bat', HOME), ('Onions. They burned', HOME), ('In the first week', HOME), ('That was it, I think', HOME), ('A bit. Papa', H(you='receiver')), ('What did you cook', H(you='receiver')),
      home=['father'], home_holds=dict(father='receiver'), music='soft')
scene('s10', ("They still know me here", {}), ('Fourteen at three', H(coach='notebook')), kit='wk', late=['coach'], music='tense')
scene('s10_mid', ('You push the ball', dict(show='run2')), ('YES!', {}), ("He's already running", {}), ('The sticks are lying down', dict(show='sticks2')), kit='wk', music='hope')
scene('s10_won', ('I was IN! Every', dict(act='cheer')), ('A man in a gray jacket', dict(see='gray')), ('Gloves, pads, bottles', dict(hold=dict(you='gloves'))), extras_near=[['gray', 1.75, -3.2, 'book']], kit='w', late=['coach'], music='hope')
scene('s10_lost', kit='w', music='soft')
scene('t2_10', ('Sit. Not that one', {}), ('Because people change', dict(act='sit')), ("If you're sure", dict(act='sit')), ('And now you tell me', dict(act='sit')), ("You've had something", dict(act='sit')), ('... Eat your soup', dict(act='sit')), ("Nobody's ever taken", dict(act='sit')), acts=dict(you='sit'), music='soft')
scene('s11', ('My partner broke', {}), ('In the garden something', dict(see='machine_cover')), set=[['machine_cover', 1.35, -1.3, 0, 0.2]], music='tense')
scene('s11_won', ('The balls lie in', dict(see='balls')), ('We talked the whole time', dict(act='cheer')), ('You find the switch', dict(see='machine', sound='tap')), ('Thursday. "1. Neel"', dict(show='sheet2')), set=[['machine', 1.35, -1.3, 0, 0.2], ['balls', -0.2, 0.9, 0, 0]], kit='w', music='warm')
scene('s11_lost', set=[['machine', 0.95, -0.55, 0, 0.1]], kit='w', music='soft')
scene('t2_11', ('This time I put', H(neel='paper')), ('"Good." And at', dict(show='good')), holds=dict(neel='paper'), music='soft')
scene('s12', ('WE CAME ON THE', dict(act='cheer')), ('River School made 98', dict(show='board98')), ('Can you count', dict(act='crossed')), ('He nods back', dict(see='tie')), ("They're exactly where", dict(see='feet')), kit='wk', where='school_pav', late=['sister', 'tej', 'coach'], music='final')
scene('s12_mid', ('Yours. It has', {}), ('"14". And under it', dict(show='bottle14')), ('RAFI!', dict(act='cheer')), ('He holds them so', dict(hold=dict(father='gloves', you=''), see='hands:father')), holds=dict(omi='bottle', you='gloves'), acts=dict(), late=['rafi', 'bablu', 'father'], kit='wk', music='hope')
scene('s12_won', ('FIFTY! You', dict(act='cheer')), ('The man in the gray', dict(see='gray')), ('You hold it with both', dict(hold=dict(you='paper'), see='hands:you')), ('Number 2. Your name.', dict(show='sheet_ink')), ("Coach Rana has Thursday's", dict(hold=dict(coach='paper'))), extras_near=[['gray', 1.75, -3.2, 'book']], kit='wk', late=['tej', 'neel', 'coach'], music='final')
scene('s12_lost', kit='w', music='soft')
scene('t2_12', ('One step in front', dict(show='flat')), ('You leave that alone', dict(act='hips')), ('You take the left side', dict(see='roller')), set=[['roller', 1.35, -1.25, 0, 0.35]], music='soft')
scene('s_end', ("He sits down on", dict(acts=dict(coach='sit'))), ('He gives you the pencil', dict(hold=dict(coach='', you='pencil'), see='hands:you')), ("He's turning the pencil", dict(hold=dict(coach='pencil'))), set=[['roller', 0.62, -0.35, 0, 1.35]], order=['you', 'coach'], music='soft')
scene('s_end2', ("A letter's lying", {}), ('Thirty names. You look', dict(show='list30')), acts=dict(you='sit', bablu='sit', rafi='sit'), holds=dict(you='paper'), music='hope')

# ---- how each match is played. The numbers of the script (runs, balls, outs) come from there.
FACE = {('s1', 'At the start'): 0}
MATCH = {
    's1': dict(vs='omi', runs='p3', world='school', hour='morning', team='school', kit='', flight=1160, ease=1.25, hands=0.75, nasty=0.60, level=.12, kinds=[0, 1], goal=['fours', 1], coins=120, then=dict(who='p1', to=9, kinds=[0, 3]), **{'from': 5}),
    's2': dict(vs='neel', runs='p3', world='school', hour='morning', team='school', kit='wk', rule='dew', flight=1150, ease=1.08, hands=0.88, nasty=0.70, level=.14, kinds=[0, 1, 2], goal=['perfect', 2], coins=130, then=dict(who='p2', to=12, kinds=[0, 3]), **{'from': 7}),
    's3': dict(vs='tej', runs='neel', world='school', hour='day', team='river', kit='wk', prologue='zero', tell='shoe', flight=1090, ease=1.03, hands=0.92, nasty=0.75, level=.16, kinds=[0, 0, 4], goal=['fours', 2], coins=140, then=dict(who='p5', to=12, kinds=[1, 3]), **{'from': 7}),
    's4': dict(vs='p2', runs='omi', world='hill', hour='day', team='hill', kit='wk', wind=2.4, flight=1120, ease=1.00, hands=0.95, nasty=0.78, level=.17, kinds=[0, 1, 2], goal=['sixes', 2], coins=150, then=dict(who='p4', to=14, kinds=[2, 3]), **{'from': 9}),
    's5': dict(vs='p4', runs='seat15', world='school', hour='gold', team='station', kit='wk', call='you', flight=1130, ease=1.62, hands=0.42, nasty=0.40, level=.14, kinds=[0, 3], goal=['ones', 5], coins=170, then=dict(who='p1', to=12, kinds=[1, 3]), **{'from': 7}),
    's6': dict(vs='tej', runs='neel', world='river', hour='day', team='river', kit='wk', tell='shoe', short=.45, flight=1060, ease=0.98, hands=0.95, nasty=0.80, level=.19, kinds=[0, 5, 4], goal=['short4', 1], coins=180, then=dict(who='p5', to=14, kinds=[1, 3]), **{'from': 9}),
    's7': dict(vs='baker', runs='omi', world='yard', hour='day', team='', kit='', feet='go', short=.25, flight=1200, ease=1.00, hands=0.90, nasty=0.75, level=.16, kinds=[3, 0, 5], goal=['fours', 3], coins=180, then=dict(who='p4', to=12, kinds=[3, 6]), **{'from': 7}),
    's8': dict(vs='girl', runs='bablu', world='street', hour='day', team='', kit='', feet='hold', short=.50, rule='roof', flight=1120, ease=0.98, hands=0.95, nasty=0.80, level=.19, kinds=[5, 1, 2], goal=['short', 2], coins=190, guest='father', then=dict(who='small', to=12, kinds=[3, 5]), **{'from': 7}),
    's9': dict(vs='omi', runs='p3', world='school', hour='morning', team='school', kit='wk', rule='dew', feet='hold', call='yes', flight=1080, ease=0.94, hands=0.98, nasty=0.85, level=.21, kinds=[1, 1, 0, 5], goal=['perfect', 3], coins=200, then=dict(who='p1', to=12, kinds=[0, 2]), **{'from': 7}),
    's10': dict(vs='p2', runs='omi', world='hill', hour='dusk', team='hill', kit='wk', wind=3.0, feet='hold', call='yes', flight=1050, ease=0.90, hands=1.00, nasty=0.88, level=.22, kinds=[0, 1, 2, 5], goal=['clean', 1], coins=220, then=dict(who='p4', to=17, kinds=[2, 3]), **{'from': 11}),
    's11': dict(vs='machine', runs='neel', world='garden', hour='night', team='', kit='wk', feet='hold', call='yes', short=.40, flight=950, ease=0.90, hands=0.95, nasty=1.0, level=.22, kinds=[0, 5, 0], goal=['short', 3], coins=230),
    's12': dict(vs='tej', runs='omi', world='school', hour='gold', team='river', kit='wk', tell='shoe', feet='hold', call='yes', short=.30, had=26, guest='all', flight=990, ease=0.86, hands=1.00, nasty=0.95, level=.25, kinds=[0, 5, 4, 1], goal=['fours', 5], coins=400, then=dict(who='p5', to=16, kinds=[1, 2, 3]), **{'from': 11}),
}
WHEN = {'At the start': 'start', 'After a four': 'four', 'After a six': 'six', "When you're out": 'out', 'After a perfect hit': 'perfect', 'Six runs missing': 'need6', 'Twelve runs missing': 'need12', 'Last ball': 'last', 'While running': 'run'}
CALL_FACE = {'I bowl a little': 1, "Who's calling": 0, 'Ouch.': 1, 'Hm. Next ball': 0, 'Six more and': 3, "He's stopped writing": 3, 'Welcome to the grass': 0, 'Hear that': 1, 'PENCIL! PENCIL': 4, 'It was the grass': 2, "I didn't know that ink": 1, "Nobody's drinking": 3}
SHORT_NAME = {'Sixteen names': 'The school nets', 'The hard ball': 'Wet grass', 'Zero': 'The second innings', 'Nobody shouted': 'Strong wind', 'The last pair': 'One out ends it', "It doesn't hurt": 'Short balls', 'Behind the bakery': 'Your feet go back', 'Sunday': 'Over a roof is out',
              'One pencil': 'For your place', 'Yes': 'The semi-final', 'The machine says well done': 'At night', 'Ink': 'The final'}


def merge(l, extra):
    e = dict(extra)
    if isinstance(l, list):
        if len(l) < 4:
            l.append({})
        l[3].update(e)
    else:
        if 'show' in e and 'show' in l:
            l['show'] = e.pop('show')
        elif 'show' in e and 'note' in l:
            l['text'] = l.pop('note')
        l.update(e)


def key(l):
    return l[2] if isinstance(l, list) else l.get('note') or l.get('text') or l.get('ask')


def every(ls):
    for l in ls:
        yield l
        if isinstance(l, dict) and 'options' in l:
            for o in l['options']:
                yield from every(o['then'])


MARKS = {('s_open', 0): dict(asha=1, waved=1), ('s_open', 1): dict(coach=1, looked_ahead=1), ('s1', 0): dict(omi=1), ('s1', 1): dict(coach=1), ('s1_won', 0): dict(coach=1), ('s1_won', 1): dict(coach=1, quiet=1), ('t2_1', 0): dict(bablu=1), ('t2_1', 1): dict(bablu=1), ('t2_1b', 0): dict(rafi=1), ('t2_1b', 1): dict(rafi=1),
         ('s2', 0): dict(omi=1), ('s2', 1): dict(omi=1), ('s2_won', 0): dict(omi=1), ('s2_won', 1): dict(coach=1), ('t2_2', 0): dict(kanta=1), ('t2_2', 1): dict(kanta=2, went_round=1), ('s3', 0): dict(coach=1), ('s3', 1): dict(omi=1), ('s3_won', 0): dict(tej=2, told_shoe=1), ('s3_won', 1): dict(neel=1, kept_shoe=1),
         ('t2_3', 0): dict(asha=2, told_zero=1), ('t2_3', 1): dict(asha=-1, rained=1), ('s4', 0): dict(omi=1), ('s4', 1): dict(quiet=1), ('s4_won', 0): dict(omi=2, stood_up=1), ('s4_won', 1): dict(omi=-1, sat_down=1), ('t2_4', 0): dict(omi=2), ('t2_4', 1): dict(omi=2, learned_call=1), ('s5', 0): dict(turned_bat=1), ('s5', 1): dict(promised_call=1),
         ('s5_won', 0): dict(coach=1), ('s5_won', 1): dict(coach=1), ('t2_5', 0): dict(rafi=1), ('t2_5', 1): dict(rafi=1), ('t2_5b', 0): dict(bablu=1), ('t2_5b', 1): dict(bablu=1), ('s6', 0): dict(tej=1), ('s6', 1): dict(tej=1), ('s6_mid', 0): dict(said_no=1), ('s6_mid', 1): dict(coach=1, said_yes=1),
         ('s6_won', 0): dict(woke_friend=1), ('s6_won', 1): dict(alone=1), ('t2_6', 0): dict(tej=1), ('t2_6', 1): dict(tej=2, gave_socks=1), ('s7', 0): dict(omi=2), ('s7', 1): dict(omi=1), ('s7_won', 0): dict(coach=2, told_rana=1), ('s7_won', 1): dict(coach=1, ate_bread=1), ('t2_7', 0): dict(asha=2, sent_301=1), ('t2_7', 1): dict(asha=1, whistled=1),
         ('s8', 0): dict(tara=1, said_out=1), ('s8', 1): dict(said_fine=1), ('s8_won', 0): dict(father=2, said_afraid=1), ('s8_won', 1): dict(father=2, said_feet=1), ('t2_8', 0): dict(das=1), ('t2_8', 1): dict(das=1), ('s9', 0): dict(omi=1), ('s9', 1): dict(omi=1), ('s9_won', 0): dict(omi=2), ('s9_won', 1): dict(omi=1),
         ('t2_9', 0): dict(father=2), ('t2_9', 1): dict(father=2), ('s10', 0): dict(omi=1), ('s10', 1): dict(omi=1), ('s10_won', 0): dict(packed=1), ('s10_won', 1): dict(looked_back=1), ('t2_10', 0): dict(coach=2), ('t2_10', 1): dict(coach=2), ('s11', 0): dict(neel=1), ('s11', 1): dict(neel=1), ('s11_won', 0): dict(neel=2), ('s11_won', 1): dict(neel=1),
         ('t2_11', 0): dict(neel=1), ('t2_11', 1): dict(neel=1), ('s12', 0): dict(tej=1), ('s12', 1): dict(own_feet=1), ('s12_mid', 0): dict(father=1), ('s12_mid', 1): dict(father=2), ('s12_won', 0): dict(coach=1), ('s12_won', 1): dict(coach=1), ('t2_12', 0): dict(kanta=1), ('t2_12', 1): dict(kanta=2), ('s_end', 0): dict(coach=1), ('s_end', 1): dict(coach=2)}


def finish(scenes, matches, talks, book, shelf, who):
    from school import WHO
    left = []
    for id_, s in scenes.items():
        notes, more = S.get(id_, ((), {}))
        more = dict(more)
        for start, extra in notes:
            hit = [l for l in every(s['lines']) if key(l).startswith(start)]
            if not hit:
                left.append((id_, start))
            for l in hit:
                merge(l, extra)
        for k in ('place',):
            if k in more:
                s[k] = more.pop(k)
        if 'where' in more:
            s['place'] = more.pop('where')
        s['music'] = more.pop('music', 'soft')
        first = more.pop('show_first', None)
        if first:
            l = s['lines'][0]
            l['show'], l['text'] = first, l.pop('note')
        s.update(more)
        if s['place'] in ('school', 'school_pav', 'hill', 'river') and re.match(r's(3|4|5|6|10|12)(_|$)', id_):
            s['crowd'] = 1
        n = 0
        for l in s['lines']:
            if isinstance(l, dict) and 'options' in l:
                for i, o in enumerate(l['options']):
                    o['does'] = MARKS.get((id_, i)) or ({'again': 1} if i == 0 else {'took_time': 1})
                    if o['say'].startswith('"') and False:
                        o['say'] = o['say'].strip('"')
        for l in every(s['lines']):
            if isinstance(l, dict) and l.get('show') == '':
                left.append((id_, 'no picture: ' + l['text'][:50]))
            if isinstance(l, list) and len(l) > 3 and not l[3]:
                l.pop()
    assert not left, left
    out = []
    for m in matches:
        k = re.match(r'(\d+) runs, (\d+) balls?, (\d+) outs?', m['Target'])
        t = dict(MATCH[m['id']])
        then = t.pop('then', {})
        if then:
            then = {'who': then['who'], 'from': t.pop('from'), 'to': then['to'], 'kinds': then['kinds']}
        beats = []
        for when, name, line in m['calls']:
            c = re.match(r'^(.+?) \((if .+)\)$', name)
            b = dict(when=WHEN.get(when) or 'ball' + re.search(r'\d+', when)[0], who=WHO[c[1] if c else name], text=line)
            b['face'] = next((v for a, v in CALL_FACE.items() if line.startswith(a)), 4 if re.search(r'[A-Z]{4,}', line) else 3 if line.endswith('?') else 0)
            if c:
                b['if'] = {'if Bablu came along': 'took_bablu', 'if Rafi came along': '!took_bablu'}[c[2]]
            beats.append(b)
        q = dict(id=m['id'], name=m['name'], need=int(k[1]), balls=int(k[2]), outs=int(k[3]), tease=m['Question at the end'], line=SHORT_NAME[m['name']], bat=None, place_=m['You bat'], new=m['New'], beats=beats, then=then, **t)
        q.pop('bat')
        if 'mid' in m:
            q['mid'] = dict(ball=m['mid'], scene=m['id'] + '_mid')
        if q['tease'].startswith('None'):
            q['tease'] = 'Will your name ever stand there in ink?'
        out.append(q)
    tk = []
    WHY = {'t2_1': 'Bablu can\'t sleep', 't2_1b': 'A light under a blanket', 't2_2': 'Somebody pulls a roller', 't2_3': 'Three minutes on the telephone', 't2_4': 'You owe Omi a word', 't2_5': "A letter with a thumb on it", 't2_5b': 'Nine pages, on both sides', 't2_6': 'Tej has stayed behind', 't2_7': 'A letter from home',
           't2_8': 'Uncle Das has a new glass', 't2_9': "It's your birthday", 't2_10': 'The coach has made soup', 't2_11': 'Neel holds a letter', 't2_12': "Six o'clock, one last time"}
    for t in talks:
        q = dict(id=t['id'], after=t['after'], who=t['who'], title=t['title'], why=WHY[t['id']])
        if 'if' in t:
            q['if'] = t['if']
        if t['id'] == 't2_5':
            q['who'] = 'rafi'
        tk.append(q)
    names = dict(you='You', omi='Omi', tej='Tej', kanta='Auntie Kanta', machine='The machine', p1='Dev', p2='Karan', p3='Milo', p4='Anton', p5='Isaac', baker='The baker', gray='The man in gray', driver='The other baker')
    seen = {b['id']: b for b in book}
    book_ = []
    for b in book:
        if 'other' in b:
            b['alt'] = {'s3': 'told_zero', 's5': 'took_bablu', 's7': 'sent_301'}[b['id']]
        book_.append(b)
    for i, h in enumerate(shelf):
        h['icon'] = 's2_%d' % h['after']
    sheet = [[1, '16', 'thin'], [2, '12', 'pencil'], [3, '10', 'pencil'], [4, '7', 'pencil'], [5, '6', 'pencil'], [6, '', 'none'], [9, '3', 'pencil'], [11, '2', 'pencil'], [12, '2', 'ink']]
    data = dict(title='Pencil and ink', step=1, sheet=sheet, first='s_open', ending=['s_end', 's_end2'], who=who, talks=tk, scenes=scenes, matches=out, book=book_, people=names, shelf=shelf)
    (HERE.parent / 'school.json').write_text(json.dumps(data, ensure_ascii=False, separators=(',', ':')))
    lines = sum(1 for s in scenes.values() for l in every(s['lines']))
    print('school.json:', len(scenes), 'scenes', lines, 'lines', len(out), 'matches', len(tk), 'talks')
