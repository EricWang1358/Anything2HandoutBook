"""Run the shared edit and matched follow-up edits for the review experiment."""

import argparse
import hashlib
import re
import uuid
from pathlib import Path

from build_review import build
from run_pair import ROOT, TOPICS, call, read, reader_text, write_json


BASE = ROOT / "审阅增益配对试验"
CASES = {
    "N6": ("go", "A", "R3", "J6", "F4"),
    "T3": ("go-hy4", "A", "P8", "D7", "V2"),
    "L8": ("go", "B", "E5", "H9", "K2"),
    "K7": ("go-hy4", "B", "C1", "W8", "G6"),
}
ORIGINAL = ROOT / "正式配对"
BRIEF = (
    "交付完整中文 Markdown 讲义，保留有价值的原文，按证据补齐并修正。"
    "读者会阅读 Java 类、方法、if 分支，并会编译单文件。正文至少三个接续小节，"
    "包含可定位的补读、对照图或表、一个完整单文件 Lab.java、可复制的 javac -encoding UTF-8 Lab.java 和 java Lab、"
    "短练、独立题卷及独立解析和给分依据。主程序使用 JDK 标准库和本地内存，可直接默认运行；"
    "关键承诺逐个核对，错误断言应使程序退出非零。用可确定的绝对期望和非等价反例，"
    "区分课件原意与教学设定。实际运行由编辑在本机进行，文中的尚未运行输出写作预期。"
    "输出从 # 标题开始，正文、完整程序、完整题卷和解析齐备后，才写单独一行 <!-- 正文结束 -->。"
    "不要在读者稿展示提示词、评审流程、评审意见、实验身份或他人评分。"
)


def first_review(case, topic):
    name = "盲审-书店.md" if topic == "A" else "盲审-租赁.md"
    report = read(ORIGINAL / name)
    found = re.search(rf"^## {case}\s*\n(.*?)(?=^## |\Z)", report, flags=re.M | re.S)
    if found is None:
        raise ValueError(f"缺少 {case} 的冻结首评")
    return found[1].strip()


def write_stage(case, stage):
    backend, topic, shared, control, treated = CASES[case]
    record = BASE / "编辑记录" / case / stage
    record.mkdir(parents=True, exist_ok=True)
    baseline = ORIGINAL / "盲审包" / case / "讲义.md"
    facts = read(ROOT / TOPICS[topic])
    review = first_review(case, topic)
    if stage == "shared":
        label = shared
        packet = BASE / "第二轮读者包" / label
        request = "根据第一轮独立意见修订下面的冻结首稿。本次只提交新的整章讲义。"
        manuscript = read(baseline)
        evidence = ""
    else:
        label = treated if stage == "second" else control
        packet = BASE / "终审盲包" / label
        request = "对共同返修稿再做一次完整自检和修订。优先修会影响作答、复现和技术结论的问题。"
        manuscript = read(BASE / "第二轮读者包" / shared / "讲义.md")
        evidence = "\n\n共同的刊载实验实测\n" + read(BASE / "本机证据" / f"{shared}.md")
        if stage == "second":
            opinion = BASE / "第二轮意见" / f"{shared}.md"
            evidence += "\n\n第二位独立审阅者的实测反馈\n" + read(opinion)
    message = f"{request}\n\n{BRIEF}\n\n课件事实\n{facts}\n\n第一轮独立意见\n{review}{evidence}\n\n待修稿件\n{manuscript}"
    raw = record / "原始响应.md"
    if not raw.exists():
        messages = [
            {"role": "system", "content": "你负责中文工程教材的完整修订。"},
            {"role": "user", "content": message},
        ]
        content = call(messages, backend, "ses_" + uuid.uuid4().hex, None, record, "正文")
        raw.write_text(content, encoding="utf-8")
    packet.mkdir(parents=True, exist_ok=True)
    (packet / "讲义.md").write_text(reader_text(read(raw)), encoding="utf-8")
    (BASE / "编辑记录" / label).mkdir(parents=True, exist_ok=True)
    try:
        build(packet, BASE, paper_breaks=True)
    except RuntimeError as error:
        (record / "导出失败.txt").write_text(str(error), encoding="utf-8")
    paths = [raw, *sorted(path for path in packet.iterdir() if path.is_file())]
    write_json(record / "冻结哈希.json", {path.relative_to(BASE).as_posix(): hashlib.sha256(path.read_bytes()).hexdigest() for path in paths})


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("case", choices=sorted(CASES))
    parser.add_argument("stage", choices=("shared", "control", "second"))
    args = parser.parse_args()
    write_stage(args.case, args.stage)


if __name__ == "__main__":
    main()
