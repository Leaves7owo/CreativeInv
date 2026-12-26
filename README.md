# CreativeInv

CreativeInv — a Forge mod for Minecraft 1.20.1 (Forge 47.3.0), scaffolded by minecraft-dev. The mod id is `creativeinv`; the Java package is `dev.timeyea.creativeinv`.

## Build

```sh
# Windows
gradlew.bat build

# Linux / macOS
./gradlew build
```

产物 `build/libs/creativeinv-<版本号>.jar` 拖入 `mods/` 启动测试；`gradlew runClient`/`runServer`/`runData` 可用。版本号唯一来源是 `gradle.properties` 的 `mod_version`（`build.gradle` 的 `version` 与 mods.toml 均跟随）。

运行单元测试：

```sh
gradlew.bat test
```

若项目位于含中文等非 ASCII 字符的 Windows 路径下，Gradle 测试进程可能无法加载测试类，可把构建目录临时指向 ASCII 路径再运行：`gradlew.bat test -PasciiBuildDir=C:/some/ascii/build`。

## 版本与变更记录

版本号遵循语义化版本，变更记录见同目录的 `CHANGELOG.md`。

## 声明与许可

- 本项目参考了 Slate UI 与 Creative QuickPick 的界面风格与交互；其中 `icons.png` 图标图集复用自 Slate UI（slate-core，MIT 许可证，作者 falling_colud），界面布局与控件绘制思路也参考/改编自 Slate UI，详见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。项目与 Slate UI、Creative QuickPick 及其作者没有隶属或官方关联，也不受其认可或背书。
- 本项目代码以 MIT 许可证发布，见 [LICENSE](LICENSE)。
- 第三方组件（改编自 JEI 15.75.0 的搜索解析代码）的版权与许可证见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)；`LICENSE` 与 `THIRD_PARTY_NOTICES.md` 会随构建打入 jar 根目录。

## 功能概览

- 独立实现的创造模式物品栏（CreativeInv，含深色主题、侧栏分组、最近物品）。侧栏第一级按模组分组：右键任意模组行/标题（折叠时也可右键分隔线）可“移到最前/移到最后/插入到某模组之后…”或重置顺序；插入目标在可搜索的选择器里按模组名/命名空间过滤选择，菜单不再平铺所有模组。固定区顺序保存在 `modOrder`，单标签模组默认收入末尾“其他模组”桶（`otherModOrder`），桶内可正常排序，也可通过插入选择器拉出到固定区或放回桶；多标签模组不会移入“其他模组”。普通标签页拖拽只在所属模组内调整顺序；单标签模组在固定区以“模组图标 + 模组名”一行显示为独立第一级项（点击选中其标签页、右键调整顺序）；“重置标签与模组顺序”可恢复默认。
- 搜索框支持 JEI 风格语法：`@` 模组、`#` 标签、`$` 工具提示，空格 AND、`|` OR、`-` 排除、引号与反斜杠转义；带 JEC 拼音软兼容、右键清空、↑/↓ 搜索历史（保留草稿）。
- 11 套内置主题：经典灰（Classic Gray，经典灰面板、方角经典外观）、经典暗（Classic Dark：深灰面板 `#4F4F4F`、经典斜面亮边 `#666666` / 暗边 `#161616`、白字，槽位 `#383838` 配 `#161616`/`#666666` 经典斜面）、瓷白、宣纸、玫瑰、午夜蓝、黑曜石、翡翠、霓虹紫、酒红金、羊皮纸（Parchment：暖砂色纸面、圆角现代外壳；边框/斜面按 Lithos 资源包物品栏实测色取样——纸底 `#C7A78B`、浅高光 `#D8BCA6`、外暗线 `#575055`、暖褐槽边 `#6A4B33`，槽底保留较深的 `#8A6E58` 与高对比白字物品计数）；所有主题都按文字对比度调校，主题按“面板/文字层 + 容器槽位层 + 外形层”分层。浅色主题使用与面板协调的浅色槽位（羊皮纸使用比纸面更深的暖色槽位以保证物品可辨），深色主题的槽位使用各自主题的 `surface` / `borderStrong` 着色，经典灰由面板色派生经典灰槽位，经典暗使用经典斜面槽位；槽位层的全部颜色（填充、边框、棋盘格第二色、内凹斜面两条边色、高亮）都由主题提供。
- 可选面板纹理层（独立配置 `surfaceTexture`）：可选 `auto`（默认，按 `ThemeTextureDefaults` 推荐表：羊皮纸→纸纹 paper、宣纸→细纸纹 fine_paper、经典灰、经典暗→石纹 stone、其余主题→无）、`none`、`paper`、`fine_paper`、`stone`，以及 4 种后续扩展纹理 `canvas`（帆布/粗纸，经纬粗颗粒）、`leather`（皮革，细密不规则粒面）、`plaster`（灰泥，低频云状斑块）、`micro`（微噪点）。纹理图案不再由主题预设写死，显式选择对任意主题（含深色主题）生效，颜色始终取自当前主题调色板，深色主题的颗粒强度降低；`auto` 回退到主题推荐。所有纹理均为确定性程序化 32×32 平铺，纹理层只负责在主面板内区（避开边框与圆角）平铺底纹，**边框、圆角与斜面始终由主题绘制，快捷栏/最近栏外框仍由主题与槽位样式决定**，物品槽位不叠加纹理；因此切换纹理不会改变面板边框样式或尺寸。纹理按主题签名动态缓存；资源包可用 `assets/creativeinv/textures/gui/themes/<paper|fine_paper|stone|canvas|leather|plaster|micro>/panel.png`（按实际生效的纹理 id）覆盖底纹，缺失或尺寸非法时自动回退程序化/纯色。面板纹理选择器带 2 倍放大的整图块细节预览区（悬停预览 / 当前选中），列表行显示两个完整图块，所有预览按整数倍对齐平铺，不拉伸、不截断。
- 槽位样式（`gridStyle`）4 档，与主题互相独立：内凹斜面（默认）/ 单色（扁平槽底，物品网格、背包页槽位组、快捷栏与最近使用栏使用统一的 1px 分隔线和 1px 外框，不再叠加内阴影/内高光）/ 棋盘格 / 圆角卡片（无描边 16×16 小圆角块，1px 内缩，格间露出 2px 面板底色），样式只决定图案与造型，不再直接读取面板配色；棋盘格的第二槽色由各主题槽位层显式提供（深色主题取 `surface` / `surfaceActive` 组合提亮，浅色向主题背景色混合），物品网格、背包页槽位组、快捷栏与最近使用栏都带外框线；内凹斜面的两条边色也由主题槽位层给出，深色主题自动使用可见的亮边；旧配置中的 `"gridStyle": "theme"` 会按当时主题迁移为显式值（经典灰→内凹斜面，其余→单色）。
- 游戏内配置界面（Forge Mods 列表 → CreativeInv → Config 按钮）：直接复用游戏内设置面板（`CreativeSettingsPanel` + `Popups`），控件顺序、紧凑步进布局、侧栏宽度滑块、主题/槽位样式/面板纹理选择弹层与即时生效逻辑都与创造界面内设置完全一致；修改立即生效并保存到 `config/creativeinv-client.json`。首次加载时若只存在旧版配置文件，会自动迁移其中的设置到新文件（旧文件保留不删；旧文件名与迁移规则见 `CHANGELOG.md`）。
- 创造界面内设置：顶部标题栏左侧的折叠按钮、侧栏底部“界面设置”入口打开的游戏内设置面板（主题 / 槽位样式 / 面板纹理 / 面板尺寸 / 物品格大小滑块 / 侧栏 / 侧栏宽度滑块 96–200 px / 创造栏界面，带实时预览、列数与格数摘要、恢复默认设置），改动即时生效并保存。设置面板采用紧凑布局：主题、槽位样式、面板纹理三行使用固定宽度的步进底板，左右箭头固定在两端，选项文字变化时点击区域不漂移；点击主题行中间区域打开分组主题选择弹层（带“浅色主题 / 深色主题”两个选项卡，一次只显示当前分组，自动定位到当前主题所属组；浅色组：经典灰 / 瓷白 / 宣纸 / 玫瑰 / 羊皮纸，深色组：经典暗 / 午夜蓝 / 黑曜石 / 翡翠 / 霓虹紫 / 酒红金；每张卡片按该主题自身调色板预览，带当前选中标记，支持点击或 Tab 切换分组、滚轮、方向键与回车、Esc 关闭）；点击槽位样式/面板纹理行中间区域打开通用选择弹层（槽位样式为紧凑 2×2 预览；面板纹理为 2 倍放大整图块细节预览 + 整行缩略图，左右箭头仍可快速循环）。主题左右箭头按统一顺序循环：经典灰 → 浅色主题 → 深色主题。“恢复默认设置”和“完成”按钮按当前文字宽度加内边距计算，摘要文本居中显示在两者之间（空间不足时改用“列×格数”紧凑格式，不截断）。面板整体尺寸仍随“自动 / 中等 / 小型”面板尺寸预设等比缩放。深浅分组只用于浏览，不新增“浅色/深色”持久化配置，最终仍以所选主题为准。侧栏与物品网格之间的分隔条也可直接左右拖动，松手后保存并重新居中。`sidebarWidth` 为 `0` 时按窗口自动计算（默认），显式值范围 96–200 px，窗口过小时侧栏优先让位；侧栏折叠时忽略显式宽度。选择“原版”创造栏界面后，下次打开创造模式物品栏将显示原版界面，可在 Mods 列表的配置界面切回 CreativeInv。
- 无 JEC 时使用 Minecraft 自带的 ICU4J 提供拼音搜索回退（全拼/首字母/混合输入、多音字、任意位置匹配）。

## Wrapper

本模板自带 `gradle/wrapper/gradle-wrapper.properties`，钉 **Gradle 8.8**（distributionUrl 指向 `gradle-8.8-bin.zip`，官方 MDK 钉 8.8）；`gradlew` / `gradlew.bat` / `gradle-wrapper.jar` 由脚手架从全局 `assets/templates/common/wrapper/` 复制（wrapper jar 时代无关）。common 的 properties 指向 8.14.3，仅作模板漏放时的兜底，本模板以自带 properties 为准。构建报错先核对 distributionUrl 与 JDK 配对（Gradle 8.8 需 JDK 17+，settings.gradle 的 foojay 可自动装 toolchain，见 minecraft-java-build）。

## Layout

- `src/main/java/dev/timeyea/creativeinv/CreativeInv.java` — `@Mod` 主类 + mod bus / game bus 注册点
- `src/main/resources/META-INF/mods.toml` — mods.toml（`${mod_id}` 等由 Gradle expand 替换）
- `src/main/resources/pack.mcmeta` — pack_format 15
- `build.gradle` — ForgeGradle 6（坐标 `net.minecraftforge.gradle:ForgeGradle:6.0.54`）+ official 映射 + Java 17 toolchain + reobfJar
- `settings.gradle` — foojay 0.7.0 自动装 JDK
