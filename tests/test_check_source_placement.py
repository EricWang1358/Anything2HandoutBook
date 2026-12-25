import importlib.util
from pathlib import Path
import subprocess
import sys
from tempfile import TemporaryDirectory
import unittest


SCRIPT = Path(__file__).resolve().parents[1] / "skills/anything2handoutbook/scripts/check_source_placement.py"
SPEC = importlib.util.spec_from_file_location("check_source_placement", SCRIPT)
check = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(check)
STAMP = "（条 58–66，01:50–02:01）"


class SourcePlacementTests(unittest.TestCase):
    def test_inline_including_sentence_end(self):
        for marker in [
            STAMP, "(字幕第 58--66 条, 01:50-02:01)", "（01:50–02:01）",
            "（原文第 3 段）", "（论文：实验记录）", "（《示例书》，第 9 页）",
            "(Smith et al., 2020)", "(Smith 2020)", "（王某，2021）", "[@smith2020]", r"\cite[p. 5]{smith}",
        ]:
            with self.subTest(marker=marker):
                self.assertTrue(list(check.findings("正文。" + marker, tex=True)))

    def test_dates_and_times_in_prose(self):
        prose = "打开文件（演示时是 2026-12-11.md），记录点火时刻（01:50）。"
        self.assertFalse(list(check.findings(prose, False)))

    def test_soft_wrap_does_not_start_a_note(self):
        for tex in (True, False):
            self.assertTrue(list(check.findings("正文。\n来源：" + STAMP, tex)))
            self.assertTrue(list(check.findings("正文。\n" + STAMP, tex)))
            self.assertFalse(list(check.findings("正文。\n\n来源：" + STAMP, tex)))
            self.assertFalse(list(check.findings("正文。\n\n" + STAMP, tex)))

    def test_markdown_notes_and_code(self):
        prose = f"""《示例书》讨论了队列（先进先出）。[^1]

[^1]: 课程字幕{STAMP}

**来源**：《示例书》，第 9 页。[@smith]

```text
{STAMP}
```

代码 `{STAMP}`。<!-- {STAMP} -->
实际结论{STAMP}。"""
        self.assertEqual([n for n, _ in check.findings(prose, False)], [12])

    def test_pandoc_inline_footnote(self):
        prose = f"第一句。^[课程字幕{STAMP}，另见 [@smith]。]第二句。"
        self.assertFalse(list(check.findings(prose, False)))

    def test_tex_footnotes_and_code(self):
        prose = r"""正文。\footnote[1]{引自
\textit{《示例书》}，\cite{book}。}再读（原文第 2 段）。
\par\noindent 来源：\cite{book}。
\par
% 来源：\cite{ignored}
\begin{lstlisting}
\cite{ignored}
\end{lstlisting}
第二处。\footnote{字幕（条 58–66，01:50–02:01）}"""
        self.assertEqual([n for n, _ in check.findings(prose, True)], [2])

    def test_cli_reports_file_and_line_without_editing(self):
        with TemporaryDirectory() as folder:
            files = [Path(folder) / name for name in ("正文.md", "题解.tex")]
            command = [sys.executable, str(SCRIPT), *files]
            files[0].write_text("正文（时间为 01:50）。", encoding="utf-8")
            original = "题解。\n先记录初态" + STAMP + "，再执行操作。"
            files[1].write_text(original, encoding="utf-8-sig")
            result = subprocess.run(command, capture_output=True, encoding="utf-8")
            self.assertEqual(result.returncode, 1)
            self.assertIn("题解.tex:2:", result.stdout)
            self.assertIn(STAMP, result.stdout)
            self.assertEqual(files[1].read_text(encoding="utf-8-sig"), original)
            files[1].write_text("先记录初态，再执行操作。\n\n来源：" + STAMP, encoding="utf-8")
            self.assertEqual(subprocess.run(command, capture_output=True).returncode, 0)
