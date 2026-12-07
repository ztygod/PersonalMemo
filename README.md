# 个人备忘录

一个用于《移动应用安全》课程项目的基础 Android 应用，使用 Java、XML 布局和 Android 自带的 SQLite。功能集中在记录的增删改查，便于阅读代码和解释实现过程。

## 功能

- 查看备忘录列表，显示标题、日期和内容摘要，按日期倒序排列。
- 新增备忘录，填写标题、日期和内容。
- 点击列表中的记录，查看和修改内容。
- 删除前弹出确认对话框。
- 数据保存在应用内部 SQLite 数据库，退出或重启后仍可读取。
- 标题必填，最多 40 字；内容选填，最多 2000 字；日期通过日期选择器设置。
- 编辑后直接返回时询问是否放弃修改，旋转屏幕时保留草稿。

## 在 Android Studio 中运行

1. 选择 **Open**，打开本项目根目录，即包含 `settings.gradle` 的目录。
2. 等待 Gradle 同步。首次运行需要联网下载构建依赖。
3. 按提示安装 Android SDK Platform 37.0 和 Build Tools 36.0.0。
4. 选择 Android 8.0（API 26）或以上的模拟器或手机，运行 `app`。

项目使用 AGP 9.2.0、Gradle 9.4.1，Gradle JDK 可选择 Android Studio 自带的 JDK（17 或以上）。这组构建工具版本依照 [Android 官方兼容说明](https://developer.android.com/build/releases/agp-9-2-0-release-notes) 配置。没有使用第三方运行时依赖。

命令行构建需要先设置 `ANDROID_HOME` 指向自己的 Android SDK，或在本机 `local.properties` 中配置 `sdk.dir`，然后运行：

```sh
./gradlew assembleDebug lintDebug
```

生成的安装包在 `app/build/outputs/apk/debug/app-debug.apk`。

另提供独立的调试安装包和源码压缩包。源码压缩包不包含本机 SDK 路径和构建缓存，解压后打开 `PersonalMemo/` 文件夹即可。

## 代码结构

主源码位于 `app/src/main/`，Java 包名为 `com.example.personalmemo`。

| 文件 | 作用 |
| --- | --- |
| `AndroidManifest.xml` | 声明应用入口和编辑页面 |
| `MainActivity.java`、`NoteAdapter.java` | 查询并显示备忘录列表 |
| `EditNoteActivity.java` | 新增、编辑、删除、日期选择、草稿恢复和返回确认 |
| `data/Note.java` | 备忘录数据模型 |
| `data/NoteDatabaseHelper.java` | 创建数据库，执行查询、新增、修改和删除 |
| `data/NoteValidator.java` | 标题、内容和日期的输入校验 |
| `res/layout/` | 两个页面和列表项的 XML 布局 |
| `res/values/` | 文字、颜色、应用主题和控件样式 |
| `res/mipmap-anydpi/` | 应用启动图标 |

## 数据库

数据库名为 `personal_memo.db`，包含一张 `notes` 表：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `_id` | INTEGER | 自增主键 |
| `title` | TEXT | 标题，不能为空 |
| `content` | TEXT | 内容，可以为空字符串 |
| `note_date` | TEXT | 用户选择的日期，格式为 yyyy-MM-dd |
| `created_at` | INTEGER | 创建时间戳 |
| `updated_at` | INTEGER | 最后修改时间戳 |

列表按 `note_date`、`updated_at`、`_id` 依次倒序排列。日期相同时，最近修改的记录在前。修改时保持主键和创建时间不变。

## 功能验收

2026 年 11 月 19 日，已在 API 37 模拟器上实际验证空列表、空标题拦截、新增、修改、重启后读取、放弃修改确认、旋转屏幕后草稿恢复，以及删除的取消和确认流程。另验证了 16 项输入边界，包括长度上限、闰年日期、中文和特殊字符。构建与 Android Lint 已通过，Lint 仅保留构建工具可升级的提示。

| 操作 | 预期结果 |
| --- | --- |
| 首次启动 | 出现空列表提示和新增按钮 |
| 标题为空或全为空格后点击保存 | 提示请输入标题，不写入数据库 |
| 填写标题、日期和内容并保存 | 返回列表，显示刚保存的记录 |
| 只填写标题并保存 | 保存成功，列表摘要显示“暂无内容” |
| 修改已有记录并保存 | 更新原记录，不增加重复记录 |
| 返回但不保存，选择继续编辑 | 保留输入内容，停留在编辑页 |
| 返回但不保存，选择放弃修改 | 返回列表，数据库内容不变 |
| 编辑中旋转屏幕 | 标题、日期和内容仍然保留 |
| 点击删除，再点击取消 | 记录仍然存在 |
| 点击删除，再确认删除 | 返回列表，对应记录消失 |
| 新建多条不同日期的记录 | 按用户选择的日期倒序排列 |
| 强制停止应用后重新打开 | 已保存记录仍存在 |
| 标题、内容中包含单引号等字符 | 按普通文本保存和读取 |

## 报告可写的内容

报告按“概述、应用设计、应用实现、结论”组织。应用设计可以写功能划分、两个页面的跳转关系和数据库表；应用实现可以写列表查询、新增、修改、删除、输入校验和异常提示，配上实际运行截图。设计和实现部分应占全文至少 70%，最终 Word 报告需满足老师的 8～15 页和附件排版要求。

安全主题可选择“备忘录中的个人隐私与本地数据保护”：本应用将数据保存在内部目录，不申请网络和外部存储权限，编辑页不向其他应用导出，数据库操作采用占位符和 ContentValues，并禁用备份和设备迁移中的数据导出。当前数据库没有做内容加密，也没有应用锁；系统隔离不能替代加密，可以在报告中据实讨论这一局限。

提交前在 Android Studio 中执行 **Build → Clean Project**。压缩时保留源码、Gradle Wrapper 和配置，排除 `.gradle/`、`.gradle-user-home/`、`.idea/`、`local.properties` 和各级 `build/` 目录。设计报告单独保存为 Word 文档。
