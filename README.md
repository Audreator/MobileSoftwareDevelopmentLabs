# 移动软件开发课程实验

这个仓库放的是移动软件开发课程的实验代码，包括三次课程实验和期中实验 NotePad。每个目录都是一个完整的 Android 工程，可以用 Android Studio 单独打开运行。

## 目录

| 目录 | 内容 |
| --- | --- |
| Experiment1 | 实验 1：Android 开发基础，第一个 Hello World 工程 |
| Experiment2 | 实验 2：Android 界面布局，包含线性布局、表格布局和两个约束布局界面 |
| Experiment2/Compose | Compose 实验，课程学习任务清单 |
| Experiment3 | 实验 3：Android 界面组件，包含 ListView、自定义对话框、XML 菜单、ActionMode 和 RecyclerView |
| NotePad | 期中实验，基于 NotePad 源码扩展的记事本应用 |

## 实验 1：Android 开发基础

从创建工程开始，熟悉 Android 工程的结构和运行流程，完成第一个应用。

![Hello World 运行效果](screenshots/exp1_hello.png)

## 实验 2：Android 界面布局

用三种布局实现四个界面：

- 线性布局：4 行 4 列按钮网格，用 layout_weight 控制每列的宽度比例
- 表格布局：菜单式界面，快捷键右对齐，带分隔线
- 约束布局：计算器界面，按键用水平链排布
- 约束布局：DCA 到 MARS 订票界面，标签、开关、图片和底部按钮都用约束定位

![线性布局](screenshots/exp2_linear.png)

![表格布局](screenshots/exp2_table.png)

![计算器界面](screenshots/exp2_calculator.png)

![订票界面](screenshots/exp2_mars.png)

## Compose 实验

用 Jetpack Compose 实现课程学习任务清单：初始 3 项任务，勾选后完成数量和删除线同步变化，可以添加和删除任务。

![Compose 任务清单](screenshots/compose_tasks.png)

## 实验 3：Android 界面组件

五个小功能放在一个工程里，从主菜单进入：

- ListView 配合 SimpleAdapter 显示图文列表，点击弹 Toast 并发通知
- 自定义布局的 AlertDialog，用 setView 加载布局
- XML 定义的选项菜单，子菜单控制字体大小和颜色
- ActionMode 上下文菜单，长按列表项进入选择状态
- RecyclerView 卡片列表，新增记录后立即刷新

![ListView 列表](screenshots/exp3_list.png)

![自定义对话框](screenshots/exp3_dialog.png)

![ActionMode 上下文菜单](screenshots/exp3_actionmode.png)

![RecyclerView 列表](screenshots/exp3_recycler.png)

## 期中实验：NotePad 记事本

在 NotePad 源码的基础上增加了笔记时间戳和搜索，另外做了笔记分类、排序、导出和界面美化。详细说明和截图见 [NotePad/README.md](NotePad/README.md)。

![笔记列表](screenshots/notepad_list.png)

![搜索](screenshots/notepad_search.png)

![编辑界面](screenshots/notepad_editor.png)

## 运行环境

- Android Studio（较新的版本都可以）
- JDK 17
- Gradle 版本由各工程的 wrapper 指定，实验 1 到实验 3 是 8.7，NotePad 是 8.13
- compileSdk 34，NotePad 使用 35
- minSdk 23 或 24，targetSdk 34

## 运行方法

每个目录都是独立的工程，用 Android Studio 打开对应目录，等 Gradle 同步完成后直接运行即可。也可以在工程目录下用命令行编译：

```
gradlew assembleDebug
```

工程目录名保持英文，避免构建时因为中文路径报错。
