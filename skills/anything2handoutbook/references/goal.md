# 完整讲义的 /goal

动笔前固定每个交付物和它的放行记录。每轮用独立评审发现具体问题，定点返修，再让独立评审检查当前整稿。六维均分至少 9、每维至少 8，适用教法项得 2 分。题卷、关键结论和最终阅读版的验收都按 [放行规约](release.md) 执行。

## 固定完成条件

```text
python path/to/check_goal_release.py check --root /path/to/book --require ch02.release.json ch02_final.pdf --require ch03.release.json ch03_final.pdf
```

把上面的命令写进目标文本。每组 `--require` 指定一个放行记录及其必须包含的成品。每章和每种必交成品各加一组，路径相对 `--root`。检查会重验实际文件和对应评审记录，任一不通过时以非零退出。即使记录写了更低的评分线，完整讲义目标仍按 9 和 8 的最低门槛校验。

> /goal 用 anything2handoutbook 把本次指定章节修到达标。先独立审阅冻结稿，按证据返修，再换未参与写作的独立评审检查最新整章。两轮起步。每次校验失败时处理具体缺口并重新送审。所有必交成品的放行命令退出 0 后才标记完成。遇到确实无法推进的外部阻塞，报告具体证据和恢复条件。

## Codex 在标记完成前自动检查

把下面的配置放在**专用于这组目标的工作目录**的 `.codex/hooks.json`，替换脚本路径、项目根目录和交付清单。这个目录里的模型完成请求共用同一份清单。实际书稿仍可放在 `--root` 指定的目录。

```json
{
  "hooks": {
    "PreToolUse": [
      {
        "matcher": "^update_goal$",
        "hooks": [
          {
            "type": "command",
            "command": "python3 -X utf8 /absolute/path/to/check_goal_release.py codex-hook --root /absolute/path/to/book --require ch02.release.json ch02_final.pdf --require ch03.release.json ch03_final.pdf",
            "statusMessage": "Checking final handout artifacts"
          }
        ]
      }
    ]
  }
}
```

Windows 配置中使用可用的 `python.exe`，带空格的脚本或数据路径加双引号并按 JSON 转义。从该工作目录新开聊天，按 Codex 的项目与检查信任提示确认，再使用 `/goal`。在 `/hooks` 或桌面端「设置 → Hooks」可核对该定义已启用且受信任。这个同步检查拦截模型调用 `update_goal(complete)`。失败原因会返回给模型继续返修。用户照常管理暂停、恢复和清除。没有加载该检查的平台可执行同一个 `check` 命令，把输出作为人工或上层控制器的完成依据。
