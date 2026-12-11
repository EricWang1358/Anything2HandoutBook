"""Check the frozen materials and summarize two independent ten-item reviews."""

import argparse
import csv
import hashlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent
ITEMS = tuple(str(n) for n in range(1, 11))
MANUSCRIPTS = ("K", "L", "M", "N")
PAIRS = (("教室预约", "K", "L"), ("文章导出", "N", "M"))


def verify_conditions():
    with (ROOT / "条件清单.tsv").open(encoding="utf-8", newline="") as manifest:
        rows = list(csv.DictReader(manifest, delimiter="\t"))
    for row in rows:
        path = ROOT / "条件" / f"规程 {row['condition']}" / row["path"]
        assert hashlib.sha256(path.read_bytes()).hexdigest() == row["sha256"], path
    print(f"核对 {len(rows)} 个规程文件的冻结校验值")


def verify_manuscripts():
    with (ROOT / "稿件与材料清单.tsv").open(encoding="utf-8", newline="") as manifest:
        rows = list(csv.DictReader(manifest, delimiter="\t"))
    for row in rows:
        path = ROOT / row["path"]
        assert hashlib.sha256(path.read_bytes()).hexdigest() == row["sha256"], path
    print(f"核对 {len(rows)} 个材料与首稿文件的冻结校验值")


def read_scores(path):
    with path.open(encoding="utf-8-sig", newline="") as file:
        reader = csv.DictReader(file, delimiter="\t")
        assert reader.fieldnames == ["稿件", *ITEMS, "repro"], path
        results = {}
        for row in reader:
            code = row["稿件"]
            assert code in MANUSCRIPTS and code not in results, (path, code)
            scores = tuple(int(row[item]) for item in ITEMS)
            assert all(score in (0, 1, 2) for score in scores), (path, code, scores)
            assert row["repro"] in ("ok", "blocked"), (path, code, row["repro"])
            results[code] = (scores, row["repro"])
    assert set(results) == set(MANUSCRIPTS), (path, results.keys())
    return results


def passes(result):
    scores, repro = result
    return all(score == 2 for score in scores) and repro == "ok"


def self_test():
    complete = (2,) * 10
    missing_practice = complete[:8] + (1, 2)
    assert passes((complete, "ok"))
    assert sum(missing_practice) == 19 and not passes((missing_practice, "ok"))
    assert not passes((complete, "blocked"))
    print("门槛自测通过：全项满足、总分 19 仍阻断、满分但复现阻断")


def report(left, right, resolution):
    matching = sum(
        a == b for manuscript in MANUSCRIPTS
        for a, b in zip(left[manuscript][0], right[manuscript][0])
    )
    print(f"两位评分者逐项完全一致：{matching}/40")
    for name, baseline, treatment in PAIRS:
        print(f"\n{name}，{baseline}（P）与 {treatment}（Q）")
        for label, data in (("评阅甲", left), ("评阅乙", right), ("裁决", resolution)):
            totals = [sum(data[code][0]) for code in (baseline, treatment)]
            status = ["通过" if passes(data[code]) else "待修"
                      for code in (baseline, treatment)]
            print(f"{label}：{totals[0]}→{totals[1]}，差 {totals[1]-totals[0]:+}，"
                  f"{status[0]}→{status[1]}")
        for code in (baseline, treatment):
            scores, repro = resolution[code]
            print(f"  {code}: {' '.join(map(str, scores))}; repro={repro}")
    print("\n复现通过只表示运行入口与刊载结果核对通过。")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="只检查冻结校验值和门槛")
    args = parser.parse_args()
    verify_conditions()
    verify_manuscripts()
    self_test()
    if args.check:
        return
    ratings = ROOT / "评分"
    report(
        read_scores(ratings / "甲.tsv"),
        read_scores(ratings / "乙.tsv"),
        read_scores(ratings / "裁决.tsv"),
    )


if __name__ == "__main__":
    main()
