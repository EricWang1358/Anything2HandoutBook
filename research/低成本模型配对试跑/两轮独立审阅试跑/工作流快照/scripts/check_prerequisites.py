"""Validate the locations and reading order of a reviewed prerequisite inventory."""

import argparse
import json
from pathlib import Path


def check(inventory, root):
    documents = inventory["documents"]
    if not documents or len(documents) != len(set(documents)):
        raise ValueError("documents must list each document once, in reading order")
    lines = {
        name: (root / name).read_text(encoding="utf-8-sig").splitlines()
        for name in documents
    }
    order = {name: index for index, name in enumerate(documents)}

    def locate(item):
        name = item["document"]
        line = item["line"]
        column = item.get("column", 1)
        if name not in lines or type(line) is not int or not 1 <= line <= len(lines[name]):
            raise ValueError(f"invalid location: {name}:{line}")
        if type(column) is not int or not 1 <= column <= len(lines[name][line - 1]) + 1:
            raise ValueError(f"invalid column: {name}:{line}:{column}")
        return order[name], line, column

    known = inventory.get("known", {})
    if any(not ability.strip() for ability in known.values()):
        raise ValueError("known concepts must describe a reader ability")

    introduced = {}
    for concept, entry in inventory.get("introduced", {}).items():
        if not entry["evidence"].strip():
            raise ValueError(f"{concept}: missing evidence for the introduction")
        introduced[concept] = locate(entry)

    uses = inventory["uses"]
    if not uses:
        raise ValueError("uses must list the first use of each reviewed concept")
    errors = []
    for use in uses:
        concept = use["concept"]
        location = locate(use)
        where = f'{use["document"]}:{use["line"]}'
        if not concept.strip():
            raise ValueError(f"{where}: empty concept")
        if "scaffold" in use:
            if not use["scaffold"].strip():
                errors.append(f"{where}: explain how to use the {concept} scaffold")
            continue
        if concept in known:
            continue
        if concept not in introduced:
            errors.append(f"{where}: missing prerequisite {concept}")
        elif introduced[concept] >= location:
            errors.append(f"{where}: {concept} is introduced at or after its use")
    return errors, len(uses)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("inventory", type=Path)
    parser.add_argument("--root", type=Path, help="base directory for document paths")
    args = parser.parse_args()
    try:
        inventory = json.loads(args.inventory.read_text(encoding="utf-8-sig"))
        errors, count = check(inventory, args.root or args.inventory.parent)
    except (OSError, UnicodeError, ValueError, TypeError, KeyError, AttributeError) as error:
        parser.error(str(error))
    if errors:
        print("\n".join(errors))
        return 1
    print(f"{count} recorded uses have a valid prerequisite or scaffold.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
