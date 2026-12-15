#!/usr/bin/env python3
"""Fails when a text of two or more words is written in more than one of the Android UI, the browser UI and the bout
module (ADR 0026): such a text comes from the bout module, and both UIs draw it. The root build's check task runs this.
The Android UI is the Android app's code, the Screen it shares with the desktop app, and the desktop app's own code (ADR 0041).

scripts/ui-words-baseline.txt lists the texts that more than one of the three wrote when the check was added, one to a
line. A text on it passes. A line whose text only one of them still writes fails, so the file only shrinks, and it is
deleted with its last line.

A text is a Kotlin string literal, or in index.html the text of an element or of an aria-label, title, placeholder or
alt. Each template of a literal counts as "$", whatever it names, and each run of white space as one space.
shortcut: a text one side joins from pieces ("Open the bout " + pair) is compared piece by piece and left to review;
read the joined text once such a text has drifted between the versions.
shortcut: reads no raw string and no comment inside a comment, and stops on the first raw string; teach kotlin_texts
those when one of the three holds one.
"""
import html
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
BASELINE = ROOT / "scripts/ui-words-baseline.txt"
SIDES = {
    "the Android UI": ["app/src/main/kotlin/**/*.kt", "screen/src/commonMain/kotlin/**/*.kt", "desktop/src/main/kotlin/**/*.kt"],
    "the browser UI": ["browser/src/jsMain/kotlin/**/*.kt", "browser/src/jsMain/resources/index.html"],
    "the bout module": ["bout/src/commonMain/kotlin/**/*.kt"],
}
TEMPLATE_NAME = re.compile(r"\w+")
HTML_TEXT = re.compile(r'>([^<>]+)<|(?<![\w-])(?:aria-label|title|placeholder|alt)="([^"]*)"')


def line_of(src, place):
    return src.count("\n", 0, place) + 1


def kotlin_texts(src):
    """Each string literal as (line, text). A literal inside a template is a text of its own."""
    assert '"""' not in src, "a raw string, which kotlin_texts does not read"
    found = []

    def literal(i):  # src[i] opens the literal; gives the place after its closing quote
        start, text = i, []
        i += 1
        while src[i] != '"':
            if src.startswith("\\u", i):
                text.append(chr(int(src[i + 2 : i + 6], 16)))
                i += 6
            elif src[i] == "\\":
                text.append(" " if src[i + 1] in "nt" else src[i + 1])
                i += 2
            elif src.startswith("${", i):
                text.append("$")
                i = code(i + 2, in_template=True) + 1
            elif src[i] == "$" and (src[i + 1].isalpha() or src[i + 1] == "_"):
                text.append("$")
                i = TEMPLATE_NAME.match(src, i + 1).end()
            else:
                text.append(src[i])
                i += 1
        found.append((line_of(src, start), "".join(text)))
        return i + 1

    def code(i, in_template):  # gives the place of the brace that closes the template, or the end of the source
        depth = 0
        while i < len(src):
            if src[i] == '"':
                i = literal(i)
            elif src.startswith("//", i):
                i = src.index("\n", i)
            elif src.startswith("/*", i):
                i = src.index("*/", i) + 2
            elif src[i] == "'":  # a character, which may be a quote
                i = src.index("'", i + (3 if src[i + 1] == "\\" else 2)) + 1
            elif src[i] == "}" and depth == 0 and in_template:
                return i
            else:
                depth += {"{": 1, "}": -1}.get(src[i], 0)
                i += 1
        return i

    code(0, in_template=False)
    return found


def html_texts(src):
    return [(line_of(src, m.start()), html.unescape(m.group(1) or m.group(2))) for m in HTML_TEXT.finditer(src)]


def compared(text):
    """The text as it is compared, or None for a text of fewer than two words. A word holds a letter, so a template is none."""
    text = " ".join(text.split())
    return text if sum(bool(re.search(r"[^\W\d_]", part)) for part in text.split()) >= 2 else None


assert kotlin_texts('a("Lower the $name\\nby ${step.text("x y") { \'"\' }}") // "not this"\n') == [
    (1, "x y"),
    (1, "Lower the $ by $"),
]
assert html_texts('<b aria-label="Hand over" data-title="no text">\n Take&nbsp;back</b>') == [
    (1, "Hand over"),
    (1, "\n Take\xa0back"),
]
assert [compared(t) for t in ("Take\xa0 back", "a point", "Pool $", "aria-label", "−5")] == [
    "Take back",
    "a point",
    None,
    None,
    None,
]

places = {}  # text -> side -> the files and lines that write it
for side, patterns in SIDES.items():
    for path in sorted(path for pattern in patterns for path in ROOT.glob(pattern)):
        read = html_texts if path.suffix == ".html" else kotlin_texts
        for line, text in read(path.read_text(encoding="utf-8")):
            if text := compared(text):
                places.setdefault(text, {}).setdefault(side, []).append(f"{path.relative_to(ROOT)}:{line}")
shared = {text for text, sides in places.items() if len(sides) > 1}
listed = set(BASELINE.read_text(encoding="utf-8").splitlines()) if BASELINE.exists() else set()

for text in sorted(shared - listed):
    print(f'ui-words: "{text}" is written in more than one of the Android UI, the browser UI and the bout module:')
    for side, written in places[text].items():
        print(f"  {side}: {', '.join(written)}")
if shared - listed:
    print("ui-words: the bout module gives such a text and both UIs draw it (docs/adr/0026).")
for text in sorted(listed - shared):
    print(f'ui-words: only one of the three still writes "{text}": delete its line from {BASELINE.relative_to(ROOT)}')
sys.exit(1 if shared != listed else 0)
