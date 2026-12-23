#!/usr/bin/env python3
"""Shrink a Gradle log to the lines that matter, so Claude reads 40 lines and not 4,000.

Usage: ci_errors.py <logfile> [max-lines]
On GitHub Actions it also adds the report to the run as an annotation, so an agent can read it
through the API without downloading a log.
"""
import os
import re
import sys

KEEP = re.compile(r"^e: |error:|Error:|FAILED|What went wrong|Execution failed|AssertionError|Exception:|Caused by:"
                  r"|^\s+> |Could not (resolve|find)|Missing class|Dependency '|requires libraries|is currently compiled|or later of the|minimum compile|compile against version|\[[A-Z][A-Za-z]+\]$")
DROP = re.compile(r"^\s+at |Run with --|Get more help|^\s*> Task .*(UP-TO-DATE|FROM-CACHE|NO-SOURCE)?$(?<!FAILED)")


def shrink(lines, limit=40):
    seen, out = set(), []
    for raw in lines:
        line = re.sub(r"\x1b\[[0-9;]*m", "", raw.rstrip())
        line = re.sub(r"^\d{4}-\d\d-\d\dT[\d:.]+Z ", "", line)
        line = re.sub(r"(file://)?/home/runner/work/[^/]+/[^/]+/", "", line)
        if not KEEP.search(line) or DROP.search(line) or line in seen:
            continue
        seen.add(line)
        out.append(line[:300])
    extra = len(out) - limit
    return out[:limit] + ([f"... {extra} more lines left out"] if extra > 0 else [])


if __name__ == "__main__":
    with open(sys.argv[1], encoding="utf-8", errors="replace") as f:
        result = shrink(f, int(sys.argv[2]) if len(sys.argv) > 2 else 40)
    text = "\n".join(result) or "No known error lines found. Read the end of the full log."
    print(text)
    if os.environ.get("GITHUB_ACTIONS"):
        safe = text.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
        print(f"::error title=Short error report::{safe}", file=sys.stderr)
