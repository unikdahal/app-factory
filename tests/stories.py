"""Validate the two playable choices and their English text."""
import json
import re
from pathlib import Path

words = json.loads(Path("text/en.json").read_text())
stories = json.loads(Path("stories/childhood.json").read_text())
assert [s["id"] for s in stories] == ["school_starts", "goat_ate_rent_paper"]
assert len(words["captions"]) == len(words["future"]) == 6
for key, lines in words.items():
    for line in ([lines] if isinstance(lines, str) else lines):
        for sentence in re.split(r"[.!?\n]", line):
            assert len(sentence.split()) <= 10, (key, sentence)

for index, story in enumerate(stories):
    assert story["age"] == [6, 8][index] and story["place"] == "home"
    assert story["cast"] == [["mother", "raju"], ["bir", "goat"]][index]
    assert story["strange"] == (index == 1)
    text = [words[k] for k in story["lines"]]
    if "gentle" in story:
        assert words[story["gentle"]]
    assert len(story["acts"]) == 2
    assert set(story["then"]) == {a["then"] for a in story["acts"]}
    for i, act in enumerate(story["acts"]):
        assert act["do"] == ["give", "rent"][index]
        assert act["cost"] == [[50, 50], [30, 0]][index][i]
        text.append(words[act["word"]])
        outcome = story["then"][act["then"]]
        assert words[act["then"]] and words[outcome["remember"]]
        assert words["captions"][outcome["photo"]] and outcome["photo"] == index
        if index:
            assert 0 < outcome["cart_price"] <= 500 and outcome["cart_price"] % 20 == 0
    assert len(" ".join(text).split()) <= 35
print("PASS story links, costs, outcomes, memories, photo slots and sentence lengths")
