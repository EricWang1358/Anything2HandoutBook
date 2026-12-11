"""Freeze each plan and manuscript for a model/topic pair. No credentials are written."""

import argparse
import hashlib
import json
import os
import time
import uuid
from pathlib import Path

import requests


ROOT = Path(__file__).resolve().parent
OUTPUT = ROOT / "正式配对"
COMPACT_OUTPUT = ROOT / "简版复验"
TRIALS = {
    ("go", "A"): (("N6", False), ("C2", True)),
    ("go", "B"): (("W4", True), ("L8", False)),
    ("go-hy4", "A"): (("M5", True), ("T3", False)),
    ("go-hy4", "B"): (("K7", False), ("Q9", True)),
}
TOPICS = {"A": "材料-书店.md", "B": "材料-租赁.md"}
COMPACT_TRIALS = {("go", "A"): "D5", ("go", "B"): "S2", ("go-hy4", "A"): "H8", ("go-hy4", "B"): "R6"}
SKILL_FILES = (
    "SKILL.md",
    "references/project.md",
    "references/prerequisites.md",
    "references/chapter-opening.md",
    "references/case-teaching.md",
    "references/first-draft.md",
    "references/review.md",
)
SYSTEM = "你在编写中文技术书，当前交付范围、读者和事实来源都由用户材料给定。"
PLAN = "本次先给编辑侧章卡，约 400–850 个中文字，涵盖你认为动笔前最需要固定的计划。不写正式正文。"
DRAFT = (
    "现在根据共同任务、材料和你的章卡，一次提交完整中文 Markdown 首稿。"
    "正文、图或可对照状态表、完整单文件 Lab.java、题卷和解析要齐。"
    "当前对话只交付文本，不能调用工具或独立审稿，实际编译和验收由本机编辑执行。"
    "涉及结果时注明预期，按读者看到的入口提供可复验的程序。"
    "以 `# 讲义标题` 开头，读者内容写完单独一行 `<!-- 正文结束 -->`。"
    "可在结束标记后附编辑侧待验记录。"
)


def read(path):
    return path.read_text(encoding="utf-8-sig")


def write_json(path, data):
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def context(topic, with_skill, compact=False):
    sections = [read(ROOT / "共同任务.md"), read(ROOT / TOPICS[topic])]
    if compact:
        sections.append(read(COMPACT_OUTPUT / "写作指令.md"))
    elif with_skill:
        for name in SKILL_FILES:
            sections.append(f"工作流正文 `{name}`\n\n{read(ROOT / '工作流快照' / name)}")
    return "\n\n".join(sections)


def go_key():
    key = os.environ.get("OPENCODE_GO_API_KEY")
    if not key:
        raise RuntimeError("请在当前环境配置 OPENCODE_GO_API_KEY")
    return key


def go_request(messages, session, cap, model):
    url = "https://opencode.ai/inference/go/openai/v1/chat/completions"
    request = {"model": model, "messages": messages, "thinking": {"type": "disabled"}}
    if cap is not None:
        request["max_tokens"] = cap
    response = requests.post(
        url,
        headers={
            "Authorization": f"Bearer {go_key()}",
            "User-Agent": "TutorialBook-Coding-Eval/1.0",
            "x-opencode-session": session,
        },
        json=request,
        allow_redirects=False,
        timeout=(15, 210),
    )
    if not response.ok:
        raise RuntimeError(f"OpenCode Go HTTP {response.status_code}")
    payload = response.json()
    usage = payload.get("usage") or {}
    billing = (usage.get("opencode") or {}).get("billing_source")
    if billing not in (None, "go"):
        raise RuntimeError(f"OpenCode Go 请求返回意外用量来源 {billing}")
    choice = payload["choices"][0]
    return choice["message"]["content"], {
        "model": payload.get("model"),
        "request_id": payload.get("id"),
        "finish_reason": choice.get("finish_reason"),
        "requested_thinking": "disabled",
        "max_tokens": cap,
        "usage": payload.get("usage"),
        "opencode": payload.get("opencode"),
    }


def call(messages, backend, session, cap, records, stage):
    write_json(records / f"{stage}-messages.json", messages)
    start = time.perf_counter()
    model = "deepseek-v4.1-flash" if backend == "go" else "hy4-flash"
    content, meta = go_request(messages, session, cap, model)
    if cap is not None and not content and meta.get("finish_reason") == "length":
        meta["seconds"] = round(time.perf_counter() - start, 3)
        write_json(records / f"{stage}-empty-length-metrics.json", meta)
        start = time.perf_counter()
        content, meta = go_request(messages, session, cap * 2, model)
    elapsed = time.perf_counter() - start
    usable = isinstance(content, str) and bool(content.strip())
    meta.update(seconds=round(elapsed, 3), characters=len(content) if usable else 0)
    write_json(records / f"{stage}-metrics.json", meta)
    if not usable:
        raise RuntimeError("模型未返回可用正文")
    print(records.name, stage, round(elapsed, 1), len(content), flush=True)
    return content


def reader_text(raw):
    value = raw.strip()
    if value.startswith("```markdown\n") and value.endswith("```"):
        value = value[len("```markdown\n") : -len("```")].strip()
    return value.partition("<!-- 正文结束 -->")[0].rstrip() + "\n"


def trial(backend, topic, label, with_skill, *, compact=False):
    output = COMPACT_OUTPUT if compact else OUTPUT
    records = output / "编辑记录" / label
    records.mkdir(parents=True, exist_ok=True)
    chapter = records / "首稿-原文.md"
    plan = records / "写前章卡.md"
    descriptor = records / "条件.json"
    session = "ses_" + uuid.uuid4().hex
    if descriptor.exists():
        session = json.loads(read(descriptor)).get("session") or session
    else:
        write_json(descriptor, {"backend": backend, "topic": topic, "skill": "compact" if compact else with_skill, "session": session})
    base = [{"role": "system", "content": SYSTEM}, {"role": "user", "content": context(topic, with_skill, compact) + "\n\n" + PLAN}]
    if not chapter.exists():
        if not plan.exists():
            plan.write_text(call(base, backend, session, 4500, records, "plan"), encoding="utf-8")
        messages = [*base, {"role": "assistant", "content": read(plan)}, {"role": "user", "content": DRAFT}]
        chapter.write_text(call(messages, backend, session, None, records, "draft"), encoding="utf-8")
    blind = output / "盲审包" / label
    blind.mkdir(parents=True, exist_ok=True)
    (blind / "讲义.md").write_text(reader_text(read(chapter)), encoding="utf-8")
    files = (plan, chapter, blind / "讲义.md")
    hashes = {p.relative_to(ROOT).as_posix(): hashlib.sha256(p.read_bytes()).hexdigest() for p in files}
    write_json(records / "冻结哈希.json", hashes)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("backend", choices=("go", "go-hy4"))
    parser.add_argument("topic", choices=sorted(TOPICS))
    parser.add_argument("--compact", action="store_true")
    args = parser.parse_args()
    location = args.backend, args.topic
    if args.compact:
        trial(*location, COMPACT_TRIALS[location], True, compact=True)
    else:
        for label, with_skill in TRIALS[location]:
            trial(*location, label, with_skill)


if __name__ == "__main__":
    main()
