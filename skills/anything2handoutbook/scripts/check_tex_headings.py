"""Compare single-line LaTeX headings before and after a prose-only edit."""

import argparse
import difflib
from pathlib import Path
import re


HEADING = re.compile(
    r"^\s*\\(?:part|chapter|section|subsection|subsubsection|paragraph|subparagraph)"
    r"(?=[\s*{\[]).*"
)
VERBATIM = re.compile(r"^\s*\\(begin|end)\{(verbatim\*?|lstlisting|minted)\}")


def headings(path):
    result = []
    verbatim_environment = None
    for line in path.read_text(encoding="utf-8-sig").splitlines():
        boundary = VERBATIM.match(line)
        if verbatim_environment is not None:
            if boundary and boundary.groups() == ("end", verbatim_environment):
                verbatim_environment = None
        elif boundary and boundary[1] == "begin":
            verbatim_environment = boundary[2]
        elif HEADING.match(line):
            result.append(line.strip())
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("before", type=Path)
    parser.add_argument("after", type=Path)
    args = parser.parse_args()
    try:
        before = headings(args.before)
        after = headings(args.after)
    except (OSError, UnicodeError) as error:
        parser.error(str(error))
    if not before:
        parser.error("No single-line headings found in the baseline.")
    if before != after:
        print("\n".join(difflib.unified_diff(
            before, after, fromfile="before", tofile="after", lineterm=""
        )))
        return 1
    print(f"Headings match ({len(before)} commands).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
