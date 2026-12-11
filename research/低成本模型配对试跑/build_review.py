"""Render only frozen reader text, and extract the advertised Java listing for lab review."""

import argparse
import re
import shutil
import subprocess
import tempfile
from pathlib import Path


ROOT = Path(__file__).resolve().parent
OUTPUT = ROOT / "正式配对"
CODE = re.compile(r"^[ \t]*```(?:java|Java)[ \t]*\r?\n(.*?)^[ \t]*```[ \t]*$", re.MULTILINE | re.DOTALL)
LAB = re.compile(r"\b(?:class|record)\s+Lab\b")
HEADER = r"""\XeTeXgenerateactualtext=1
\usepackage{listings}
\lstset{breaklines=true,breakatwhitespace=false,columns=fullflexible,keepspaces=true,showstringspaces=false,basicstyle=\small\ttfamily,literate={-}{{\char45}}1}
\setCJKmonofont{NSimSun}
"""


def build(directory, output, *, paper_breaks=False):
    manuscript = directory / "讲义.md"
    text = manuscript.read_text(encoding="utf-8-sig")
    if re.search(r"!\[[^\]]*\]\(|<\s*img\b", text, re.I):
        raise ValueError("出现外链图片，先把来源与本地资源核对清楚")
    candidates = [block for block in CODE.findall(text) if LAB.search(block) and "void main" in block]
    if candidates:
        (directory / "Lab.java").write_text(max(candidates, key=len).rstrip() + "\n", encoding="utf-8")
    with tempfile.TemporaryDirectory(prefix="tutorialbook-blind-build-") as tmp:
        header = Path(tmp) / "workbook-header.tex"
        header.write_text(HEADER, encoding="utf-8")
        options = [
            "--from=markdown-raw_tex-raw_html",
            "--listings",
            "--pdf-engine=xelatex",
            "--pdf-engine-opt=-no-shell-escape",
            "--include-in-header", str(header),
            "-V", "documentclass=ctexart",
            "-V", "CJKmainfont=SimSun",
            "-V", "monofont=Courier New",
            "-V", "geometry:margin=22mm",
            "-V", "colorlinks=true",
            "-V", "fontsize=11pt",
        ]
        if paper_breaks:
            page_filter = Path(tmp) / "paper-breaks.lua"
            page_filter.write_text(
                'function Header(h)\n'
                '  local t = pandoc.utils.stringify(h.content)\n'
                '  if t == "独立题卷" or t == "独立题卷解析与评分" then\n'
                '    return {pandoc.RawBlock("latex", "\\\\clearpage"), h}\n'
                '  end\n'
                'end\n',
                encoding="utf-8",
            )
            options.extend(("--lua-filter", str(page_filter)))
        dest = Path(tmp) / "讲义.pdf"
        proc = subprocess.run(
            ["pandoc", *options, str(manuscript), "-o", str(dest)],
            cwd=tmp, capture_output=True, text=True, encoding="utf-8", errors="replace",
        )
        if proc.stderr.strip():
            (output / "编辑记录" / directory.name / "导出日志.txt").write_text(proc.stderr, encoding="utf-8")
        if proc.returncode:
            raise RuntimeError(f"Pandoc 退出 {proc.returncode}")
        current = directory / "讲义.pdf"
        initial = output / "编辑记录" / directory.name / "首轮排版.pdf"
        if current.exists() and not initial.exists():
            shutil.copyfile(current, initial)
        staged = directory / "讲义.rendering.pdf"
        shutil.copyfile(dest, staged)
        staged.replace(current)
    print(directory.name, "CJK", len(re.findall(r"[\u3400-\u9fff]", text)), "Lab listings", len(candidates))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("labels", nargs="*")
    parser.add_argument("--compact", action="store_true")
    args = parser.parse_args()
    output = ROOT / "简版复验" if args.compact else OUTPUT
    ready = output / "盲审包"
    requested = set(args.labels)
    for directory in sorted(ready.iterdir()):
        if (directory / "讲义.md").is_file() and (not requested or directory.name in requested):
            try:
                build(directory, output)
            except (RuntimeError, ValueError) as err:
                print(directory.name, err)


if __name__ == "__main__":
    main()
