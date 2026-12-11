# Anything2HandoutBook

把课件、笔记、习题、代码和项目经历编成读者能学、能做、能自验的讲义或书。可以用来学数学、化学、计算机等学科，也可以整理项目讲义和岗位笔试、面试材料。

## 使用 Skill

把 [anything2handoutbook](skills/anything2handoutbook/) 整个目录放进你的 Agent 使用的技能目录，或在对话中直接让它读取 [SKILL.md](skills/anything2handoutbook/SKILL.md)。在 AGY 中调用 `/anything2handoutbook`。给出目标读者、已有材料、读完要做成的一件事，以及这次要交提纲、样节还是完整章。

同时写明读者拿到的是单文件 PDF，还是讲义和固定版本的配套源码。两种交付分别按 [内容覆盖与读者包](skills/anything2handoutbook/references/project.md#读者拿到的材料与内容范围) 定章卡，再按 [实际阅读格式](skills/anything2handoutbook/references/first-draft.md#把实际阅读格式做出来) 实走验收。

| 入口 | 可以这样说 |
| --- | --- |
| **做** | 把这份课件和习题写成一章数学讲义。定前置和章卡，交正文、习题、解答和阅读版。 |
| **审** | 审这份 PDF。按题面独立做题、复查关键结论，给页码、细评分和放行判断。 |
| **修** | 按这份审阅意见修当前章。复验有歧义的题面、实验和最终导出。 |
| **润色** | 润色这一节的中文。保留事实、推理、代码和作者语气。 |

完整长章和需要多轮整改的稿子，推荐用 `/goal` 固定完成条件，并用独立子代理控稿。

> /goal 用 anything2handoutbook 把这些材料编成一章完整讲义。固定读者任务和验收线。请未参与写作的独立子代理审冻结首稿，按意见返修后换一个独立子代理复审。两轮起步，继续迭代到最终成品通过放行检查。每道题保留独立作答与歧义检查，关键结论有区分性证据，最终成品有实走记录。六维均分至少 9、每维至少 8、所有适用教法项为 2，无待核项或实质问题。交正文、验证材料、题卷、解析、最终阅读版和各轮评审原件。

完整稿的 [放行规约](skills/anything2handoutbook/references/release.md) 提供证据格式和校验命令。用 [Codex 完成前检查](skills/anything2handoutbook/references/goal.md) 可让 `update_goal(complete)` 在实际放行失败时被拦截。

[完整手册 PDF](docs/technical-book-workflow.pdf) · [LaTeX 源码](docs/technical-book-workflow.tex) · [盲评提示词与 30 个评分点](skills/anything2handoutbook/references/blind-review.md)

## 论文与研究

- [《技术讲义写作工作流的工程实验》PDF](research/工程论文/paper.pdf) · [论文源码和复跑说明](research/工程论文/README.md)
- [写作工作流的上游调研](research/开源调研.md) · [SWE5006 的十项教法与证据](research/SWE5006实录与课件对照.md)
- [历次对照、匿名稿、盲评及运行记录](research/README.md)

现有对照主要使用软件工程与编程材料。四对 Java 章稿中，增加第二轮独立反馈后，实质缺陷从 18 项降到 6 项。另一轮同稿双评中，细评分复核改变了小样本的均分排序，四份候审稿仍未达交付线。完整长章的稳定通过率仍需端到端对照数据。 [审阅增益](research/低成本模型配对试跑/审阅增益配对试验/对照结果.md) · [同稿双评](research/低成本模型配对试跑/定点返修配对试验/评分复核.md)
