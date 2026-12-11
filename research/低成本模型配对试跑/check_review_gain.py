"""Reproduce the printed lab entry point in a clean local directory."""

import argparse
import re
import subprocess
import tempfile
from pathlib import Path

import fitz

from run_pair import read
from run_review_gain import BASE


OUT = BASE / "本机证据"
COMMAND = "javac -encoding UTF-8 Lab.java"
OUT_OF_SCOPE = re.compile(
    r"\b(?:java\.(?:net|io|nio|lang\.reflect|lang\.invoke)|javax\.|ProcessBuilder|"
    r"Runtime\.getRuntime|System\.(?:getenv|load|loadLibrary|getProperties)|Class\.forName)"
)


def check(folder):
    source = folder / "Lab.java"
    lines = [f"# {folder.name} 本机验收", "", "环境为 Windows、JDK 25.0.4，源码从冻结读者稿提取。"]
    pdf = folder / "讲义.pdf"
    if pdf.exists():
        with fitz.open(pdf) as doc:
            matches = [page.number + 1 for page in doc if COMMAND in page.get_text()]
            lines.append(f"- PDF 共 {len(doc)} 页。ASCII 编译命令所在页：{matches or '未定位到完整原串'}。")
    else:
        lines.append("- PDF 未成功生成。")
    if not source.exists():
        lines.append("- 未发现刊载的完整 Lab.java，无法编译。")
    elif OUT_OF_SCOPE.search(read(source)):
        lines.append("- 程序中发现超出本地内存实验的调用，程序等待单独确认。")
    else:
        with tempfile.TemporaryDirectory(prefix="book-review-lab-") as tmp:
            target = Path(tmp) / "Lab.java"
            target.write_bytes(source.read_bytes())
            options = dict(cwd=tmp, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=25)
            try:
                cc = subprocess.run(COMMAND.split(), **options)
                lines.append(f"- `{COMMAND}` 退出 {cc.returncode}。")
                if cc.stdout or cc.stderr:
                    lines.extend(("", "```text", (cc.stdout + cc.stderr).strip(), "```"))
                if cc.returncode == 0:
                    result = subprocess.run(["java", "Lab"], **options)
                    lines.extend((f"- `java Lab` 退出 {result.returncode}。", "", "```text", (result.stdout + result.stderr).strip(), "```"))
            except subprocess.TimeoutExpired as err:
                lines.append(f"- 刊载命令超过 {err.timeout} 秒，记录为超时。")
    OUT.mkdir(exist_ok=True)
    (OUT / f"{folder.name}.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(folder.name, "\n".join(line for line in lines if line.startswith("- ")))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("group", choices=("shared", "final"))
    parser.add_argument("labels", nargs="*")
    args = parser.parse_args()
    parent = BASE / ("第二轮读者包" if args.group == "shared" else "终审盲包")
    requested = set(args.labels)
    for folder in sorted(parent.iterdir()):
        if (folder / "讲义.md").exists() and (not requested or folder.name in requested):
            check(folder)


if __name__ == "__main__":
    main()
