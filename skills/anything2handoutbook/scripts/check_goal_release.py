"""Validate selected artifacts before Codex can complete a handout goal."""

import argparse
import json
from pathlib import Path
import sys

from check_release import assess, file_path, read_json


def check_targets(root, targets):
    grouped = {}
    for record_name, artifact_name in targets:
        record_path = file_path(root, record_name)
        artifact_path = file_path(root, artifact_name)
        grouped.setdefault(record_path, set()).add(artifact_path)

    problems = []
    for record_path, required in grouped.items():
        try:
            record = read_json(record_path)
            workspace = record_path.parent
            delivered = {file_path(workspace, name) for name in record["delivery"]["files"]}
            issues = [
                f"Expected artifact missing from delivery: {path.relative_to(root)}"
                for path in sorted(required - delivered)
            ]
            issues.extend(assess(workspace, record, score_floor=(9, 8)))
        except (ValueError, OSError, AttributeError, KeyError, TypeError, RuntimeError) as error:
            issues = [str(error)]
        problems.extend(f"{record_path.relative_to(root)}: {issue}" for issue in issues)
    return problems


def is_completion_request(payload):
    if payload.get("hook_event_name") != "PreToolUse":
        return False
    if payload.get("tool_name", "").rsplit(".", 1)[-1] != "update_goal":
        return False
    return payload["tool_input"]["status"] == "complete"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("mode", choices=("check", "codex-hook"))
    parser.add_argument("--root", type=Path, required=True)
    parser.add_argument("--require", nargs=2, action="append", required=True,
                        metavar=("RELEASE_JSON", "ARTIFACT"))
    args = parser.parse_args()
    hook = args.mode == "codex-hook"
    try:
        if hook and not is_completion_request(json.load(sys.stdin)):
            return 0
        problems = check_targets(args.root.resolve(), args.require)
    except (ValueError, OSError, AttributeError, KeyError, TypeError, RuntimeError) as error:
        problems = [str(error)]

    if problems:
        reason = "\n".join(["HANDOUT GOAL BLOCKED BY RELEASE CHECK", *(f"- {p}" for p in problems)])
        if hook:
            print(json.dumps({"hookSpecificOutput": {
                "hookEventName": "PreToolUse",
                "permissionDecision": "deny",
                "permissionDecisionReason": reason,
            }}))
            return 0
        print(reason, file=sys.stderr)
        return 1
    if not hook:
        print("ALL REQUIRED HANDOUTS PASSED RELEASE CHECK")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
