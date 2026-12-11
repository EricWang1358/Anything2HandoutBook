"""Recheck the model with one bounded Java repair task after both arms freeze."""

import argparse
import re
import uuid

from run_pair import call, read
from run_targeted_revision import BASE


TASKS = {
    "N7": (
        "go-hy4",
        "只修订单写入时点的断言。同一会员使用同样的 B1、source 和 CARD 参数先合法"
        "购买一次、再合法购买一次，应新增两条订单并分别调用网关。现在第二次被"
        " sameOrderPresent 误判。用当前请求入口的存储条数作该次独立基线，调用网关"
        "当下由可控依赖观察同一存储的条数。保留正常与拒付状态断言及正文依赖的输出。"
        "把拒付路径临时改成调用网关前先写单、拒付再撤回并还原编号时，时点断言必须失败。",
    ),
    "M8": (
        "go",
        "只修两个分步入口。正常默认、--step1、--step2 均通过，但只将 V2 的新片额外"
        "积分条件从 >= 2 改为 >= 3 后，--step1 仍报成功。每个分步入口保留原套餐，"
        "增加新片2天的真实 statement() 边界和独立绝对期望（600 分、2 积分），只执行"
        "它相关的两个版本。只改 V2 门槛后，--step1、--step2 及默认入口均非零退出，"
        "原样均零退出。保留其他行为和成功标记。",
    ),
}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("label", choices=tuple(TASKS))
    args = parser.parse_args()
    backend, task = TASKS[args.label]
    source = BASE / "盲审包" / args.label / "Lab.java"
    destination = BASE / "单文件复验" / args.label
    destination.mkdir(exist_ok=True, parents=True)
    messages = [
        {"role": "system", "content": "你负责单文件 Java 教学实验的定点返修，按原结构交付。"},
        {
            "role": "user",
            "content": (
                task + "\n\n只输出修改后可编译的完整 Lab.java，可用一个 java 代码块包裹。"
                "使用 JDK 标准库和本地内存。\n\n" + read(source)
            ),
        },
    ]
    raw = destination / "原始返回.txt"
    if not raw.exists():
        raw.write_text(call(messages, backend, "ses_" + uuid.uuid4().hex, None, destination, "源码修复"), encoding="utf-8")
    output = read(raw).strip()
    match = re.fullmatch(r"```(?:java)?\s*\n(.*?)\n```", output, re.S | re.I)
    if match:
        output = match[1]
    if "public class Lab" not in output:
        raise ValueError("没有得到完整 Lab 类")
    (destination / "Lab.java").write_text(output + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()
