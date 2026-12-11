# UI 全面重构与 UX 审查报告

> 依据 `DESIGN.md`（ShopVibe 设计系统）对低碳校园资源循环流转桌面系统进行完整 UI 重构，并同步完成 UX 审查与修复。

## 1. 范围与总体结果

- 用户确认的三项决策：保留低碳绿色品牌主色并套用 DESIGN.md 其余全部规范；下载并内置 Poppins / Nunito / Space Mono 字体（中文回退系统中文字体）；UX 审查发现的问题一并修复。
- 重构覆盖全部界面：`LoginFrame`、`MainFrame`（7 个页签、7 张表）、`AdminFrame`（4 个页签、4 张表）、`ItemEditDialog`、`EvaluationDialog`，以及 `gui/ui` 全部组件与 `gui/UiTheme` 主题层；新增 `gui/theme` 设计系统包。
- 业务层契约不变：`service` / `dao` / `model` / `util` / `db` 未改动，未新增 Maven 依赖。

### 前后架构对比

| 维度 | 重构前 | 重构后 |
| --- | --- | --- |
| 颜色 | `UiTheme` 9 个绿色常量 + ~28 个散落十六进制值、自定义绘制绕过 LAF | `DesignTokens` 亮/暗两套语义色板，静态模式感知取色，绘制时动态读取 |
| 字体 | `BASE_FONT_SIZE=14`、硬编码 `Microsoft YaHei UI`、无排版角色 | 内置字体 + `DesignFonts` 11 个排版角色 + UIManager 字体键 |
| 间距/圆角 | 数十个内联 8/12/16/20/26/30、arc 8/10/14/16 | `DesignMetrics` 8px 刻度、圆角刻度、组件高度 |
| 层次 | 完全没有阴影 | `ShadowBorder` 复刻 DESIGN.md 双层阴影规格 |
| 组件 | 手写 `RoundedButton`/`RoundedPanel`/`StatCard`/`BadgeRenderer`、混用普通 `JButton` | `VButton`/`VCard`/`Chip`/`StatusChipRenderer`/`UiComponents`/`FormBuilder` 工厂体系 |
| 主题 | 只刷一个 root、颜色构造时捕获、无持久化 | 广播刷新所有窗口 + `ThemeAware` 递归通知 + `Preferences` 持久化 |
| 反馈 | 全模态 `JOptionPane`，成功/错误/空状态文案不统一 | `UiFeedback` 状态栏 + 单一 toast（可撤销）、具名确认、场景化空状态 |
| 数据加载 | 全部在 EDT，含 N+1 查询 | `UiTasks`（SwingWorker）+ `NameCache` + `ViewRefresher` 联动刷新 |

## 2. DESIGN.md 合规矩阵

### 2.1 配色

| 角色 | DESIGN.md | 本项目实现 |
| --- | --- | --- |
| Primary | #D946EF（洋红） | **保留低碳绿 #2E7D32**（用户决策），暗色 #66BB6A；hover/active 为绿色深浅梯度 |
| Secondary / Tertiary | #22D3EE / #FACC15 | 按规范用于辅色、统计强调、提示与悬停 |
| Background / Surface | #FAFAFA / #FFFFFF | 按规范；暗色为派生值 |
| Success / Warning / Error / Info | #22C55E / #F59E0B / #EF4444 / #3B82F6 | 按规范并用于状态 chip 与语义提示 |
| 文本 / 边框 / 焦点 | #171717、#525252、#A3A3A3、#D4D4D4、#E5E5E5、focus ring 15% | 按规范；焦点环为 primary@15% |
| Status Chip | #DCFCE7/#166534 等 | 通过 `StatusTone` 与 `DesignTokens.statusBg/statusFg` 实现 |
| 暗色板 | 未提供 | 派生并在 `DesignTokens.darkPalette()` 注释说明 |

Don't「不要把主色用于非交互装饰」已落实：绿色只出现在按钮、焦点、选中态、可交互 chip 与品牌渐变横幅；统计强调改用青/黄/语义色。

### 2.2 排版

`DesignFonts` 按 DESIGN.md 精确映射（Swing pt 尺寸，HiDPI 由 Java 缩放；UI 委托字体的字族按第 4 节的平台适配说明处理）：

| 角色 | 字体/字号/字重/字距 | 用途 |
| --- | --- | --- |
| Display | Poppins ExtraBold 56 / 0.02em | 登录页 hero |
| Headline | Poppins Bold 40 / 0.01em | 大标题 |
| Subhead | Poppins SemiBold 26 / 0.005em | 统计数值、欢迎语 |
| Body Large / Body / Body Small | Nunito 18 / 16 / 14 | 正文、表格、辅助内容 |
| Caption | Nunito Medium 12 / 0.02em | 单位、状态、说明 |
| Overline | Nunito Bold 11 / 0.1em | 表头、分类标签 |
| Code | Space Mono 14 | ID、编号 |
| Button / Label | Nunito Bold 15 / SemiBold 13 | 按钮与表单标签 |

`UiTheme.installDefaults()` 将这些角色写入 `defaultFont` 与各 `*.font` UIManager 键；自定义绘制文本统一走 `DesignFonts.drawString`（`TextLayout` 正确回退中文）。description 类文案不小于 Body Small。

### 2.3 间距、圆角、层次

- 8px 基准刻度 `4,8,12,16,24,32,48,64,96,128`；组件内边距 8/16/24；section spacing 56/80/112（桌面按密度选用）。
- 圆角 0 / 4 / 12 / 16 / 24 / 9999：徽章与 chip 用 pill或小圆角、输入 12、卡片 16、大横幅/登录卡 24、按钮 9999。
- 双层阴影规格逐条复刻：`Subtle (1,3,.06)+(1,2,.04)`、`Medium (4,6,.07)+(2,4,.05)`、`Large (10,25,.10)+(6,10,.06)`、`Overlay (25,50,.15)+(12,24,.08)`、`Product Hover (14,32,.12 主色着色)+(6,12,.06)`；由 `ShadowBorder` 以多层抗锯齿圆角矩形近似，无逐帧位图分配；外扩边距按桌面密度收敛。洋红着色按品牌决策改为绿色。

### 2.4 组件

| 组件 | 规范落地 |
| --- | --- |
| Buttons | Filled / Outline / Ghost / Destructive；**12px 圆角矩形**（有意偏离规范的丸形，见第 3 节）；全界面默认 Small 34（12/18），Medium 42（12/28）与 Large 50（14/36）作为可用档位；同一按钮组内尺寸必须一致，主次通过变体区分；hover/active/pressed、禁用为中性灰矩形与降低对比的文字、3px 焦点环；拉丁文字用内置 Nunito Bold 自绘、中文回退常规字重；每个工具条仅一个 Filled 主 CTA，取消类操作走 Ghost |
| Cards | 表面色、1px 边框、radius 16、padding 16、Medium 阴影；Elevated 与 Overlay 分别用于统计卡与登录卡 |
| Inputs | 1.5px 边框（FlatLaf 以 2px 近似）、radius 12、height 44、placeholder、focus ring、error outline、label 13/600、helper 12px；`FormBuilder` 内联校验不弹窗、不丢输入；多行输入框带同款边框与内边距 |
| Filter Chip / Status Chip | 34px pill、1.5px 边框、选中主色；状态 chip 用语义色表面与文字，暗色自适应 |
| List / Table | 列表项 48px；桌面密集表格适配为 40px 行高、divider、hover/selected 色、表头 Overline、单选 + 排序 + 双击动作 |
| Checkbox / Radio | 20px、2px 边框、6px 圆角/内点、主色选中、禁用 40%，自定义 Icon 绘制时读取 token |
| Tooltip | #171717 / 白字 / 12/500 / 8×12 padding / radius 8 / 200ms 延迟 / 200px 最大宽度 |
| 空状态 | 场景化标题 + 操作提示，取代统一「暂无数据」 |

### 2.5 Do's & Don'ts

- 主 CTA 为所在视图最显著元素；urgency 提示（如待处理请求数）紧邻 CTA；关键操作通过常驻导航与快捷键处处可达。
- 状态/紧迫信息在 CTA 附近，不埋在描述里；价格始终在表格与详情中可见，不用虚假促销价与划线价。
- 单视口最多一个动态元素（单一 toast）；无 hover 位移动画、无自动弹窗；绿色不用于非交互装饰；描述文案不小于 Body Small。

## 3. 网页规范到桌面端的适配与偏离

| 规范 | 桌面端处理 |
| --- | --- |
| Web px 字号 / line-height | 映射为 Swing pt，行高以组件 padding 与行高近似 |
| List Item 48px | 密集数据表格适配为 40px，其他列表按 48px |
| Tooltip arrow | 使用系统 tooltip 外观，不绘制 6px 箭头 |
| Card hover translateY(-3px) / 200ms | 保留静态层次变化，不做位移动画（单视口单一动画原则） |
| 按钮 `radius: 9999px` 药丸形 | **有意偏离**：用户复审后明确要求，改为 12px 圆角矩形以适配桌面密度；尺寸档位、变体、配色、字重与状态仍按规范。Filter Chip / Status Chip 保留 pill，以保持控件区分度 |
| Product Hover 洋红着色 | 改为品牌绿着色 |
| 产品摄影、一致宽高比网格 | 桌面端无商品图数据，N/A |
| 购物车抽屉处处可达 | 适配为常驻导航 + 页签快捷键，不强制跳转 |
| 促销价/划线价、库存紧迫、订阅弹窗、Newsletter 50% 滚动规则 | 业务无促销与订阅概念，N/A；紧迫感改用待处理请求数 |
| 无字体回退的物理字体平台限制 | UI 委托用带 CJK 回退的逻辑字体并保留排版角色；自定义绘制用内置字体 + 显式中文回退，见第 4 节 |
| 暗色板 | DESIGN.md 未提供，派生实现 |

## 4. 字体资源与授权

- 来源：Google Fonts 仓库 `ofl/` 目录（`src/main/resources/fonts/README.txt` 记录 URL）。
- 文件：Poppins 五个静态字重；`Nunito[wght].ttf`（可变字体，仓库无静态实例，JDK 忽略 fvar 轴时回退合成粗体）；Space Mono Regular/Bold/Italic；三份 SIL OFL 1.1 许可文本。
- 加载：`DesignFonts.init()` 用 `UiTheme.class.getResourceAsStream("/fonts/...")` 读取并 `GraphicsEnvironment.registerFont`，兼容 shaded jar；headless 时跳过原生字体注册。
- 中文回退：Java fontconfig + `TextLayout`/`AttributedString` 按字符选字体，macOS 回落到 PingFang SC / Hiragino Sans GB；其他平台需安装任一 CJK 字体。
- **平台实测与适配**：macOS 上通过 `GraphicsEnvironment.registerFont` 注册的物理字体**不会**进入 Java 的中文字体回退链，直接把这些字体设为 UIManager 字体时中文会显示为方框。因此：自定义绘制文本（hero、状态 chip、空状态、统计数值、tooltip、toast、ID 渲染）使用内置 Poppins/Nunito/Space Mono + 显式中文回退运行；UI 委托文本（JLabel / JTextField / JTable / JOptionPane）使用带 CJK 回退的逻辑字体，并保留 DESIGN.md 的字号、字重与字距层级。这保证了中文可读性，代价是 UI 委托的拉丁字形来自系统字体而非内置字体，属于平台限制下的取舍。

## 5. 主题、线程与数据新鲜度架构

- `UiTheme`：FlatLaf setup 后重设全部 UIManager 键（arc、focusWidth、边框、表格、tooltip、字体角色），`Preferences` 持久化亮/暗；切换时遍历 `Window.getWindows()` 刷新所有窗口，递归调用 `ThemeAware.onThemeChanged`，最后通知监听器；自定义绘制组件在 paint 时取色，杜绝过期颜色。
- `UiTasks`：所有 service/DB 查询与耗时操作通过 `SwingWorker` 移出 EDT，模型替换与提示回到 EDT；`NameCache` 一次加载用户名/物品名替代逐行查询。
- `ViewRefresher`：页签切换刷新当前视图、每次变更后 `afterMutation()` 联动刷新所有视图与头部/首页，消除跨视图陈旧数据。
- `UiFeedback`：状态栏 + 单一非阻塞 toast（可带一次性撤销）+ 具名确认，取代大面积模态弹窗；错误统一为友好文案。

## 6. UX 审查清单

（详见第 7 节实现结果与第 8 节验证；下表按严重度组织，状态列标明「已修复」或「后续建议」。）

### P0
| # | 问题 | 修复 | 文件 | 状态 |
| --- | --- | --- | --- | --- |
| 1 | 主题只刷单窗口、构造时捕获颜色过期、无持久化 | 广播刷新 + ThemeAware + 绘制时取色 + Preferences | `UiTheme`、`gui/theme`、`gui/ui` | 已修复 |
| 2 | DB 工作与 N+1 查询阻塞 EDT | `UiTasks` + `NameCache` | `ui/UiTasks`、`NameCache`、两个 Frame | 已修复 |
| 3 | 跨视图数据陈旧、切页不刷新、首页/头部信用分过期 | `ViewRefresher` + 字段化统计卡与头部 | 两个 Frame | 已修复 |
| 4 | 表单无内联校验、对话框校验失败丢失输入 | `FormBuilder` + 对话框内校验 | `FormBuilder`、登录与两个 Dialog | 已修复 |
| 5 | 组合框显示英文枚举名 | `enumCombo` 中文渲染 | 发布/修改/检索 | 已修复 |
| 6 | 散落色值、硬编码字体、暗色不适配徽章/卡片 | 设计系统 token 化 | 全部 GUI | 已修复 |
| 7 | 无焦点环、快捷键、可访问名与最小窗口尺寸 | `VButton`/`UiKeys`/`windowDefaults` | 全部界面 | 已修复 |

### P1
| # | 问题 | 修复 | 文件 | 状态 |
| --- | --- | --- | --- | --- |
| 8 | 删除分类、重置密码明文输入、恢复数据库无预备份、取消收藏/意向/拒绝及退出无确认 | 危险按钮变体 + 具名确认 + 掩码输入 + 恢复前自动备份 + 文件校验与重启提示 | `AdminFrame`、`MainFrame`、`UiComponents` | 已修复 |
| 9 | 确认框不写目标名与影响范围 | 所有确认使用 `confirm/confirmDestructive` 并带名称/ID | 两个 Frame | 已修复 |
| 10 | 静默成功、全模态反馈、文案不一致 | `UiFeedback` 状态栏/toast | 两个 Frame | 已修复 |
| 11 | 无收藏态、重复收藏只报错 | `isFavorite` 驱动按钮态与撤销 toast | `MainFrame` | 已修复 |
| 12 | 检索混入已下架/已成交、无状态过滤 | 过滤 chip + `RowFilter`（不改 DAO） | `MainFrame`、`UiStyles` | 已修复 |
| 13 | 表格无排序/单选/双击、选中行取 ID 不做视图转换 | `TableRowSorter`、单选、双击、修正 `selectedId` | `UiStyles`、`UiUtils` | 已修复 |
| 14 | 通用空状态、无结果计数 | 场景化标题 + 提示 | `EmptyTable`、两个 Frame | 已修复 |
| 15 | 原始价格/时间/ID/评分、英文枚举 | `UiFormat` + CODE 字体 | 两个 Frame | 已修复 |
| 16 | 刷新/统计/备份/导出错误处理不一致、查询前先清模型 | `UiTasks` 单一模式 | 两个 Frame | 已修复 |
| 17 | 对话框未套主题、无危险变体、无最小尺寸 | 卡片/表单/按钮工厂统一 | 两个 Dialog、两个 Frame | 已修复 |

### P2 与后续建议
| # | 事项 | 状态 |
| --- | --- | --- |
| 18 | 删除用户/物品/下架/重置密码无撤销（service 无逆操作） | 后续建议；仅收藏切换实现一次性撤销 |
| 19 | 跨进程/跨窗口实时同步、服务端审计日志、连接安全的数据库恢复 | 后续建议（超出本次视图层范围） |
| 20 | 完整 WCAG 审计与 GUI 自动化测试框架 | 后续建议（不加新依赖） |
| 21 | hover 位移与过渡动画、静态 Nunito 字重实例化 | 有意省略/平台限制，见第 3 节 |
| 22 | 网页专属规则（产品图、购物车抽屉、促销价、订阅弹窗） | N/A，见第 3 节 |

## 7. 验证

### 自动化
- `./mvnw test`：**157 个用例全部通过**（原有 139 个业务用例不变 + 18 个新增设计系统/格式化纯工具用例），0 失败 0 错误。
- `./mvnw package` 成功，生成 15M 的 shaded jar；`unzip -l` 确认 17 个字体/许可资源已入包；`java -jar target/lowcarbon-campus.jar` 可正常启动且无异常。
- 静态清零检查：`0xRRGGBB` 字面量只存在于 `DesignTokens.java`；`Microsoft YaHei`、`new Font("...")`、`RoundedButton`/`RoundedPanel`/`BadgeRenderer`/旧 `UiTheme` 常量、`UiStyles.bold`、`@Deprecated` 兼容 shim、纯 `new JButton`、查询前 `setRowCount(0)` 全部为 0；唯一保留的 `INFORMATION_MESSAGE` 是承载 `UiComponents.infoPanel` 的物品详情对话框（非成功反馈）。
- 业务层未改动：`service/dao/model/util/db/exception` 与原有测试文件内容不变；`pom.xml` 未加依赖。

### GUI 冒烟
用离屏测试构造登录窗口、学生主窗口（7 个页签）、管理员后台（4 个页签）与两个对话框，等待后台任务完成后离屏绘制，亮/暗主题各采集一套，共 24 张截图，见 [`docs/screenshots/README.md`](screenshots/README.md)：
- 全部窗口与对话框在两套主题下构造、加载、绘制无异常；中文与拉丁文字正常，无方框字形。
- 卡片、表格、输入框、状态 chip、渐变横幅、阴影、文本色在主题切换后同步；主题偏好通过 `Preferences` 持久化，重启后保持。
- 每个工具条单一实心主 CTA、危险操作红色变体、44px 输入框、40px 表格行高、场景化空状态、状态栏与内联提示均可见。
- 具体截图：`login-{light,dark}.png`、`student-{light,dark}.png`、`student-{publish,search,mine,favorites,circulation,evaluation}-{light,dark}.png`、`admin-{light,dark}.png`、`admin-stats-{light,dark}.png`、`item-dialog-{light,dark}.png`、`eval-dialog-{light,dark}.png`。

### 过程中发现并修正的实测问题
1. 内置物理字体在 macOS 上不触发中文回退 → 引入 UI 委托字体与自定义绘制字体的分层策略（第 4 节）。
2. `ShadowBorder` 的半透明层盖到卡片表面形成灰蒙 → 将阴影绘制裁剪到边框区域，并把叠加强度收敛到设计规格。
3. 表单在受限容器里被 GridBagLayout 压扁 → 发布表单放入滚动容器，下拉框统一 44px，多行输入框补边框与内边距；中文分类显示正常。
4. 暗色表格沿用 FlatLaf 灰色背景 → UIManager 安装 `Table.background` 与 surface 对齐。
5. 登录窗口自然高度较大时底部文案被截断 → 按窗口自然尺寸采集验证，实际运行使用 `pack()`。
6. 控件视觉复审的第一轮：按钮文字字重不足、禁用态为半透明彩色块、输入框圆角只有 6px → 按钮改用内置 Nunito Bold 自绘文字、2px 描边与清晰禁用态；FlatLaf `arc` 是圆角直径，改为 24 才对应 DESIGN.md 的 12px 半径；菜单/页签字号层级提升。
7. 复审发现按钮被过度放大：规范只规定了 `radius: 9999px`、Small/Medium/Large 三档与 Ghost 变体；实现却给所有按钮加了规范外的最小宽度、渐变与投影，中文回退还被强制加粗，对话框里两个 Medium 药丸并排，形成笨重的「大胶囊」→ 按钮工厂默认改用 Small 34px，去掉最小宽度/渐变/投影，中文回退改常规字重，对话框取消按钮改用 Ghost（透明、`#525252`、hover `#F5F5F5`），只保留一个实心主 CTA。
8. 用户最终确认药丸按钮本身过大且不合审美 → 按钮改为 12px 圆角矩形（有意偏离 DESIGN.md），并修正三档尺寸实现：此前 `setMargin` 的垂直 padding 会把 Small 撑成 Medium，现由 `getPreferredSize()` 严格固定 34/42/50 高度、按规范水平内边距 18/28/36 计算宽度。对比图见 `docs/screenshots/before-after-eval-dialog.png`（左药丸、右圆角矩形）。
9. 该轮又暴露两处不一致：登录页「登录」仍显式用 Large 50 而「注册」走 Small 34 → 统一为 Small 34；管理员后台头部的「切换账号」是手写的 `JLabel` + 描边，暗色主题下在亮绿渐变上出现黑色细框 → 换成与学生端相同的 `VButton` Filled Small，去除手写描边。

## 8. 交付物索引

- 设计系统：`gui/theme/`（`DesignTokens`、`DesignMetrics`、`DesignFonts`、`ShadowBorder`、`ThemeAware`）与 `gui/UiTheme.java`。
- 组件层：`gui/ui/` 共 20+ 类（按钮、卡片、chip、表单、表格、格式化、反馈、后台任务、刷新总线等）。
- 界面：`LoginFrame`、`MainFrame`、`AdminFrame`、`ItemEditDialog`、`EvaluationDialog`。
- 字体资源与许可：`src/main/resources/fonts/`。
- 截图：`docs/screenshots/`（24 张 + 索引）。
- 本报告：`docs/UI重构与UX审查报告.md`。

