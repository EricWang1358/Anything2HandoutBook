# Anything2HandoutBook

[简体中文](README.md) · **English**

Turn lecture slides, transcripts, notes, and code into a self-study guide. This AI agent skill follows one example through a lesson, asks you to predict what happens, and gives you a way to check your answer.

[Read the 12-page sample in Chinese](research/Terra中篇试跑/成稿/让书店架构随需求生长.pdf) · [Get the Java example](research/Terra中篇试跑/成稿/Bookshop.java) · [Download the skill ZIP](https://github.com/EricWang1358/Anything2HandoutBook/releases/latest/download/anything2handoutbook.zip) · [Try a lesson](#try-your-own-material)

**Install for Codex** from your project directory with Node.js 22.20 or later and Git.

```sh
npx --yes skills add EricWang1358/Anything2HandoutBook --skill anything2handoutbook -a codex -y
```

This installs the skill in `.agents/skills/anything2handoutbook/` in the current project. Omit `-a codex -y` to choose another agent. For a manual install, extract the ZIP from [Releases](https://github.com/EricWang1358/Anything2HandoutBook/releases/latest) and copy the entire `anything2handoutbook` folder into your agent's skills directory.

## From 47 slides to a 12-page chapter

A bookshop starts accepting credit cards. A customer's card is declined, and the screen shows a payment error. **How many new orders should the shop have on file?**

[![Excerpt from page 4. The old code records an order before charging the card. The new code returns immediately if the charge fails.](docs/preview/bookshop-en.png)](research/Terra中篇试跑/成稿/让书店架构随需求生长.pdf)

Both versions return `REJECTED`. A test that checks only the message would miss the bug. The chapter asks you to start each run with an empty shop, use the same simulated gateway to decline the payment, and count the orders afterward.

[Source notes](research/低成本模型配对试跑/材料-书店.md) · [Drafts and revisions](research/Terra中篇试跑/对照结果.md) · [LaTeX source](research/Terra中篇试跑/成稿/章节.tex)

<details>
<summary><strong>Try an exercise from page 8</strong></summary>

**Exercise 2, translated from the sample.** A member orders book B1. The payment gateway always declines. Start with a fresh store for each run. Predict the return status and the number of new orders before running `old` and `new`. Which check tells the two implementations apart?

![Page 8 of the original Chinese handout, with four exercises on preorders, declined payments, remote search, and testing.](docs/preview/bookshop-exercises.png)

Page 9 contains worked answers, grading criteria, and sources. Pages 10–12 include the complete Java program so readers can reproduce the example from the PDF alone.

</details>

<details>
<summary><strong>Reproduce the extra order locally</strong></summary>

Save [Bookshop.java](research/Terra中篇试跑/成稿/Bookshop.java) in an empty directory. Run these commands one at a time from that directory. The example was tested with JDK 25. It uses an in-memory store and needs no payment account or network service.

```sh
javac -encoding UTF-8 Bookshop.java
java Bookshop
java Bookshop old
java Bookshop new
```

The first `java` command runs six checks. The `old` run deliberately fails an assertion and exits with code 1. Run `new` separately. It should exit with code 0. Compare the order counts at the end of these lines.

```text
decline: got REJECTED payment declined added=1
PASS decline REJECTED payment declined added=0
```

</details>

## Try your own material

1. Start a fresh agent session in the project where you installed the skill. You can also open this repository directly and ask the agent to read [SKILL.md](skills/anything2handoutbook/SKILL.md) first. Replace `course-notes` below with the path to your materials.
2. Paste this prompt and adapt the learner's background and question. Start with one lesson to see whether the example clears up the point you find confusing.

```text
Use the anything2handoutbook skill.
Use the slides and notes in "course-notes" to write a self-study lesson in English.
I can write simple Java methods, but I don't know when to introduce an interface.
Start with a runnable program. Change one requirement and ask me to predict what breaks.
Show both runs, then give me a new problem with one condition changed.
Keep the answer separate. Put sources in footnotes or after the relevant paragraph.
For now, deliver one Markdown lesson and the code. Say which results you actually ran.
```

In AGY, invoke `/anything2handoutbook`. The skill instructions and sample PDF are in Chinese. For a bilingual handout, request English and Chinese versions with matching examples, exercise numbers, and code.

You can also use the skill for math, chemistry labs, or interview practice. For a math lesson, ask for a worked example, then change the domain and predict whether the same solution still holds.

### Already have a draft?

| Task | Prompt |
| --- | --- |
| Review | Solve the exercises before reading the answers. Find an underspecified question and show two valid answers with the page number. |
| Revise | Add the missing conditions, then try the original counterexample again. Leave the other chapters alone. |
| Polish | Keep the reasoning, numbers, and author's voice. Move timestamps and citations to footnotes or separate source notes. |

## How a full chapter is checked

A complete chapter goes through at least two independent reviews. A reader or a fresh AI session attempts the exercises and runs the examples before reading the solutions. After revision, a different reviewer checks the chapter again. A reader then opens the final PDF to check that prerequisites are easy to find and each answer is accessible without revealing later solutions. Work that still needs independent review stays marked as a draft.

In the first bookshop draft, following the link to a short answer also revealed the answers to the final exercises. The finished chapter puts them on pages 5 and 9. [Read the review notes](research/Terra中篇试跑/H4独立复审.md)

[Workflow manual](docs/technical-book-workflow.pdf) · [Manual source](docs/technical-book-workflow.tex) · [Review rubric](skills/anything2handoutbook/references/blind-review.md) · [Release checks](skills/anything2handoutbook/references/release.md) · [Codex /goal setup](skills/anything2handoutbook/references/goal.md)

## Evidence and limits

In a comparison of four pairs of Java handouts, the four drafts given another author self-check had 18 substantive issues left in total. The four given an additional independent review had 6. Neither group produced a chapter that passed all checks within the allotted rounds. Most of the evidence comes from software engineering courses. Results in other subjects remain untested.

[Paired comparison](research/低成本模型配对试跑/审阅增益配对试验/对照结果.md) · [Reviewer agreement](research/低成本模型配对试跑/定点返修配对试验/评分复核.md) · [Paper](research/工程论文/paper.pdf) · [Replication guide](research/工程论文/README.md) · [Research archive](research/README.md)

[Related work](research/开源调研.md) · [Course materials and teaching methods](research/SWE5006实录与课件对照.md)
