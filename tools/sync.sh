#!/bin/bash
# Brings what the other one has merged into your branch. content/school.json is written by a script, so a conflict in it is solved by writing it again.
cd "$(dirname "$0")/.." || exit 1
main=origin/game/cricket-career
[ -z "$(git status --porcelain --untracked-files=no)" ] || { echo "Commit your work first."; exit 1; }
git fetch -q origin game/cricket-career:refs/remotes/$main || exit 1
git merge-base --is-ancestor $main HEAD && { echo "Nothing new in game/cricket-career."; exit 0; }
git merge --no-commit --no-ff $main
[ -f "$(git rev-parse --git-path MERGE_HEAD)" ] || { echo "The merge did not start."; exit 1; }
git checkout -q $main -- content/school.json
left=$(git diff --name-only --diff-filter=U)
if [ -n "$left" ]; then
  printf 'Solve these by hand:\n%s\nThen: python3 content/make/school.py && git add -A content && git commit\n' "$left"
  exit 1
fi
python3 content/make/school.py || exit 1
git add content/school.json
git commit -q -m "Bring in game/cricket-career" || exit 1
echo "Merged. Now import, run the tests, push your branch, and wait for green."
