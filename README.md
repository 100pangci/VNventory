<p align="center">
  <img src="assets/branding/vnventory.svg" alt="VNventory — The collected V" width="180">
</p>

<h1 align="center">VNventory</h1>

<a name="project-top"></a>

<p align="center"><img src=".github/readme-banner.svg" width="100%" alt="Android / Visual novels — Every edition on your shelf"></p>

<p align="center"><a href="#guide-1">功能</a> &nbsp; · &nbsp; <a href="#guide-2">界面与品牌</a> &nbsp; · &nbsp; <a href="#guide-6">备份、隐私与网络</a></p>

<p align="center">把每一盒收藏，都收进书架。</p>

VNventory 是一款面向 Galgame / Visual Novel 实体收藏的 Android 应用。记录的不只是玩过哪些作品，更是：**买了哪个具体版本、拥有几盒，以及每盒最终实际花了多少钱。**

应用无需账号或云服务，收藏和购买记录保存在本机。VNDB 只提供可重新加载的作品与版本元数据；用户的收藏记录才是事实来源。

<a name="guide-1"></a>

## 功能

- **收藏书架**：封面网格与详细列表、搜索、排序；同一版本的多盒始终独立记录。
- **可选盒号**：设置中可开启“显示盒号”，默认关闭；统一控制首页、书架、收藏详情及购买批次中的“第 X 盒”，不影响独立收藏记录。偏好随备份保存，旧备份缺少该字段时关闭。
- **VNDB 作品与版本**：按需搜索和分页，查看发行日期、平台、语言、发行商、JAN/EAN 与包装图。无对应版本时可创建手动版本，之后再绑定。
- **合辑（BOX）收录名单**：选择或绑定版本时可查看收录数量和游戏名，超过三款可展开。购入确认和收藏详情直接列出全部游戏，标题跟随原标题／罗马音偏好。名单按 VNDB 作品 ID 去重，单款版本不另列名单。购买一盒合辑仍只记一盒，计价和分摊方式不变。
- **封面本地缓存**：封面图片缓存在应用数据目录（系统「清除缓存」不会丢），加载失败自动重试；保存收藏或绑定版本时会预热对应封面，断网或网络受限时已缓存的封面仍可显示。
- **标题显示偏好**：一次请求保存原标题与罗马音，设置中可即时切换；新收藏保留双标题快照，离线或清空缓存后仍可切换。版本名显示开关独立，本地搜索同时匹配两套标题。
- **逐盒购买记录**：价格可留空（未记录）或明确填 0；记录币种、品相、日期、店铺/渠道与备注，批量添加也为每盒建立独立记录。
- **常用店铺/渠道**：在设置中维护名称，在收藏或批次表单里直接选择；也可临时填写。管理候选项不会更改历史购买记录。
- **购买批次与成本**：批次创建后可编辑名称、店铺/渠道、日期、默认币种与备注；默认币种变更不转换已有商品或费用。直接选择国际运费、岛内运费、国内运费、手续费或税费，预览整个批次的成本与分摊；历史自定义费用仍可读取和编辑。
- **按需展示价格**：「在书架显示价格」和「显示价格统计」独立设置，默认均关闭；详情始终可查看价格状态。统计仅汇总已记录金额并显示有价格的盒数/总盒数，不要求补齐历史记录。
- **年度消费、预算与汇率定格**：保存外币记录后自动按购买或批次日期定格汇率，失败可手动填写。首页可独立开启「显示今年已花」，无需启用预算或设置限额。累计消费可按原币种展示，也可选择独立的合并显示币种。
- **三种费用分摊**：平均分摊、按价格比例、手动指定；显示未分摊金额，并在保存时再次校验。
- **JSON 备份与恢复**：系统文件选择器导出或导入，可追加或二次确认后覆盖；包含购买记录和可选恢复的常用店铺/渠道。
- **书架风格界面**：首页封面只保留作品名，详情继续显示版本副标题；统一线性导航与功能图标、紧凑视图切换，支持减少动态效果和预测性返回。
- **统一填写体验**：新增和编辑收藏按版本、价格、品相、购买记录、备注分区；金额与币种适配窄屏和大字体，费用选项自动换行，保存区固定在底部。设置采用分组卡片，外观、价格展示和默认货币独立管理。
- **外观设置**：跟随系统 / 浅色 / 深色三段选择，独立动态取色开关（Android 12+），切换立即生效并持久保存；默认跟随系统、使用固定品牌配色。

<a name="guide-2"></a>

## 界面与品牌

新图标的原始 SVG 保存在 [`assets/branding/vnventory.svg`](assets/branding/vnventory.svg)。Android 启动图标、主题单色图标和应用内标记使用从原稿转换的原生矢量，不使用位图或运行时 SVG 库。上一版原稿保存在 [`assets/branding/vnventory-previous.svg`](assets/branding/vnventory-previous.svg)。

矢量资源可用 Python 标准库重新生成并校验：

```bash
python3 scripts/convert-branding.py --check
python3 scripts/convert-branding.py --write
```

界面与返回动效约定见 [`docs/ui-polish.md`](docs/ui-polish.md)；本机测试截图位于 `toolchain/review/ui/screenshots/`，不提交到仓库。

## 技术栈与架构

| 组件 | 版本 / 用途 |
| --- | --- |
| Kotlin | 2.3.21（AGP 9 内置 Kotlin） |
| Android Gradle Plugin / Gradle | 9.4.1 / 9.8.0 |
| Jetpack Compose | Compose BOM 2026.09.00、Material 3 |
| Room | 2.8.5，本地收藏与购买数据 |
| DataStore Preferences | 外观、价格展示、货币和店铺/渠道候选项 |
| Ktor Client | 3.6.0，VNDB Kana API 与两个汇率来源 |
| Coil | 3.6.3，封面与实体包装图 |
| Android SDK | minSdk 26 / targetSdk 37 / compileSdk 37.2 |

应用采用单 Activity、Compose、MVVM 和 Repository，使用轻量手写依赖容器，不依赖 Hilt。源码主要位于 `app/src/main/java/com/vnventory/app/`：

```text
├── core/              结果与错误类型
├── domain/            纯 Kotlin 领域模型、国际化消息键、金额、成本分摊与消费统计
├── data/local/        Room Entity、DAO、数据库与 Migration
├── data/remote/       VNDB Kana API、DTO 与 fx/ 汇率客户端
├── data/backup/       独立于 Room schema 的 JSON 备份格式
├── data/repository/   收藏、订单、设置和备份仓库
└── ui/                Compose 页面、ViewModel、组件、导航与主题
```

用户可见文案位于 `app/src/main/res/values/strings.xml` 和 `messages.xml`。领域层只产生语言无关的消息键，UI 显示时解析资源；新增翻译可放入 `values-<locale>/`，不需要让业务逻辑依赖 Android。细节见 [`docs/localization.md`](docs/localization.md)。

## 金额与成本规则

- 金额使用 `Long` 最小货币单位存储：JPY 以円计，CNY 以分计；输入、格式化统一经过 `domain/model/Money.kt`，不使用浮点金额。商品价格 `null` 表示未记录，`0` 表示已知零价；空白不会转换为 0，也不会自动推算价格。未知价格在升降序排序中均排最后。
- 自动分摊按“模式 + 费用币种”池化计算，并以最大余数法保证总额守恒；计算结果不落库。
- 按价格比例分摊要求本订单商品价格全部已知且币种一致，因为应用不猜价格、不做隐式汇率换算；全部商品价格明确为零时退化为平均分摊。已有比例费用遇到未知价格时保留费用并提示未分摊，不阻止将购买价格清空。平均和手动分摊仍可用于未知价格商品。
- 手动分摊只保存用户指定值：空白代表 0，拒绝非法、负数、超额或不属于当前订单的分配；未分完金额明确显示。
- 比例运算使用 `BigInteger`，各币种汇总进行溢出检查。超出 `Long` 范围时拒绝保存并回滚事务。
- 已记录金额按币种分别满足：**已知商品金额 + 全部费用 = 已记录收藏成本 + 未分摊费用**。缺失商品价格时，这不是完整投入；订单详情显示价格覆盖数量。
- 每条收藏 / 费用可保存一组定格快照（汇率 × 10⁹、实际汇率日期、目标币种、来源）。折算时按每笔记录四舍五入到目标币种的最小单位再相加，原价与费用分摊不变。

### 首页的三个金额为什么不同？

| 入口 | 计入哪些支出 | 使用什么币种 |
| --- | --- | --- |
| 「显示价格统计」中的累计消费 | 所有已填盒价与全部费用，无日期也可计入 | 默认按原币种分列。在「设置 → 偏好设置 → 价格展示」打开「统一消费统计币种」，可单独选择合并显示币种 |
| 「显示今年已花」 | 本自然年的已填盒价和全部费用，独立于预算及价格统计开关 | 年度预算的结算币种 |
| 年度预算 | 按年汇总，默认含费用，选择仅本体价时排除全部费用 | 年度预算的结算币种 |

合并显示币种和预算结算币种各自未设置时，都跟随默认货币。收藏以购买日期归年，缺失时取所属批次日期。费用按批次日期归年。没有日期的记录无法计入年度金额。

例如，一盒日元商品已有 JPY → CNY 快照。预算以 CNY 结算时可以使用该快照。如果把累计消费合并到 USD，这一笔会被排除并计入提示数量。更改合并显示币种不会重新请求汇率。新定格的快照以当前预算结算币种为目标，详见[年度预算与汇率定格](docs/yearly-budget.md)。

## 本地数据与数据库

Room 当前为 **v6**。VNDB 的 VN 与 Release 缓存通过 `release_vn` 多对多关联。保留 v1 → v2 → v3 → v4 → v5 → v6 的非破坏性迁移路径。v1 → v2 调整缓存关联；v2 → v3 将 `owned_copy.priceMinor` 改为 nullable，原价格（包括 0）、ID、快照、订单关联、自增序列和手动费用分摊均保留；v3 → v4 只为 cache 与收藏快照增加 nullable 双标题列，不猜测旧标题类型、不主动联网补齐；v4 → v5 只为 `owned_copy` 与 `expense` 增加 nullable 汇率定格列（`fxRateScaled` / `fxDate` / `fxToCurrency` / `fxSource`），旧事实与快照原样保留，不猜历史汇率。费用旧分类和名称列不删除。

v5 → v6 仅在 `release_cache` 增加可空的 `includedVnsJson`，升级时不联网。新版本列表随原请求缓存作品名单。旧收藏、清除缓存或从备份恢复后，打开缺少名单的收藏详情时，应用只按当前版本 ID 查询 VNDB。成功后同一版本的所有盒子共享缓存，离线也能查看。失败时可以重试，原收藏照常显示。手动版本绑定前不会查询。

每盒新收藏保存作品与版本的原标题、罗马音以及旧标题、封面链接快照。即使 VNDB 缓存变化或清空，用户的购买记录也不受影响。旧收藏没有双标题时，两种显示模式均安全回退旧值；切换不改写收藏。费用自动分摊实时计算；只有手动分摊明细保存到数据库。

外观、常用店铺/渠道、默认货币和价格展示开关保存在 DataStore。`VNventoryBackup` JSON 格式现为 **v2**，可表达 `priceMinor: null`，同时接受 v1 的整数价格及历史费用分类/名称；价格开关随备份保存，旧备份缺少这些开关时使用 false。外观使用可选 `settings.appearance` 字段，包含稳定的 `themeMode`（SYSTEM/LIGHT/DARK）和 `dynamicColor`；旧 v1/v2 备份没有外观字段时保持设备当前外观，新安装默认跟随系统、关闭动态取色。年度预算使用可选 `settings.budget` 字段（开关、结算币种、逐年金额、统计口径），汇率定格快照随每条记录保存；旧备份缺少这些字段时保持本机预算设置，记录显示为未定格，不会按当前汇率补历史。默认货币和店铺列表可单独选择是否恢复；旧备份没有店铺列表时保留本机列表。候选项改名或删除不会重写历史名称。旧应用不支持 v2 备份，请保留升级前的备份以备回退。

<a name="guide-6"></a>

## 备份、隐私与网络

备份仍使用 v2 的向后兼容可选字段扩展：包含 `settings.titleDisplayMode` 和收藏的四个双标题快照字段。旧 v1/v2 缺少模式时恢复为 ORIGINAL，缺少快照字段时为 null，原有 `vnTitle` / `releaseTitle` 不变。`settings.spendingDisplay` 保存统一消费统计开关与合并显示币种，旧备份可从 `convertHomeTotals` 恢复开关。「显示今年已花」单独保存为 `settings.showHomeYearSpending`，旧备份缺少时关闭。字段来源、fallback 与检查器规则见 [`docs/localization.md`](docs/localization.md)。

- 备份通过 Android 系统文件选择器读写，不申请传统存储权限。
- JSON 备份为**未加密文本**，包含价格、店铺/渠道、备注及收藏快照。请存放在可信位置，并在应用外保留副本。
- 追加恢复会重新映射本地 ID，不自动去重；覆盖恢复会替换全部购买事实，并要求二次确认。
- 恢复前验证格式、金额、日期、ID、订单关系和手动分摊；购买事实在单个 Room 事务内提交，之后再写入 DataStore 偏好。如果偏好恢复失败，请先检查已导入的收藏，直接再次追加会产生重复记录。备份不包含 VNDB 缓存或图片文件。
- Android 系统自动备份与数据提取已禁用。卸载应用或清除数据前，请先导出备份。
- 搜索与查看作品时访问 `https://api.vndb.org/kana` 及其返回的图片地址（`t.vndb.org`）。封面会在保存收藏或绑定版本后预热，加载失败自动重试。VNDB 元数据属于缓存，收藏不会自动上传。VNDB 与权利方保留其数据版权，本应用与 VNDB 官方无隶属关系。
- 保存外币记录后，应用会通过 currency-api（jsDelivr / pages.dev）和 Frankfurter 请求汇率。汇率查询只使用币种和日期，不含金额、作品名或备注。失败不影响本地保存。
- 启动或回到前台时，应用会在今天及此前 3 天内选取最多 40 条未定格记录重试，按记录日期筛选，升级或导入的记录也可能符合条件。更早的记录可在「设置 → 年度预算 → 补全历史定格」中处理。补全也会尝试替换目标币种已不符的快照，包括手动填写的快照。

## 构建与测试

本仓库的 Android SDK、Gradle 缓存和 Robolectric 依赖放在已忽略的项目内 `toolchain/`，不需要安装到全局目录。构建环境细节见 [`AGENTS.md`](AGENTS.md)。首次配置需本机已有 JDK 17–21、Python 3、curl、unzip 和 sha256sum：

```bash
VNVENTORY_JDK=/path/to/jdk scripts/setup-android-env.sh

./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew --stop
```

一键检查（离线模式要求依赖已缓存；成功或失败都会停止 Gradle daemon）：

```bash
scripts/check.sh --offline
```

Debug APK 输出到 `app/build/outputs/apk/debug/app-debug.apk`。Debug 包名为 `com.vnventory.app.debug`，正式版为 `com.vnventory.app`，可同时安装且数据相互隔离。迁移旧 Debug 安装中的真实收藏前，请先通过应用内备份导出并在新版本恢复。

测试采用 JUnit、Robolectric、Room 内存数据库和 Compose UI 测试，覆盖金额/分摊、汇率定格与年度预算、数据库迁移、缓存分页与并发请求、备份兼容、商店候选项、资源消息、页面渲染和返回动效。本机没有 AVD；Robolectric 测试不能代替真机上的系统返回手势、IME 和滚动体验验证。

## Release 构建与签名

Release 开启 R8 优化/混淆和资源压缩；配置签名后 APK 使用 v2/v3 签名。Release 签名从仓库外的 `~/.sign/vnventory-release.properties` 读取；也可以通过 `VNVENTORY_SIGNING_PROPERTIES` 指定私有配置文件。文件包含 `storeFile`、`storeType`、`keyAlias`、`storePassword` 和 `keyPassword`。**不要提交签名私钥或密码**；后续更新必须沿用同一签名。

```bash
./gradlew :app:assembleRelease
./gradlew --stop
```

没有本地签名配置时 Debug 构建和测试不受影响；本地仍可执行 `assembleRelease` 生成未签名 APK，但该包不能作为已签名正式版的升级包。已签名 APK 位于 `app/build/outputs/apk/release/app-release.apk`，无签名配置时为同目录的 `app-release-unsigned.apk`。

本地默认版本为 **1.1.2**（versionCode **1001002**）。GitHub Actions 仅接受 `vMAJOR.MINOR.PATCH` 标签，并以标签版本统一 `versionName`、`BuildConfig.VERSION_NAME`、VNDB User-Agent、`VNventory-vMAJOR.MINOR.PATCH.apk` 文件名和 Release 名称；发布前核对 APK 构建元数据中的版本及文件名。`versionCode` 使用 `MAJOR × 1,000,000 + MINOR × 1,000 + PATCH`（`MINOR` 和 `PATCH` 均须小于 1000，结果须为有效 Android 整数）。显式传入不匹配的 versionCode 会失败。

正式 tag 发布必须配齐 `ANDROID_KEYSTORE_BASE64`、`ANDROID_KEYSTORE_PASSWORD`、`ANDROID_KEY_ALIAS` 和 `ANDROID_KEY_PASSWORD`；`ANDROID_KEYSTORE_TYPE` 可选，默认为 `PKCS12`。缺少任意必要 secret、构建失败、APK 缺失或签名校验失败均不发布，不允许用 unsigned APK 兜底。临时签名文件使用私有权限，日志不输出私钥或密码。打标签前应基于实际代码变化编写 `CHANGELOG.md`，版本标题使用 `## [MAJOR.MINOR.PATCH] - YYYY-MM-DD`，分类使用 `###`。Actions 通过 `scripts/release_notes.py` 提取对应版本的已审阅说明用于 GitHub Release，不再根据提交标题生成；版本条目缺失、重复或格式错误时停止发布。发布后仍保留幂等 CHANGELOG 检查，已有版本条目不会被覆盖，bot 的普通分支提交不会触发 tag 发布。

## 当前不包含

账号、云同步、VNDB 账号收藏同步、实时汇率行情与跨币种实时换算、社区、AI、统计图表、多平台或 Web 版本。项目使用 Mozilla Public License 2.0，见 [LICENSE](LICENSE)。

---

<p align="center"><a href="https://github.com/100pangci">100pangci</a> &nbsp; · &nbsp; <a href="#project-top">↑ VNventory</a></p>
