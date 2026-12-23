#!/usr/bin/env python3
"""Moves English text from the code into strings.xml, so that it can be translated.

Write t("Some text %s", x) in a composable, c.t("...") with a Context, and tn(n, "%s day", "%s days") for a count.
Then run this. It rewrites the calls and adds the texts to values/strings.xml. Running it again changes nothing.
"""
import pathlib
import re
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(__file__).resolve().parent.parent
CODE = ROOT / "app/src/main/kotlin"
FILE = ROOT / "app/src/main/res/values/strings.xml"
RESERVED = set("in is as fun val var when object interface break case catch class continue default do else enum final for if import int new package private public return short static switch this throw try void while true false null".split())
TEXT = r'"((?:[^"\\]|\\.)*)"'


def to_xml(text, formatted):
    text = text.replace("&", "&amp;").replace("<", "&lt;")
    text = re.sub(r"(?<!\\)'", r"\\'", text)
    if formatted:
        text = re.sub(r"%(\d)s", r"%\1$s", text)
        count = iter(range(1, 10))
        text = re.sub(r"(?<!%)%s", lambda _: f"%{next(count)}$s", text)
    return text


def main():
    raw = FILE.read_text(encoding="utf-8")
    singles = {m[2]: m[1] for m in re.finditer(r'<string name="(\w+)"[^>]*>(.*?)</string>', raw, re.S)}
    plurals = {(m[2], m[3]): m[1] for m in re.finditer(
        r'<plurals name="(\w+)">\s*<item quantity="one">(.*?)</item>\s*<item quantity="other">(.*?)</item>\s*</plurals>', raw, re.S)}
    names = set(singles.values()) | set(plurals.values())
    added = []

    def name_for(text):
        base = "_".join(re.sub(r"[^a-z0-9 ]", "", re.sub(r"%\d?\$?s|\\.", " ", text.lower())).split()[:6]) or "text"
        if base[0].isdigit():
            base = "n" + base
        if base in RESERVED:
            base += "_word"
        name, i = base, 2
        while name in names:
            name, i = f"{base}_{i}", i + 1
        names.add(name)
        return name

    def single(text, formatted):
        xml = to_xml(text, formatted)
        if xml not in singles:
            singles[xml] = name_for(text)
            added.append(f'    <string name="{singles[xml]}">{xml}</string>')
        return singles[xml]

    def plural(one, other):
        pair = (to_xml(one, True), to_xml(other, True))
        if pair not in plurals:
            plurals[pair] = name_for(other)
            added.append(f'    <plurals name="{plurals[pair]}">\n        <item quantity="one">{pair[0]}</item>\n        <item quantity="other">{pair[1]}</item>\n    </plurals>')
        return plurals[pair]

    for path in sorted(CODE.rglob("*.kt")):
        old = code = path.read_text(encoding="utf-8")
        code = re.sub(r"\b(\w+)\.tn\(((?:[^,()]|\([^()]*\))+), " + TEXT + ", " + TEXT + r"\)",
                      lambda m: f"{m[1]}.resources.getQuantityString(R.plurals.{plural(m[3], m[4])}, {m[2]}, {m[2]})", code)
        code = re.sub(r"(?<![\w.])tn\(((?:[^,()]|\([^()]*\))+), " + TEXT + ", " + TEXT + r"\)",
                      lambda m: f"pluralStringResource(R.plurals.{plural(m[2], m[3])}, {m[1]}, {m[1]})", code)
        code = re.sub(r"\b(\w+)\.t\(" + TEXT + r"([,)])", lambda m: f"{m[1]}.getString(R.string.{single(m[2], m[3] == ',')}{m[3]}", code)
        code = re.sub(r"(?<![\w.])t\(" + TEXT + r"([,)])", lambda m: f"stringResource(R.string.{single(m[1], m[2] == ',')}{m[2]}", code)
        if code != old:
            need = [("com.inkfernstudio.shiftcalendar.R", r"\bR\.(string|plurals)\."), ("androidx.compose.ui.res.stringResource", r"\bstringResource\("),
                    ("androidx.compose.ui.res.pluralStringResource", r"\bpluralStringResource\(")]
            for line, use in need:
                if re.search(use, code) and f"import {line}\n" not in code and not code.startswith("package com.inkfernstudio.shiftcalendar\n"):
                    code = re.sub(r"(\nimport )", f"\nimport {line}\\1", code, count=1)
            path.write_text(code, encoding="utf-8")
    if added:
        FILE.write_text(raw.replace("</resources>", "\n".join(added) + "\n</resources>"), encoding="utf-8")
        ET.parse(FILE)
    print(f"{len(added)} texts added")


if __name__ == "__main__":
    main()
