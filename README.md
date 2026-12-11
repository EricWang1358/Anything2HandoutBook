# Anything2HandoutBook

把课件、笔记、习题、代码和项目经历编成读者能学、能做、能自验的讲义或书。可以用来学数学、化学、计算机等学科，也可以整理项目讲义和岗位笔试、面试材料。

## 使用 Skill

把 [technical-book-workflow](skills/technical-book-workflow/) 整个目录放进你的 Agent 使用的技能目录，或在对话中直接让它读取 [SKILL.md](skills/technical-book-workflow/SKILL.md)。目录里的参考文档和脚本与入口一起使用。给出目标读者、已有材料、读完要做成的一件事，以及这次要交提纲、样节还是完整章。

> 用 technical-book-workflow 处理我给的材料。先列两套有实质差异的目录，确定前置和章卡，再试写一节。交正文、可复跑实验、独立题卷和解析。

完整长章可以把放行设成持续工作的完成条件。

> /goal 用 technical-book-workflow 把这些材料编成一章完整讲义。固定读者任务和验收线，至少做两轮独立审阅。每次未达标就按证据定点返修，把最新整章送进下一轮独立审阅，直到最终版通过。六维均分至少 9、每维至少 8、所有适用教法项为 2，无待核项或实质问题。交正文、学科验证材料、题卷、解析及给分依据、最终阅读版和各轮审阅记录。

[完整手册 PDF](docs/technical-book-workflow.pdf) · [LaTeX 源码](docs/technical-book-workflow.tex) · [盲评提示词与 30 个评分点](skills/technical-book-workflow/references/blind-review.md)

## 论文与研究

- [《技术讲义写作工作流的工程实验》PDF](research/工程论文/paper.pdf) · [论文源码和复跑说明](research/工程论文/README.md)
- [写作工作流的上游调研](research/开源调研.md) · [SWE5006 的十项教法与证据](research/SWE5006实录与课件对照.md)
- [历次对照、匿名稿、盲评及运行记录](research/README.md)

现有对照主要使用软件工程与编程材料。四对 Java 章稿中，增加第二轮独立反馈后，实质缺陷从 18 项降到 6 项。另一轮同稿双评中，细评分复核改变了小样本的均分排序，四份候审稿仍未达交付线。完整长章的稳定通过率仍需端到端对照数据。 [审阅增益](research/低成本模型配对试跑/审阅增益配对试验/对照结果.md) · [同稿双评](research/低成本模型配对试跑/定点返修配对试验/评分复核.md)
