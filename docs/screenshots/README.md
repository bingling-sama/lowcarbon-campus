# UI 重构 GUI 测试截图

全部截图由离屏 GUI 冒烟测试（`java --class-path target/lowcarbon-campus.jar /tmp/GuiSmoke.java`）在最终构建上生成：
构造登录窗口、学生主窗口（7 个页签）、管理员后台（4 个页签）与两个对话框，等待后台加载完成后离屏绘制窗口，
并分别在亮色 / 暗色主题下各采集一套。截图为 PNG，尺寸与实际窗口一致（主窗口 1120×760，登录窗口 1120×868）。

## 亮色主题

| 文件 | 内容 |
| --- | --- |
| `login-light.png` | 登录/注册卡片：渐变 hero、内联规则提示、密码显示切换、主题开关 |
| `student-light.png` | 学生首页：统计卡片、快捷操作、常驻导航、状态栏 |
| `student-publish-light.png` | 发布物品：表单卡片、中文分类、内联校验提示 |
| `student-search-light.png` | 物品检索：筛选条件、仅看在售 chip、场景化空状态、按选中启用的操作 |
| `student-mine-light.png` | 我的物品：表格与危险按钮变体 |
| `student-favorites-light.png` | 我的收藏 |
| `student-circulation-light.png` | 供需流转：内层页签、刷新与待处理提示 |
| `student-evaluation-light.png` | 信用评价：信用分、收到的评价、待评价订单 |
| `admin-light.png` | 管理员后台：用户管理、危险按钮、具名操作提示 |
| `admin-stats-light.png` | 统计报表：统计卡片、分类成交表、更新时间 |
| `item-dialog-light.png` | 修改物品对话框：中文分类、字数提示、内联校验 |
| `eval-dialog-light.png` | 评价对话框：星级评分、评语字数计数 |

## 暗色主题

同套界面各有一份 `-dark.png`：`login-dark.png`、`student-dark.png`、`student-publish-dark.png`、
`student-search-dark.png`、`student-mine-dark.png`、`student-favorites-dark.png`、
`student-circulation-dark.png`、`student-evaluation-dark.png`、`admin-dark.png`、`admin-stats-dark.png`、
`item-dialog-dark.png`、`eval-dialog-dark.png`。

## 控件调整前后对比

`before-after-eval-dialog.png`（左：药丸按钮，右：最终版）：按钮由 `radius: 9999px` 药丸改为 12px 圆角矩形，并严格实现 Small 34 / Medium 42 / Large 50 三档尺寸；取消按钮走 Ghost，只保留一个实心主 CTA。

## 观察要点

- 中文与拉丁文字均正常渲染（无方框字形）；标题、正文、说明、代码字体层级分明。
- 亮/暗两套色板：卡片、表格、输入框、状态 chip、渐变横幅、阴影与文本颜色同步切换。
- 按钮为 12px 圆角矩形（全界面 Small 34px，同组尺寸一致），Filter Chip / Status Chip 保留 pill 以作区分；取消类用 Ghost 文字按钮。
- 每个工具条只有一个实心主 CTA，紧迫提示紧邻主操作，危险操作使用红色变体。
