"""Two people work on the game at the same time. This says which files are whose, and stops a merge that changes the other one's files without a word.

python3 tools/whose.py play      what the branch of Play changed since it left game/cricket-career, and whether it may
python3 tools/whose.py world     the same for World
python3 tools/whose.py path...   whose file is that?

A file of the other one may be changed when its path stands in your own notes (qa/play.md or qa/world.md), with a word why."""
import fnmatch, pathlib, subprocess, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
MAIN = 'origin/game/cricket-career'
# The first pattern that fits counts. * also crosses folders.
OWN = [
    ('play', '''match/over.gd match/over_review.gd match/replay.gd match/thumb.gd match/hud.gd rules/*
                look/batting.gd look/bowling.gd look/swing.gd look/strokes.gd look/clip.gd look/motion.gd look/move_library.gd look/running.gd look/library/*
                services/sounds.gd sound/* content/make/school_matches.py qa/play* tools/qa_* tools/motion.gd
                tests/run.gd tests/test_ball.gd tests/test_fit.gd tests/test_moves.gd tests/test_thumb.gd tests/matches.gd tests/beats.gd tests/glitch.gd
                tests/field_contact.gd tests/each_shot.gd tests/hands.gd tests/overs.gd tests/opening.gd tests/spread.gd tests/stroke_rig.gd tests/table.gd
                tests/hitch.gd tests/fingerprint.txt'''),
    ('both', '''main.gd main.tscn project.godot match/street_view.gd look/rig.gd look/moves.gd look/pose.gd look/props.gd
                content/street.json content/school.json content/en.json content/parts.txt
                *.md .gitignore .github/* qa/* tools/*'''),
    ('world', '''life/* match/ground_set.gd match/room_set.gd match/street_life.gd look/* content/* tests/* services/* android/* addons/* store/* export_presets.cfg'''),
]
FIRST = {'tools/walk.sh': 'world', 'tools/measure_bodies.gd': 'world', 'look/make/PHOTOS.md': 'world', 'look/make/people/README.md': 'world', 'qa/world.md': 'world'}


def whose(path):
    for end in ('.uid', '.import'):
        path = path.removesuffix(end)
    if path in FIRST:
        return FIRST[path]
    for who, patterns in OWN:
        if any(fnmatch.fnmatch(path, p) for p in patterns.split()):
            return who
    return 'nobody'


def git(*a):
    return subprocess.run(('git', '-C', str(ROOT)) + a, check=True, capture_output=True, text=True).stdout.split('\n')


if __name__ == '__main__':
    me = sys.argv[1] if len(sys.argv) > 1 else ''
    if me not in ('play', 'world'):
        for p in sys.argv[1:]:
            print(whose(p), p)
        lost = [p for p in git('ls-files') if p and whose(p) == 'nobody']
        sys.exit('Nobody has these: ' + ' '.join(lost) if lost else 0)
    base = git('merge-base', MAIN, 'HEAD')[0]
    start = git('log', '--diff-filter=A', '--format=%H', '--', 'tools/whose.py')[0]      # the split itself touched files of both
    if base in git('rev-list', start):
        base = start
    notes = ROOT / 'qa' / (me + '.md')
    said = notes.read_text() if notes.exists() else ''
    bad = 0
    for p in git('diff', '--name-only', base):
        if not p:
            continue
        w = whose(p)
        if w == me:
            continue
        plain = p.removesuffix('.uid').removesuffix('.import')
        ok = w == 'both' or plain in said
        bad += not ok
        print({'both': 'shared   '}.get(w, 'said     ' if ok else 'NOT YOURS'), p)
    if bad:
        sys.exit(f'{bad} files belong to the other one. Leave them, or write path and reason in qa/{me}.md.')
    print('All yours, shared, or said.')
