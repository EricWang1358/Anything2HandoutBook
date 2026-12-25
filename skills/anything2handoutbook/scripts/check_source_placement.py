"""Flag likely inline source notes before compiling Markdown or TeX handouts."""

import argparse
from pathlib import Path
import re
import sys


LABEL = r"(?:来源|出处|引自|摘自)"
DASH = r"(?:--|[-–—~～至])"
TIME = r"\d{1,2}[:：]\d{2}(?:[:：]\d{2})?"
INLINE = re.compile(
    rf"{LABEL}\s*[:：]|(?:字幕|条)\s*\d+\s*{DASH}\s*\d+\s*[,，、]\s*{TIME}"
    r"|[（(【\[]\s*(?:"
    rf"(?:字幕\s*)?(?:第?\s*条\s*\d+|第?\s*\d+\s*{DASH}\s*\d+\s*条|{TIME}\s*{DASH}\s*{TIME})"
    r"|(?:引自|摘自|出自)|(?:参见|原文|论文|书籍|字幕)\s*(?:[:,：，]|见|《|第|https?://)"
    r"|(?:[^()（）\n]{0,40}《[^》\n]+》|第\s*\d+\s*页|pp?\.\s*\d+)"
    r"|(?:[A-Za-z\u4e00-\u9fff][\w .&'-]{0,50}[,，]|[A-Za-z][A-Za-z .&'-]{0,50}\s)"
    r"\s*(?:19|20)\d{2}[a-z]?(?=\s*[,，:：;；)）】\]])"
    r"|(?:doi\s*[:：]|https?://doi\.org/))"
    r"|\\(?:cite[pt]?|parencite|textcite|autocite)\*?\s*[\[{]|\[-?@[\w:-]+",
    re.IGNORECASE,
)
NOTE = re.compile(
    rf"^\s*(?:>\s*)?(?:\*\*|\\noindent\s*)?{LABEL}(?:\*\*)?\s*[:：]"
    r"|^\s*\[\^[^\]]+\]:"
    r"|^\s*[（(【][^（）()【】]+[）)】][。.]?\s*$"
)
MD_EXCLUDED = re.compile(
    r"\^\[(?:[^\[\]]|\[[^\]]*\])*\]"  # Pandoc inline footnote
    r"|"
    r"^ {0,3}(`{3,}|~{3,})[^\n]*\n.*?^ {0,3}\1[ \t]*$|`+[^`\n]+`+|<!--.*?-->",
    re.M | re.S,
)
TEX_CODE = re.compile(
    r"\\begin\{(verbatim\*?|lstlisting|minted|thebibliography)\}.*?\\end\{\1\}"
    r"|\\verb\*?([^\w\s]).*?\2|(?<!\\)%[^\n]*", re.S
)
FOOTNOTE = re.compile(r"\\footnote(?:text)?(?:\[[^\]]*\])?\s*\{")
BRACE = re.compile(r"(?<!\\)[{}]")


def mask(match):
    # Preserve offsets and paragraph breaks for diagnostics.
    return re.sub(r"[^\n]", " ", match.group())


def tex_prose(text):
    text = TEX_CODE.sub(mask, text)
    chars = list(text)
    end = 0
    for note in FOOTNOTE.finditer(text):
        if note.start() < end:
            continue
        depth = 1
        for brace in BRACE.finditer(text, note.end()):
            depth += 1 if brace.group() == "{" else -1
            if depth == 0:
                end = brace.end()
                chars[note.start():end] = re.sub(r"[^\n]", " ", text[note.start():end])
                break
    return "".join(chars)


def findings(text, tex):
    prose = tex_prose(text) if tex else MD_EXCLUDED.sub(mask, text)
    boundary = r"\n[ \t]*\n|\Z"
    if tex:
        boundary = r"\\par(?![a-zA-Z])|" + boundary
    start = 0
    for split in re.finditer(boundary, prose):
        paragraph = prose[start:split.start()]
        if not NOTE.match(paragraph):
            for hit in INLINE.finditer(paragraph):
                line = text.count("\n", 0, start + hit.start()) + 1
                excerpt = paragraph[hit.start():hit.start() + 48]
                yield line, " ".join(excerpt.split())
        start = split.end()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("files", nargs="+", type=Path)
    args = parser.parse_args()
    count = 0
    for path in args.files:
        suffix = path.suffix.lower()
        if suffix not in {".md", ".markdown", ".tex"}:
            parser.error(f"Expected a Markdown or TeX source file: {path}")
        try:
            text = path.read_text(encoding="utf-8-sig")
        except (OSError, UnicodeError) as error:
            parser.error(str(error))
        for line, marker in findings(text, suffix == ".tex"):
            print(f"{path}:{line}: 疑似行内出处「{marker}」，请核对并移到页底脚注或段后来源注。")
            count += 1
    if not count:
        print("未发现常见行内出处，请通读核对来源位置。")
    return int(count > 0)


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    raise SystemExit(main())
