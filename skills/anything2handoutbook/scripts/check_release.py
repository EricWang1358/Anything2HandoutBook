"""Freeze a chapter inventory and check its release evidence."""

import argparse
import hashlib
import json
import math
from pathlib import Path
import re
import sys


DIMENSIONS = ("teaching", "prerequisites", "accuracy", "practice", "presentation", "self_study")
ROUTE = ("prerequisite", "practice", "answer", "reproduce", "content_match")
MANDATORY_METHODS = {2, 4, 8, 9}
SHA256 = re.compile(r"[0-9a-f]{64}")
PDF_PROMPT_ZH = re.compile(
    r"^(?:先做预测[，,]再)?点击(?:展开(?:第|本|全|参考|短|答案|解析)"
    r"|核对(?:短|参考|本机|实测|答案|解析|结果))"
)
PDF_PROMPT_EN = re.compile(r"^click\s+to\s+(?:expand|reveal|check)\b", re.I)


def require(condition, message):
    if not condition:
        raise ValueError(message)


def text(value):
    return isinstance(value, str) and bool(value.strip())


def digest(value):
    return isinstance(value, str) and SHA256.fullmatch(value) is not None


def file_path(root, name):
    path = Path(name)
    candidate = (root / path).resolve()
    require(
        not path.anchor and ".." not in path.parts and candidate.is_relative_to(root),
        f"Path must stay inside the chapter workspace: {name}",
    )
    return candidate


def file_digest(path):
    sha = hashlib.sha256()
    with path.open("rb") as source:
        for chunk in iter(lambda: source.read(1024 * 1024), b""):
            sha.update(chunk)
    return sha.hexdigest()


def inventory_id(files):
    payload = json.dumps(files, ensure_ascii=False, sort_keys=True, separators=(",", ":"))
    return hashlib.sha256(payload.encode("utf-8")).hexdigest()


def snapshot(root, names):
    files = {}
    for name in names:
        key = Path(name).as_posix()
        files[key] = file_digest(file_path(root, key))
    return {"id": inventory_id(files), "files": files}


def check_snapshot(root, value, label):
    files = value["files"]
    require(isinstance(files, dict) and bool(files), f"{label}: empty file inventory")
    require(all(digest(sha) for sha in files.values()), f"{label}: invalid file SHA-256")
    require(value["id"] == inventory_id(files), f"{label}: inventory ID mismatch")
    return [
        f"{label}: changed file {name}"
        for name, expected in files.items()
        if file_digest(file_path(root, name)) != expected
    ]


def check_pdf_prompts(root, files):
    pdfs = [name for name in files if Path(name).suffix.lower() == ".pdf"]
    if not pdfs:
        return []
    try:
        import pymupdf
    except ImportError:
        return ["PDF verification requires PyMuPDF. Install it and rerun the check."]

    problems = []
    for name in pdfs:
        with pymupdf.open(file_path(root, name)) as pdf:
            if pdf.needs_pass:
                problems.append(f"PDF {name}: protected, cannot verify reader prompts")
                continue
            for page in pdf:
                targets = [link["from"] for link in page.get_links() if link["kind"]]
                targets.extend(widget.rect for widget in page.widgets() if getattr(widget, "script", None))
                for block in page.get_text("dict")["blocks"]:
                    for line in block.get("lines", []):
                        caption = "".join(span["text"] for span in line["spans"]).strip()
                        normalized = re.sub(r"\s+", "", caption)
                        is_prompt = PDF_PROMPT_ZH.match(normalized) or PDF_PROMPT_EN.match(caption)
                        if is_prompt and not any(
                            pymupdf.Rect(line["bbox"]).intersects(target) for target in targets
                        ):
                            problems.append(f"PDF {name} p{page.number + 1}: inactive reveal/check prompt")
    return problems


def check_rows(rows, expected, fields, label):
    require(isinstance(rows, dict) and set(rows) == set(expected), f"{label}: coverage mismatch")
    problems = []
    for key, row in rows.items():
        require(
            all(text(row.get(field)) for field in fields),
            f"{label}/{key}: record {', '.join(fields)}",
        )
        require(row.get("status") in ("pass", "fail", "pending"), f"{label}/{key}: invalid status")
        if row["status"] != "pass":
            problems.append(f"{label}/{key}: {row['status']} — {row[fields[-1]]}")
    return problems


def score_round(report):
    scores = report["scores"]
    require(isinstance(scores, dict) and set(scores) == set(DIMENSIONS), "Review: six dimensions required")
    totals = {}
    for dimension, points in scores.items():
        require(isinstance(points, list) and len(points) == 5, f"{dimension}: five scores required")
        values = []
        for point in points:
            score = point.get("score")
            require(
                (type(score) is int and score in (0, 1, 2)) or score == "pending",
                f"{dimension}: invalid score",
            )
            require(text(point.get("evidence")), f"{dimension}: missing score evidence")
            values.append(score)
        totals[dimension] = None if "pending" in values else sum(values)

    methods = report["methods"]
    require(isinstance(methods, list) and len(methods) == 10, "Review: ten teaching-method entries required")
    incomplete = []
    for index, point in enumerate(methods, start=1):
        score = point.get("score")
        allowed = (type(score) is int and score in (0, 1, 2)) or score == "pending"
        require(allowed or (score == "na" and index not in MANDATORY_METHODS), f"Method {index}: invalid score")
        require(text(point.get("evidence")), f"Method {index}: missing evidence or applicability reason")
        if score not in (2, "na"):
            incomplete.append(index)
    return totals, incomplete


def check_review_evidence(report, questions, claims):
    blockers = report["blockers"]
    require(isinstance(blockers, list) and all(text(item) for item in blockers), "Invalid blocker list")
    problems = [f"Open blocker: {item}" for item in blockers]
    problems += check_rows(
        report["questions"], questions, ("attempt", "alternative", "observation"), "Question",
    )
    problems += check_rows(
        report["claims"], claims, ("location", "probe", "expected", "observed"), "Claim",
    )
    return problems


def scope_ids(record, name):
    values = record[name]
    require(isinstance(values, list) and bool(values), f"Declare at least one {name} ID")
    require(all(text(value) for value in values) and len(set(values)) == len(values), f"Invalid {name} IDs")
    return values


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def assess(root, record, *, score_floor=(0, 0)):
    author = record["author"]
    require(text(author), "Author identity missing")
    draft = record["draft"]
    delivery = record["delivery"]
    problems = check_snapshot(root, draft, "Draft")
    problems += check_snapshot(root, delivery, "Delivery")

    questions = scope_ids(record, "questions")
    claims = scope_ids(record, "claims")
    rounds = record["reviews"]
    require(isinstance(rounds, list) and len(rounds) >= 2, "At least two independent review files required")
    reviewers = {author.strip().casefold()}
    review_paths = set()
    for index, path in enumerate(rounds, start=1):
        resolved = file_path(root, path)
        require(resolved not in review_paths, f"Review file reused: {path}")
        review_paths.add(resolved)
        report = read_json(resolved)
        reviewer = report["reviewer"]
        require(text(reviewer) and reviewer.strip().casefold() not in reviewers, f"Review identity reused: {reviewer}")
        reviewers.add(reviewer.strip().casefold())
        require(digest(report["draft_id"]), f"{path}: missing frozen draft ID")
        totals, incomplete_methods = score_round(report)
        if index < len(rounds):
            require(report["questions"] and report["claims"], f"{path}: missing question or claim evidence")
            check_review_evidence(report, report["questions"], report["claims"])

    require(report["draft_id"] == draft["id"], "Latest review is for a different draft")
    if incomplete_methods:
        problems.append(f"Teaching methods below release bar: {incomplete_methods}")
    if any(total is None for total in totals.values()):
        problems.append("Score pending verification")
    else:
        minimum_average = record.get("minimum_average", 9)
        minimum_dimension = record.get("minimum_dimension", 8)
        for value in (minimum_average, minimum_dimension):
            require(type(value) in (int, float) and math.isfinite(value) and 0 <= value <= 10, "Invalid score threshold")
        minimum_average = max(minimum_average, score_floor[0])
        minimum_dimension = max(minimum_dimension, score_floor[1])
        if sum(totals.values()) < minimum_average * len(DIMENSIONS) or min(totals.values()) < minimum_dimension:
            problems.append(f"Scores below release bar: {totals}")

    problems += check_review_evidence(report, questions, claims)

    route = read_json(file_path(root, record["reader_check"]))
    reader = route["reader"]
    require(text(reader) and reader.strip().casefold() != author.strip().casefold(), "Final reader must be independent")
    require(route["draft_id"] == draft["id"], "Reader check references a different draft")
    require(route["delivery_id"] == delivery["id"], "Reader check references a different delivery")
    problems += check_rows(route["steps"], ROUTE, ("location", "action", "observation"), "Reader route")
    problems += check_pdf_prompts(root, delivery["files"])
    return problems


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    freeze = commands.add_parser("freeze", help="Print hashes for the listed workspace files")
    freeze.add_argument("--root", type=Path, default=Path.cwd())
    freeze.add_argument("files", nargs="+")
    check = commands.add_parser("check", help="Check the record relative to its parent directory")
    check.add_argument("record", type=Path)
    args = parser.parse_args()
    try:
        if args.command == "freeze":
            frozen = snapshot(args.root.resolve(), args.files)
            print(json.dumps(frozen, ensure_ascii=False, indent=2))
            return 0
        root = args.record.resolve().parent
        problems = assess(root, read_json(args.record))
    except (ValueError, OSError, AttributeError, KeyError, TypeError, RuntimeError) as error:
        print(f"RELEASE BLOCKED: {error}", file=sys.stderr)
        return 1
    if problems:
        print("RELEASE BLOCKED", file=sys.stderr)
        for problem in problems:
            print(f"- {problem}", file=sys.stderr)
        return 1
    print("RELEASE EVIDENCE ACCEPTED")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
