# NotePad 记事本（期中实验）

本项目基于课程提供的 NotePad 源码（fjnu-cse/NotePad）完成。在原有笔记功能的基础上，增加了笔记时间戳和搜索功能，并扩展了笔记分类、排序、导出以及界面美化。

## 基本功能

### 笔记列表时间戳

列表每个条目显示笔记标题、内容摘要、分类标签和最后修改时间，时间格式为 `yyyy-MM-dd HH:mm`，默认按修改时间倒序排列。时间戳来自数据库的 `modified` 字段，编辑保存、修改分类等操作都会更新该字段。

![](screenshots/list.png)

### 笔记搜索

列表上方提供搜索框，输入关键字后实时过滤列表，支持按标题或内容匹配，主题栏同步显示匹配数量。搜索语句使用 `LIKE ... ESCAPE`，对 `%`、`_`、`\` 做了转义，避免通配符干扰搜索结果。

![](screenshots/search.png)

## 扩展功能

### 笔记分类

笔记支持未分类、工作、学习、生活、灵感 5 种分类。新建或编辑笔记时可通过下拉框选择分类，列表顶部的下拉框可按分类筛选，条目上的分类标签按类别显示不同颜色。

![](screenshots/category.png)

编辑界面可修改分类，并显示笔记的最后修改时间：

![](screenshots/editor.png)

### 笔记排序

菜单中提供“按修改时间”和“按标题”两种排序方式，选择结果保存在 SharedPreferences 中，重新打开应用后仍然有效。

![](screenshots/sort.png)

### 笔记导出

菜单中的“导出全部笔记”会把所有笔记（标题、分类、创建时间、修改时间、内容）整理成文本，通过系统文件选择器保存为 txt 文件，编码为 UTF-8。

![](screenshots/export.png)

### 界面美化

应用使用 Material 主题和深绿色配色；搜索框、分类标签使用圆角背景；列表为空或搜索无结果时显示提示文字；编辑器使用带横线的纸张背景。

![](screenshots/menu.png)

## 技术实现

- 数据存储：ContentProvider + SQLiteOpenHelper，数据表包含 `title`、`note`、`created`、`modified`、`category` 列。数据库版本为 3，升级时为旧表补充 `category` 列，避免丢失已有笔记。
- 列表显示：ListActivity + CursorAdapter，自定义条目布局，使用 SimpleDateFormat 格式化时间戳。
- 搜索：ContentResolver.query 拼接 `title LIKE ? OR note LIKE ?` 条件，TextWatcher 监听输入变化后重新查询。
- 分类：Spinner 选择分类；编辑页修改分类后直接更新数据库对应行的 `category` 和 `modified`。
- 排序：SharedPreferences 保存排序方式，切换时更换 SQL 的 ORDER BY 子句。
- 导出：ACTION_CREATE_DOCUMENT 打开系统保存界面，通过 ContentResolver.openOutputStream 写入文本。
- 源码结构：`app/src/main/java/com/example/android/notepad` 下为 NotesList、NoteEditor、TitleEditor、NotePadProvider 等类，`res` 下为布局、菜单和资源文件。

## 运行方法

用 Android Studio 打开本目录并同步 Gradle 后直接运行，也可以使用命令行编译：

```
gradlew assembleDebug
```

开发环境：compileSdk 35，minSdk 23，targetSdk 34，Gradle 8.13，AGP 8.12.2。截图来自 Pixel 5 模拟器（Android 14 / API 34）。
