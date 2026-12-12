# 低碳校园资源循环流转桌面系统

面向高校校园的闲置物品流转管理桌面系统，实现闲置物品发布、检索、供需匹配、交易记录、信用评价与数据统计。

## 当前完成度：迭代 4（重构优化 + 系统测试 + 打包交付）

- 用户、物品、流转、评价、收藏、分类、统计七大业务模块（`model` + `service` + `dao`）
- 数据库访问层（`dao`，基于 JDBC + SQLite，含事务处理与外键级联）
- 密码加盐哈希存储（PBKDF2）、输入合法性校验（防御性编程）
- Swing 图形界面：学生端（首页仪表盘/发布/检索/收藏/流转/评价）+ 管理员后台（用户管理/违规下架/删除物品/类别维护/统计报表）
- 数据统计与低碳减排估算，支持导出 CSV 报表
- 低碳绿色主题（FlatLaf 亮/暗色）按 `DESIGN.md` 设计系统重构：语义色板、排版角色、8px 间距、圆角与分层阴影、状态 chip、场景化空状态
- `gui/theme` 设计系统包 + `gui/ui` 组件工厂；内置 Poppins/Nunito/Space Mono 字体（OFL 1.1，见 `src/main/resources/fonts/`），中文回退系统中文字体
- 主题偏好持久化、全窗口反馈（状态栏 + toast）、内联校验、快捷键与具名确认
- JUnit 单元测试 + 集成测试（157 个用例，全部通过）
- 数据库初始化脚本（`schema.sql`）+ 默认管理员账号自动种子
- 加分项：数据库备份与恢复、日志记录到文件（`lowcarbon.log`）

## 技术栈

- Java 17
- Maven
- SQLite（sqlite-jdbc）
- JUnit 5
- SLF4J
- FlatLaf（现代扁平化主题，低碳绿色亮/暗色）

## 项目结构

```
lowcarbon-campus/
├── pom.xml
├── DESIGN.md                     # 设计系统规范
├── docs
│   ├── UI重构与UX审查报告.md      # 重构与 UX 审查报告
│   └── screenshots/             # 亮/暗主题 GUI 测试截图
└── src
    ├── main
    │   ├── java/com/campus/lowcarbon
    │   │   ├── App.java                  # 应用入口（启动 GUI，种子管理员）
    │   │   ├── gui/                      # Swing 界面、UiTheme 主题门面、theme/ 设计系统、ui/ 组件工厂
    │   │   ├── model/                    # 实体类（User、Item、流转、评价、分类、统计报表、枚举）
    │   │   ├── service/                  # 业务层（用户、物品、流转、评价、收藏、统计、分类、备份）
    │   │   ├── dao/                      # 数据访问层（接口、工厂、BaseDao）
    │   │   │   └── impl/                 # DAO 实现
    │   │   ├── db/                       # 数据库连接（单例）、初始化器
    │   │   ├── util/                     # 密码加密、校验、时间、CSV 导出工具
    │   │   └── exception/                # 自定义异常
    │   └── resources
    │       ├── db/schema.sql             # 数据库初始化脚本
    │       └── fonts/                    # 内置字体与 OFL 许可
    └── test
        └── java/com/campus/lowcarbon     # JUnit 单元测试 + 集成测试
```

## 构建与运行

> 项目已包含 Maven Wrapper（`mvnw` / `mvnw.cmd`），**无需单独安装 Maven**。Windows 下用 `mvnw.cmd` 替换下面的 `mvn` 即可（已安装 Maven 则直接 `mvn`）。

```bash
# 编译并运行全部单元测试
mvn test
# Windows 无 Maven 环境时：
#   .\mvnw.cmd test

# 打包生成可执行 Jar（含依赖，双击/命令行可直接运行）
mvn package
java -jar target/lowcarbon-campus.jar
```

运行后启动 **Swing 图形界面**：登录/注册 → 发布物品 → 物品检索 → 收藏 → 发起意向 → 成交 → 互评 → 我的物品；管理员账号登录进入后台。

界面遵循 `DESIGN.md`（保留低碳绿主色，按钮按桌面端偏好改为圆角矩形）：亮/暗主题通过「外观」菜单或登录页开关切换并自动持久化；常用快捷键 `F5`/`Ctrl+R` 刷新、`Ctrl+F` 检索、`Ctrl+N` 新建、`Alt+1..n` 切换页签、ESC 关闭弹窗。字体资源随 shaded jar 分发，中文由系统中文字体回退。重构细节、UX 审查结论与 GUI 截图见 [`docs/UI重构与UX审查报告.md`](docs/UI重构与UX审查报告.md) 与 [`docs/screenshots/`](docs/screenshots/)。

## 默认账号

首次启动会自动创建默认管理员账号（若系统中不存在管理员）：

- 用户名：`admin`
- 密码：`admin123`

## 已应用的设计模式

| 设计模式 | 应用位置 |
| --- | --- |
| 单例模式 | `DatabaseManager`、各 `*DaoImpl` |
| 简单工厂模式 | `DaoFactory` |
| 模板方法模式 | `BaseDao`（`execute` / `executeInTransaction`） |
| 观察者模式 | Swing 事件监听（`ActionListener` / `ChangeListener`） |

## 代码重构（迭代 4）

- 提取 `UiUtils` 工具类，消除 `MainFrame` / `AdminFrame` 中重复的表格模型、选中行取值、错误弹窗代码
- 新增 `CirculationDao.count()`，消除 `StatisticsService` 中多次按状态计数的冗余查询
- 开启 SQLite 外键级联（`PRAGMA foreign_keys = ON`），删除用户/物品时自动清理关联数据，避免孤儿记录

## 数据库表

- `users`：用户表（含密码哈希、盐、角色、信用分）
- `items`：物品表（名称、分类、描述、价格、状态、标签）
- `categories`：物品分类表（管理员可维护）
- `favorites`：收藏表
- `circulation_records`：流转记录表（意向、成交、取消）
- `evaluations`：评价表（双方互评，维护信用分）

## 部署使用说明

1. 打包生成可执行 Jar：
   ```bash
   .\mvnw.cmd package
   ```
   产物为 `target/lowcarbon-campus.jar`（已包含全部依赖）。
2. 运行：
   ```bash
   java -jar target/lowcarbon-campus.jar
   ```
   或将 Jar 复制到任意目录后双击运行（需已安装 Java 17+）。
3. 数据库文件 `campus.db` 自动生成于运行目录，日志记录于 `lowcarbon.log`。
4. 管理员可在「系统 → 备份数据库 / 恢复数据库」进行数据备份与恢复。
