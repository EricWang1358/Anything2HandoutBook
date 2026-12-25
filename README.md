# Anything2HandoutBook

**简体中文** · [English](README.en.md)

把课件、课堂字幕、笔记和代码整理成自学讲义。这个 AI 技能会沿着同一个例子讲清原理，让你先动手解题，再给出能核对的答案。

[看 12 页样章 PDF](research/Terra中篇试跑/成稿/让书店架构随需求生长.pdf) · [查看示例代码](research/Terra中篇试跑/成稿/Bookshop.java) · [下载技能 ZIP](https://github.com/EricWang1358/Anything2HandoutBook/releases/latest/download/anything2handoutbook.zip) · [试写一节](#用自己的材料试一节)

**一键安装到 Codex**　在要写讲义的项目目录中运行，需 Node.js 22.20 或更高版本和 Git。

```sh
npx --yes skills add EricWang1358/Anything2HandoutBook --skill anything2handoutbook -a codex -y
```

技能会装到当前项目的 `.agents/skills/anything2handoutbook/`。要选择其他助手，去掉末尾的 `-a codex -y`。也可以从 [Releases](https://github.com/EricWang1358/Anything2HandoutBook/releases/latest) 下载 ZIP，解压后把整个 `anything2handoutbook` 文件夹放到助手的技能目录。

## 47 页课件怎样变成 12 页讲义

书店开始支持信用卡支付。顾客刷卡被拒，屏幕上显示交易失败。**这时，后台应该有几笔新订单？**

[![第 4 页节选。旧版先写订单再请求支付，拒付后多出一笔订单。新版先检查支付结果，拒付时直接返回。](docs/preview/bookshop-zh.png)](research/Terra中篇试跑/成稿/让书店架构随需求生长.pdf)

两版程序都返回 `REJECTED`。如果只检查屏幕上的提示，旧版的错误就漏过去了。样章让你分别运行新旧两版程序。每次从零笔订单开始，让同一个模拟网关拒付，再数一遍订单。

[课件要点与出处](research/低成本模型配对试跑/材料-书店.md) · [从首稿到定稿](research/Terra中篇试跑/对照结果.md) · [排版源文件](research/Terra中篇试跑/成稿/章节.tex)

<details>
<summary><strong>翻到第 8 页，试做四道题</strong></summary>

![第 8 页原题，涵盖访客预订、拒付、跨服务查书和修改测试条件。](docs/preview/bookshop-exercises.png)

第 9 页有解析、给分点和来源。第 10–12 页收录了完整 Java 代码。只拿到这份 PDF，也能把例子复现出来。

</details>

<details>
<summary><strong>在本机复现这笔多出来的订单</strong></summary>

把 [Bookshop.java](research/Terra中篇试跑/成稿/Bookshop.java) 保存到空目录，在该目录中逐行运行。示例用 JDK 25 验证，数据只存在内存里，无需支付账户或网络服务。

```sh
javac -encoding UTF-8 Bookshop.java
java Bookshop
java Bookshop old
java Bookshop new
```

第一条 `java` 命令跑完六项检查。`old` 故意触发断言并以退出码 1 结束，接着单独运行 `new`，它应以 0 退出。比较两行末尾的订单增量。

```text
decline: got REJECTED payment declined added=1
PASS decline REJECTED payment declined added=0
```

</details>

## 用自己的材料试一节

1. 安装后，在项目目录中打开新的助手会话。也可以直接打开本仓库，让助手先读 [SKILL.md](skills/anything2handoutbook/SKILL.md)。把下面的 `课程资料` 换成你的文件夹路径。
2. 复制下面这段话，换成你的学习基础和问题。先做一节，看看例子能否讲清你真正卡住的地方。

```text
请用 anything2handoutbook 技能，读取「课程资料」里的课件和笔记。
我会写简单的 Java 方法，但不清楚什么时候需要接口。请用中文写一节自学讲义。
从一个能运行的小程序开始，改变一个需求，让我先猜原来的写法哪里会出错。
给出修改前后的运行结果，再出一道换条件的题。答案另放，出处放在页底或段后。
这次只交 Markdown 样节和示例代码，标明哪些结果已经实际跑过。
```

在 AGY 中可用 `/anything2handoutbook` 调用。需要中英双语讲义时，在提示词中指定两种语言，并要求两版共用例题、题号和代码。

也可以换成数学推导、化学实验或面试练习。例如，准备数学考试时，可以让助手先演示一道例题，再改动定义域，问你原来的解法是否仍然成立。

### 已经有稿子了？

| 任务 | 可以直接这样问 |
| --- | --- |
| 审稿 | 遮住答案做这份题卷。哪道题缺条件？给我两个都符合题意的答案和对应页码。 |
| 返修 | 按审稿意见补齐条件，再用原来的反例检查。保留其他章节。 |
| 润色 | 保留推导、数字和作者语气。把正文里的字幕时间码和文献出处移到脚注或段后。 |

## 完整一章怎么验收

完整章至少经过两轮独立审阅。先让没参与写作的读者或 AI 会话只看题面、独立作答、复跑示例。作者修完后，换一位审阅者复查。最后再打开实际交付的 PDF，确认读者找得到前置知识、做题时看不到答案、核对时能跳到对应解析。缺少独立复核的稿件保留草稿标记。

书店样章的首稿就有个容易漏掉的问题。读者点开短练答案，会同时看到综合题的答案。定稿把两处解析分到第 5 页和第 9 页。[查看复审记录](research/Terra中篇试跑/H4独立复审.md)

[完整手册 PDF](docs/technical-book-workflow.pdf) · [手册源码](docs/technical-book-workflow.tex) · [审稿评分表](skills/anything2handoutbook/references/blind-review.md) · [交付检查](skills/anything2handoutbook/references/release.md) · [Codex /goal 配置](skills/anything2handoutbook/references/goal.md)

## 试验结果与局限

在四对 Java 讲义的对照试验中，作者再自查一轮的四份稿件共留下 18 项实质缺陷，增加独立审阅的四份共留下 6 项。两组都没有稿件在这次限定轮次内通过完整验收。现有试验集中在软件工程，其他学科的效果还需验证。

[对照试验](research/低成本模型配对试跑/审阅增益配对试验/对照结果.md) · [同稿双评](research/低成本模型配对试跑/定点返修配对试验/评分复核.md) · [研究论文 PDF](research/工程论文/paper.pdf) · [复跑说明](research/工程论文/README.md) · [研究档案](research/README.md)

[上游调研](research/开源调研.md) · [课程材料与教学方法对照](research/SWE5006实录与课件对照.md)
