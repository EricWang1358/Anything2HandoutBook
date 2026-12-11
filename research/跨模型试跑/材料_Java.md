# 材料一　活动名单的两种只读做法

- **读者起点**。认识普通 Java 变量、方法调用、`new`、`ArrayList<String>` 和 `add`。会用 JDK 25 的 `javac/java` 运行单文件示例。可以理解两个变量指向同一对象。还没见过只读视图、快照，也未必知道异常的类名。
- **场景**。活动组织者维护报名中的临时名单。确认时要给同事留一版名单，之后新增报名仍可继续处理。另一个同事需要随时查看最新名单，但无权通过自己收到的列表添加成员。这是教学设定。
- **可用的规范事实**。 `Collections.unmodifiableList(source)` 返回一个只读视图，从该视图读取会读到后备列表的变化，经视图尝试写入会抛 `UnsupportedOperationException`。 `List.copyOf(source)` 返回不可修改的列表，源集合的后续修改不会反映到返回列表中。它复制的是列表结构，元素保持原有引用。实验用字符串，避免让可变元素的另一种变化干扰主对照。
- **验收重点**。读者能从一段列表构建与追加代码推断哪份名单会随源列表变化。能根据「实时查看」「冻结确认时刻」选方法，也能说明为什么禁止经返回列表写入并不足以决定源列表变动的效果。

资料入口为 [JDK 25 Collections.unmodifiableList](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/Collections.html#unmodifiableList(java.util.List)) 和 [JDK 25 List.copyOf](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/util/List.html#copyOf(java.util.Collection))。选题限定为元素已经是字符串的例子；可变元素可作为一道只考边界的变式。
