"""Compare full chapter rewrites with locally applied exact-text edits."""

import argparse
import hashlib
import json
import re
import uuid

from build_review import build
from run_pair import ROOT, TOPICS, call, read, reader_text, write_json


BASE = ROOT / "定点返修配对试验"
FROZEN = ROOT / "审阅增益配对试验" / "终审盲包"
CASES = {
    "V2": (
        "go-hy4", "A", {"full": "S4", "targeted": "N7"},
        "原稿的拒付状态断言已能发现把 REJECTED 改成 ACCEPTED。请保留该验收。"
        "原稿还宣称能发现写单时点变动，但只看结束时的净增量。即使先写入再请求、"
        "拒付时回滚并还原订单号，原程序仍通过。请在可控网关的 request 调用当下观察"
        "该次相同订单存储的状态，同时核对调用前后；对正常和故意改坏输入给出可复现入口。"
        "保留不同来源的权限与伙伴仅浏览的边界。对五项短练补独立于正式卷的自验入口与简解，"
        "尤其是交换会员与出版判断后，访客 B2 卡付的状态、理由、订单与调用增量。"
        "检查每题给分之和与题卷总分，核对卡付图与入门补读、实验后的阅读路线。"
        "正式卷至少保留一道未提前演示结果的改条件题。",
    ),
    "K2": (
        "go", "B", {"full": "B6", "targeted": "M8"},
        "当前原稿止于金额格式说明半句，缺独立题卷、解析与评分，先完成所有缺失的读者内容。"
        "保留 V1 内联、V2 提炼、V3 移动的区别，保留默认环境与 Locale.ROOT。"
        "原来 --step1 只跑三天新片的课件套餐；只在 V2 把新片加分门槛从 >= 2 改为 >= 3 后，"
        "--step1 仍成功，默认入口却失败。请补实际两天边界以及绝对期望，用只含相关版本的"
        "独立入口验证 --step1 和 --step2，并使命令说明、实际断言、题解相符。"
        "题面先给一项未演示的新组合，便于独立手算并核对金额、积分和至少一个有效失败变式；"
        "短练、独立题卷和对应答案评分应能独立定位。反例改变的条件须真的改变可观察行为。"
        "区分课件与本章教学设定，拿掉读者稿中的编辑过程备注。",
    ),
}

COMMON = (
    "你在修订一章中文技术讲义，读者会 Java 类、方法、if 分支和编译单文件。"
    "保留有据可复验的技术事实、章首承接、知识前置和本章主线。交付物含完整可运行的 "
    "Lab.java、正常与改变条件的实操预期、供读者先做的短练、独立题卷、相应答案和给分依据。"
    "给实际可复制的 javac -encoding UTF-8 Lab.java 与 java Lab 命令。"
    "只用 JDK 标准库和本地内存。实际执行由本机评审，未执行的写作预期。"
    "满足六维均分至少 9、单维至少 8，所有适用教法项均通过。正文不暴露评审过程。"
)
FORMAT = {
    "full": (
        "一次提交完整的修订后 Markdown 章稿，包含所有将被刊载的内容与代码。"
        "从 # 标题开始。核对正文和所有答案完整后，单独一行写 <!-- 正文结束 -->。"
    ),
    "targeted": (
        '只提交 JSON 对象 {"edits":[{"old":"唯一旧文本","new":"替换后文本"}]}。'
        "每段 old 必须与稿件逐字匹配且只出现一次，可从旧稿选唯一锚点及附近必要内容。"
        "多处替换均以原始稿为基线，不得交叉。补缺文件或段落时，把唯一的末尾旧文本"
        "替换成修好的该段和全部需要追加的内容。只输出需要变化的片段，"
        "原有完整代码块可以局部改动。所有题面和解析要完整，保留需要读者先练习的分隔。"
    ),
}


def revised_text(source, raw):
    data = raw.strip()
    fence = re.fullmatch(r"```(?:json)?\s*\n(.*?)\n```", data, re.S | re.I)
    payload = json.loads(fence[1] if fence else data)
    edits = payload["edits"]
    if not isinstance(edits, list) or not edits:
        raise ValueError("需至少一项非空替换")
    spans = []
    for edit in edits:
        before, after = edit["old"], edit["new"]
        if not before or before == after or source.count(before) != 1:
            raise ValueError(f"旧文本没有唯一命中或没有改动：{before[:100]!r}")
        start = source.index(before)
        spans.append((start, start + len(before), after))
    spans.sort()
    end = 0
    parts = []
    for start, stop, after in spans:
        if start < end:
            raise ValueError("替换区间交叉")
        parts.extend((source[end:start], after))
        end = stop
    parts.append(source[end:])
    return "".join(parts), len(source) - sum(stop - start for start, stop, _ in spans)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("case", choices=tuple(CASES))
    parser.add_argument("mode", choices=tuple(FORMAT))
    args = parser.parse_args()
    backend, topic, labels, brief = CASES[args.case]
    label = labels[args.mode]
    record = BASE / "编辑记录" / label
    record.mkdir(exist_ok=True, parents=True)
    packet = BASE / "盲审包" / label
    packet.mkdir(exist_ok=True, parents=True)
    source_file = FROZEN / args.case / "讲义.md"
    source = read(source_file)
    content = (
        f"{COMMON}\n\n返修任务\n{brief}\n\n输出方式\n{FORMAT[args.mode]}"
        f"\n\n课件事实\n{read(ROOT / TOPICS[topic])}\n\n冻结候审稿\n{source}"
    )
    messages = [
        {"role": "system", "content": "你负责中文工程教材的修订。"},
        {"role": "user", "content": content},
    ]
    raw_file = record / "原始返回.md"
    if not raw_file.exists():
        result = call(messages, backend, "ses_" + uuid.uuid4().hex, None, record, "返修")
        raw_file.write_text(result, encoding="utf-8")
    raw = read(raw_file)
    meta = json.loads(read(record / "返修-metrics.json"))
    status = {"finish": meta["finish_reason"], "base_chars": len(source)}
    if args.mode == "targeted":
        try:
            combined, retained = revised_text(source, raw)
            status.update(applied=True, retained_chars=retained)
        except (ValueError, KeyError, TypeError) as exc:
            combined = source
            status.update(applied=False, reason=str(exc))
    else:
        combined = reader_text(raw)
        status["end_marker"] = "<!-- 正文结束 -->" in raw
    write_json(record / "合并记录.json", status)
    (packet / "讲义.md").write_text(combined.strip() + "\n", encoding="utf-8")
    try:
        build(packet, BASE, paper_breaks=True)
    except (ValueError, RuntimeError) as exc:
        (record / "导出错误.txt").write_text(str(exc), encoding="utf-8")
    files = [source_file, raw_file, *sorted(packet.iterdir())]
    write_json(record / "冻结哈希.json", {
        file.relative_to(ROOT).as_posix(): hashlib.sha256(file.read_bytes()).hexdigest()
        for file in files if file.is_file()
    })


if __name__ == "__main__":
    main()
