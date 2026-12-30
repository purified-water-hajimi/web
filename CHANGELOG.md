# 更新日志

## 12.30

- 新增 docs/qa-lab.html 离线测试练习，用三组模拟余额、流水和弹窗数据判断是否需要提 Bug。知识点第 28 篇整理需求评审、测试点、执行步骤、断言、正交组合、弱网和缺陷报告。Chrome 已验证三组答案、错选反馈、重置及 375 和 1280 像素宽度。未连接真实游戏或发布缺陷。

- 新增广告审核弱网测试。ad-platform/ui/tests/network.spec.js 使用 Playwright 分别在请求转发前、真实 200 响应返回后及浏览器接收响应前控制网络。前两种情形界面均报错，商家状态分别为待审核和审核通过。丢失响应后使用旧版本重试得到 409。延迟期间批准、拒绝按钮均禁用。
- check-ad.ps1 -Browser -Offline 在隔离库通过 172 项平台 Java 测试和 10 个浏览器流程，其中包含 3 个新增场景。未重跑其余三站或 JMeter。知识点第 27 篇整理分层测试、等价类、边界值、JTL 复盘和游戏领奖用例，区分浏览器实测与游戏设计练习。

## 12.29

- 修复审核页面跨轮次误操作风险。013_review_version.sql 为原广告补版本 0，重复迁移验证已有版本 2 不变。AdRepository 按编号、待审核状态和版本执行条件更新，批准、拒绝、重提均递增。PendingAd、Review.vue、ReviewApi 与 AdReviewService 传递并检查版本。旧审核客户端需要刷新。
- 新增 RaceTest 两线程竞争和旧页面测试，AdminMvcTest 验证无效版本与冲突，platform.spec.js 验证两位管理员先填写后冲突的界面反馈。check-ad.ps1 -Offline -Load 复测通过 172 项平台 Java 测试、7 个浏览器流程及 1 个 JMeter 联测。本次未重跑其余三站。
- review.jmx 与 votes.spec.js 调用真实隔离平台。首轮循环配置导致超时，修正后 8 个并发请求只有一次批准，7 次冲突，商家页结果正确。Burp Suite 手工观察未执行，步骤与游戏测试面试案例见知识点第 26 篇。

- 商品标签与同类投放。PlatformClient 随浏览事件上报商品名，Tags.java 使用双字符片段、二值 TF-IDF 与余弦相似度，在 9 类商品中识别 19 个用途或属性。移除类目字样，修复“原味即食燕麦”误受原粒样本影响的问题。
- InterestService 和 InterestRepo 只在有效新事件中更新标签，管理员修改后清空。012_tags.sql 与 start-ad.cmd 兼容旧档案，临时库重复执行验证通过。Interests.vue 展示结果，docs/interests.json 同步响应字段。
- AdRepository 与 DeliveryService 在审核、会员、素材和预算过滤后优先选择同类同标签广告。TagTest 新增 23 项，DeliveryTest 和 ViewTest 新增 4 项，platform.spec.js 增加跨站页面断言。check-feed.ps1 -Browser -Offline 最终通过 192 项 Java 和 10 项 Chrome 测试。现场演示和局限见知识点第 25 篇。

- 四站隔离回归通过。check-feed.ps1 -Browser -Offline 完成 165 项 Java 测试和 10 项 Chrome 测试，含新增篮球检查。

- 校正电商插画。ball.svg 复用圆形轮廓并裁切球缝，run.svg 让网点与鞋面共用路径。Shop.vue 等比显示商品，悬停时移动箭头。platform.spec.js 新增三个视口、篮球像素边界和减少动态效果的检查。
- 调整四站操作反馈。News.vue 限制装饰动画时长，feed.css 让榜单反馈不挤动文字，ads.css 为键盘操作所在行增加标记。Chrome 已验证离线预览的四个标签和 11 张图片。设计理由见知识点第 24 篇。

- 四站页面改版。电商 Shop.vue 改为可筛选的插画货架，Seller.vue 可用本地 SVG 填入素材地址。News.vue 使用报刊分栏，Feed.vue 和 feed.css 强化作者与互动反馈。平台 App.vue、admin.css、ads.css 区分当前身份及表格操作。沿用 Vue 和 CSS，支持减少动态效果。
- 新增可选的 demo/load.ps1 和 preview.sql。仅针对平台数据库，按账号所属会员添加示例广告与广告位。临时库重复导入验证通过，未向开发库写入数据。
- platform.spec.js 新增移动货架筛选和示例素材加载检查。修复测试访客相互影响后，四站 Java 165 项、Chrome 9 个流程通过。见[页面与样例](docs/知识点/24-页面与样例.md)。

## 12.28

- 合并 PR #13，在主分支 a7f49a2 完成四站联测。运行 `check-feed.ps1 -Browser -Offline`，使用四个临时 MySQL 库，Java 测试 160 项、Chrome 流程 7 个全部通过。
  - `platform.spec.js` 验证访客 A 看鞋、B 看衣服后，两家媒体分别展示匹配的广告。新闻站衣服广告一次曝光和一次点击扣费 0.11 元，图文站点赞不计广告点击。
  - 核对 `SlotApi`、`BillApi` 和 `DeliveryTest`，确认按登录媒体隔离汇总，跨媒体上报返回 403。尚无按指定媒体查询账单并验证越权返回 403 的接口。详见[四站验收记录](docs/知识点/23-四站验收.md)。

- 新增电商后台修改被拒广告并重新提交。商家在审核记录中查看原因，修改原图地址和预算，沿用原编号回到待审核，旧拒绝原因清空。
  - 电商 `Seller.vue` 复用素材预检与广告表单。`AdApi.java`、`AdService.java` 和 `PlatformClient.java` 通过登录会话、MyBatis、CSRF 令牌和 HTTP 校验商品归属、上架状态、预算及平台回执。
  - 平台 `AdRepository.java` 增加素材地址投影。`AdApi.java`、`AdvertiserAdService.java` 和 `SourceRepo.java` 校验商品与广告的关联，复用原有带商家编号和被拒状态的条件更新。重复提交返回 409，不新增广告。
  - 先写关联、重提和重复请求测试，补测非法输入、跨店和下架。新增 3 个 Java 用例并扩展浏览器流程。隔离库电商 14 项、平台 136 项、Chrome 7 个流程全部通过，使用测试图片，未复跑媒体站。见[电商重新提交与答辩](docs/知识点/22-电商重新提交.md)。

- 新增管理员创建电商或媒体会员、同时分配首个账号，以及给已有启用会员追加员工的功能。
  - `Members.vue` 和 `MemberApi.java` 提供两种操作。后台根据会员类型分配角色，账号全平台唯一，未登录、无权限和缺少 CSRF 令牌分别校验。
  - `MemberService.java`、`PlatformMember.java`、`MemberRepo.java` 和 `UserRepository.java` 复用现有表结构。Spring 事务保证账号冲突时撤销新会员，PasswordEncoder 计算密码哈希。
  - 先写新建、员工登录和重复账号回滚样例，再补权限及非法输入。平台新增 5 项 MockMvc 测试及 1 个浏览器流程，平台 Java 141 项、Chrome 6 个流程全部通过，未重跑其余三站。见[会员管理答辩](docs/知识点/09-会员管理.md)。

- 新增电商后台按商品查询广告审核记录。商家可以核对每条广告的编号、名称、预算、审核状态和拒绝原因。下架商品仍可查，刷新失败时提示重试。
  - 电商 `Seller.vue`、`AdApi.java`、`AdService.java` 和 `PlatformClient.java` 通过登录会话、MyBatis 商品归属检查和 HTTP GET 按需查询。平台故障返回 502，成功但无记录返回空数组。
  - 平台 `SecurityConfig.java`、`AdApi.java`、`AdvertiserAdService.java` 和 `AdRepository.java` 限定投放商角色，按会员和商品编号关联两张平台表。无需跨库访问或同步状态副本。
  - 首轮 `MerchantAdTest.readsApproval` 在同一事务中读到旧状态。改用五列接口投影后保留原断言，隔离库复测电商 12 项、平台 135 项、Chrome 7 个流程全部通过。新增 5 个 Java 用例并扩展浏览器提交、拒绝、刷新流程，未重跑新闻和图文站。见[审核结果查询与答辩](docs/知识点/21-审核结果查询.md)。

- 新增从电商在售商品直接创建广告的流程。商家填素材地址和预算，电商后端核对商品归属与上架状态，读取真实名称及类目，经 HTTP 提交到广告平台，返回广告编号和审核状态。管理员可查看图片与预算。
  - `Seller.vue`、电商 `AdApi.java`、`AdService.java`、`SellerMapper.java` 和 `PlatformClient.java` 负责表单、归属校验和跨站认证。平台 `AdApi.java` 兼容原有直接提交。
  - `011_ad_sources.sql`、`SourceRepo.java`、`AdvertiserAdService.java` 使用会员和请求编号联合主键、行锁及事务处理重试。`PendingAd.java`、`AdReviewService.java`、`Review.vue` 展示审核资料。
  - 首次测试直接通过 JDBC 修改商品状态后读到旧值，改用真实上下架接口复测。隔离库下电商 10 项、平台 132 项、Chrome 7 个流程通过，包含重复提交、伪造字段、下架和平台异常。使用模拟图片，未重跑媒体站。见[跨站广告提交与答辩](docs/知识点/20-跨站广告提交.md)。

- 新增电商商家后台。seller 使用本地账号登录，能新增、修改、下架和重新上架自有商品。原有商品升级后归 seller，商城只展示在售商品。
  - `002_sellers.sql` 增加账号、商品归属和上架状态。`ShopSecurity.java` 使用 Spring Security 表单登录、密码哈希和 CSRF 防护。`SellerApi.java` 从登录身份取得归属，`SellerService.java` 校验价格和类目，`SellerMapper.java` 用 MyBatis 限制更新范围，`ProductMapper.java` 对下架商品拒绝详情查询。
  - `start-shop.ps1` 首次设置独立密码，`Seller.vue` 管理商品，`Shop.vue` 按类目展示新商品。`SellerTest.java` 验证权限、非法输入与上下架。电商 8 项、平台 130 项 Java 测试通过。修正 Playwright 重复生成密码的问题后，7 项浏览器流程通过。本轮使用隔离库，未在真实开发库升级。见[答辩与演示](docs/知识点/19-商品管理.md)。

## 12.24

- 新增独立图文站“拾刻”。Vue 3 实现动态广场、三张预设配图、搜索、话题、点赞和评论。图文站独用 8084、MySQL 3310、course_feed 和 FEED_SESSION。
  - `feed/compose.yaml`、`schema.sql` 和 `PostMapper.java` 负责独立持久化，联合主键避免重复点赞。`FeedApi.java` 和 `FeedService.java` 校验访客、内容及配图。`Feed.vue`、`feed.css` 处理桌面与移动端交互。
  - `Promo.vue` 和 `AdClient.java` 使用 feed 媒体身份请求首条动态后的广告，分别上报曝光和点击。新闻站与图文站使用相同广告位编号，账单按媒体隔离。
  - 运行 `check-feed.ps1 -Browser -Offline`，图文 5 项、新闻 5 项、电商 4 项、广告平台 130 项和 Chrome 6 个流程全部通过。普通点赞未计为广告点击，两家媒体各点击一次后各自显示 1 次。使用隔离库和模拟广告图片。见[图文站知识点](docs/知识点/18-图文站.md)。

- 新增新闻广告曝光、点击及结算。演示费率为曝光 0.01 元、点击 0.10 元。媒体按广告位看收入，商家按广告看花费和剩余预算。
  - `010_bills.sql`、`BillRepo.java` 和 `BillService.java` 通过唯一键、行锁和事务防止重复结算，校验余额及投放归属。`Ads.vue`、`Slots.vue` 展示统计。
  - `News.vue` 在图片进入视口后上报曝光，点击打开大图。`NewsApi.java` 和 `AdClient.java` 校验会话归属并通过媒体账号转发事件。
  - 新闻 5 项、电商 4 项、平台 130 项 Java 测试通过。首次浏览器检查发现循环内弹窗引用为数组，移到列表外并补充弹窗断言后，6 个 Chrome 流程复测通过。10 元广告曝光并点击一次后剩余 9.89 元。见[广告结算](docs/知识点/17-广告结算.md)。

- 新增独立新闻站“江岸日报”。Java 25、MyBatis 和独立 MySQL 提供示例新闻，Vue 支持展开正文与切换访客。新闻站通过 HTTP 请求广告平台，不跨库查询。
  - `news/compose.yaml`、`schema.sql` 和 `StoryMapper.java` 管理新闻库。`NewsApi.java`、`NewsService.java`、`AdClient.java` 分开处理请求、新闻查询和平台认证。`News.vue` 将广告放在头条下方，图片失效时收起。
  - `check-news.ps1 -Browser -Offline` 通过新闻 4 项、电商 4 项、平台 127 项、Chrome 6 项。两位访客在电商浏览不同商品后，新闻页面同位分别显示运动鞋和衣服。测试使用临时数据库和模拟素材。详见[新闻站](docs/知识点/16-新闻站.md)。

- 新增媒体广告位试投。检查媒体归属、广告位状态、商家状态、审核结果、素材和剩余预算，优先匹配兴趣，未命中时随机选通用广告。
  - `009_delivery.sql` 新增分发记录和花费表。`DeliveryApi.java`、`DeliveryService.java`、`SlotRepo.java` 和 `AdRepository.java` 在事务中选择广告并记录投放编号，`Slots.vue` 展示结果。试投不扣费。
  - `DeliveryTest.java` 和 `platform.spec.js` 覆盖同位不同访客、通用兜底、无广告、预算不足与权限。平台 127 项、Chrome 5 项通过。见[精准投放](docs/知识点/15-精准投放.md)。

- 新增新闻站和图文站的媒体账号及广告位管理页。可新增、查看、停用和恢复广告位。不同媒体允许同编号，不能互相修改。
  - `start-ad.cmd` 与 `AccountSetup.java` 初始化缺少的账号，`SecurityConfig.java` 限制角色。`008_slots.sql` 用联合唯一键防重，`SlotRepo.java` 按归属查询和更新。`Slots.vue` 通过 `SlotApi.java` 调用 `SlotService.java`。
  - 平台 123 项测试通过。会员页测试最初同时匹配行标题和确认提示，改用行标题定位后 Chrome 5 项全部通过。见[媒体广告位](docs/知识点/14-媒体广告位.md)。

- 新增广告投放类目。商家选类目后，商家列表与管理员审核页显示相同的值。已有广告和未传类目的旧请求默认通用，非法类目拒绝入库。
  - `007_ad_category.sql` 增加字段，`Category.java` 复用兴趣词表，`AdApi.java` 提供类目选项，`AdvertiserAdService.java` 校验并保存。`AdForm.vue`、`Ads.vue` 和 `Review.vue` 负责选择与展示。
  - 集中运行 `./check-ad.ps1 -Browser -Offline`，120 项平台测试和 4 项浏览器测试通过。详见[投放类目](docs/知识点/13-投放类目.md)。

- 新增独立电商站。用 Vue 3 展示四件商品，打开详情才上报。用 MyBatis 显式查询商品类目，两个站点通过 HTTP 通信，各自使用独立 MySQL。
  - 对应 `shop/ui/Shop.vue`、`ProductMapper.java`、`ProductService.java`、`ViewClient.java`、`shop/compose.yaml` 和 `start-shop.ps1`。
- 新增平台浏览接收接口。Spring Security 确定商家身份，JPA 事务、联合主键和条件更新共同防止重复事件或旧浏览覆盖新兴趣。
  - 对应 `006_views.sql`、`ViewApi.java`、`InterestService.java` 和 `InterestRepo.java`。
- 新增双站联测。在隔离库运行 `./check-shop.ps1 -Browser -Offline`，电商 4 项、平台 117 项、Chrome 5 项全部通过。demo-c 从坚果切换到运动鞋再到衣服，demo-d 保持篮球。
  - 对应 `ShopTest.java`、`ViewTest.java`、`platform.spec.js`。设计和复现步骤见[浏览上报](docs/知识点/12-浏览上报.md)。

## 12.23

- **新增管理员兴趣档案管理。** 在 [兴趣档案](http://localhost:8081/admin/interests) 按访客标识查询、首次设置和修正类目。切换标识时清空旧表单，避免把修改保存给另一个人。本次未接入电商上报和广告匹配。

  - **数据层** `005_interests.sql`、`start-ad.cmd`、`Interest.java` 和 `InterestRepo.java` 以访客标识为主键，用 MySQL 冲突更新保证一人一行。临时旧库两次执行 005 后保留了 4 条广告、2 个会员和测试档案。
  - **接口与展示** `InterestService.java` 校验访客和类目，`InterestApi.java` 提供 GET 和 POST，`PageApi.java`、`App.vue` 和 `Interests.vue` 接入管理员页面。附 [OpenAPI 文件](docs/interests.json)和[答辩笔记](docs/知识点/11-兴趣档案.md)。
  - **测试** `InterestTest.java` 首批 5 项在旧版本中 3 项返回 404，另 2 项权限测试通过。实现后追加非法输入、重复保存、匿名访问和媒体越权 4 项。Java 25 全量 111 项通过，零失败、错误或跳过。`platform.spec.js` 增加切换访客、修改和刷新验证，Chrome 共 4 组通过。未在 Apifox 客户端实测导入。

- **合入 Vue 和 REST 迁移。** [PR #8](https://github.com/purified-water-hajimi/web/pull/8) 两项 CI 通过，按确认的 `4d9f6a4` 合入主分支，合并提交 `881c9a8`。从该提交建立 `feature/interests`。

- **将广告平台整体迁移到 Vue 3、Vite 和 Spring Boot REST。** 保留商家广告、编辑、审核、会员管理的网页地址和 8081 端口。数据库、Service、Repository 和站点边界保持不变。

  - **后端** `668de0b` 先在原页面旁增加 `AdApi.java`、`ReviewApi.java`、`MemberApi.java`、`SessionApi.java` 和 `ApiErrors.java`。业务接口返回 JSON，`SecurityConfig.java` 同时限制页面和接口的访问角色。商家身份从登录信息取得，POST 继续验证 CSRF 令牌。
  - **前端** `17fc1fa` 切换到 `ad-platform/ui/src`。`App.vue` 共享导航，`api.js` 统一处理请求。`Members.vue` 和 `Review.vue` 在接口成功后更新列表。`Ads.vue` 和 `AdForm.vue` 分别管理筛选和输入，保留图片预检、错误回填及重提高亮。原页面表单 POST 路径迁至 `/api`，请求及响应见 [README](README.md)。
  - **构建** `build-ui.ps1` 用锁文件安装依赖并构建 Vue，`start-ad.cmd` 和 `check-ad.ps1` 共用。Maven 将页面资源打进应用，移除 Thymeleaf 依赖。补齐本机 Maven 插件依赖，单独备份增量编译残留的页面资源，重新检查 JAR，确认只有当前静态入口和资源。
  - **测试过程** 迁移前 93 项通过。先写 5 项接口测试，旧版均因缺少路由而失败。接好 API 后 98 项通过。切换前端时两项旧断言仍在读取 ModelAndView，改为验证错误 JSON 和数据库状态。补 4 项权限与输入边界后，Java 25 在独立 MySQL 上通过 102 项，零失败、错误或跳过。
  - **浏览器** `platform.spec.js` 使用 Playwright 在无头 Chrome 验证 3 组流程。首次高亮断言加载了修改前的构建包。重新从暂存内容构建，3 组均通过，覆盖会员启停、广告审核、素材加载失败、预算纠正、重提、窄屏与刷新。图片请求由测试模拟。详见 [Vue 与 REST](docs/知识点/10-Vue与REST.md)。

- **合入会员管理和 Java 25。** [PR #7](https://github.com/purified-water-hajimi/web/pull/7) 的两项检查通过，按已确认的 `37942e7` 合入主分支，合并提交为 `219c72e`。从同步后的主分支新建 `feature/rest-ui`。

- **管理员可以查看、筛选、停用和恢复电商及媒体会员。**

  - **页面与请求** `nav.html` 给 `pending-ads.html` 和 `members.html` 提供统一入口，`admin.css` 区分当前栏目和操作结果。停用前显示组织名称和影响范围。`MemberController.java` 在 POST 后重定向回原筛选列表，显示一次操作提示。
  - **业务与数据** `MemberService.java` 将会员整理为 `MemberRow.java`。`MemberRepo.java` 用编号和目标状态作更新条件，重复停用不会把会员重新启用。复用登录服务对组织和个人的双重检查，只修改会员状态，保留员工原有设置，无需迁移数据库。
  - **测试** 改动前 79 项通过。`MemberMvcTest.java` 先写 5 项，旧代码有 4 项因缺少接口返回 404，缺少 CSRF 令牌的用例已通过。实现后再加 9 项，覆盖重复操作、筛选、个人停用、权限、非法输入和导航等。合计 93 项通过，无失败、错误或跳过。
  - **实际请求** 用独立 MySQL 和临时端口启动网站，提交真实表单并检查跳转和提示。停用会员 1 后，`merchant` 从 200 变为 401，`merchant-b` 仍为 200。重新启用后前者恢复 200。未手动检查浏览器布局。详见[会员管理笔记](docs/知识点/09-会员管理.md)。

- **合入数据库登录。** [PR #6](https://github.com/purified-water-hajimi/web/pull/6) 的两个检查通过，按确认的版本 `c52ed43` 合入 `main`，生成合并提交 `6e87c2e`。会员管理基于此版本独立开发。

- **项目统一使用 Java 25。** 将工作区已有的 `pom.xml` 和 `ad-check.yml` 版本变更纳入项目。现在 Maven 编译目标和 CI 都为 25。调整 `use-jdk.ps1`，让 `start-ad.cmd` 和 `check-ad.ps1` 选中相同主版本并同步设置进程的 `JAVA_HOME` 和 `Path`。没有匹配的 JDK 时停止并提示。

  - **验证** 复现了 Maven 使用 25 而终端 Java 使用 21 的情况。修复后两者均为 25.0.1，另测缺少 JDK、重复执行和终端配置。用独立副本通过 93 项测试，并从 Spring Boot 日志确认运行版本。检查方法见[本地环境](docs/知识点/08-本地环境.md)。

- **将 Spring Security 的 HTTP Basic 登录接到 MySQL。**

  - **认证与数据范围** `AccountService` 实现 `UserDetailsService`，由 `SecurityConfig` 配置密码校验和角色限制。`MerchantController` 从认证对象取得会员编号。移除 `MerchantAccounts` 的内存映射、匿名访问商家 1 的入口及 `ads.html` 的旧提示。
  - **首次启动** `start-ad.cmd` 仅在账号表为空时提示设置三个网站密码。`AccountSetup` 在事务中复核空表并对密码做哈希，`UserRepository.seedUsers` 一次写入三条记录。重启沿用原账号。开发库未写入测试账号。
  - **测试先行** 旧实现跑 `DbLoginTest` 的 5 个核心样例有 4 个失败。初始化逻辑先写 2 项，再补 6 项边界用例。联调中强制无状态会话导致 5 个连续提交用例出现 403，恢复原表单会话策略，保留 CSRF 校验。同一会话里停用账号或修改密码后，旧凭据返回 401。
  - **验收** `AdminMvcTest`、`MerchantMvcTest` 使用 `LoginFixture` 创建数据库身份。Java 21 与 25 各通过全部 79 项测试。使用随机初始化凭据和独立临时 MySQL 实际启动两次，第二次不再传入初始化密码。两次均验证匿名访问 401、三账号访问各自页面 200、商家进入审核页 403。未手动验证浏览器输入密码的交互。

- **适配 Windows 本地 JDK。** `use-jdk.ps1` 供 `start-ad.cmd` 和 `check-ad.ps1` 使用。当默认 JDK 21 低于当前工作区目标 25 时，在本次进程内选用已安装的 Adoptium 25。未改变系统配置和仓库的 Java 目标版本。

- **整理项目带教笔记和命名约定。** 在 [知识点目录](docs/知识点/README.md) 整理 8 个主题，更新 `AGENTS.md`、`README.md`、`docs/accounts.md`。缩短自定义控制器、测试类和方法名，保留框架规定的接口、异常类型与派生方法名。

- **依次合入双商家隔离和账号数据层。** [PR #4](https://github.com/purified-water-hajimi/web/pull/4) 与 [PR #5](https://github.com/purified-water-hajimi/web/pull/5) 各通过 2 项 GitHub 检查，分别合入为 `883dd6b` 和 `3496887`。同步主分支后从后者开始开发账号服务。

- **新增数据库账号登录资格判断，网站暂时沿用内存登录。**

  - **对应文件** `AccountService.java` 在只读事务里查询账号，检查个人和会员状态。`LoginUser.java` 保留角色、会员编号以及认证所需的密码哈希。`docs/accounts.md` 说明启用条件及网站接入范围。
  - **技术与设计** 在 `AccountServiceTest.java` 中将加载方法交给 Spring Security 的 `DaoAuthenticationProvider`，由框架校验密码，`ProviderManager` 在成功后清除凭据。`UserFixture.java` 为不同测试生成共用的随机测试密码及哈希，测试写库后回滚。
  - **验收** 首批 7 项覆盖三种角色、员工或媒体停用、密码错误和未知账号。首次发现 3 条角色断言误把列表与集合直接比较，修正为比较完整权限集合。追加 3 项覆盖管理员停用、整家商户停用影响范围和同角色不同会员。Java 21 与 25 下各运行 66 项测试，全部通过。未切换网页认证。

- **更新测试流程。** `AGENTS.md` 约定后续每个功能先写首批样例，实现后补充边界和异常样例，两批与已有测试一起验收。

## 12.21

- **新增按用户名读取账号、角色和会员的查询。**

  - **对应文件** `UserRepository.java` 提供账号查询，`UserRepositoryTest.java` 验证查询结果，`docs/accounts.md` 记录方法名和 SQL 的对应关系。两组测试通过 `UserFixture.java` 共用创建账号的逻辑，`AccountSchemaTest.java` 继续覆盖表约束和实体映射。
  - **技术与设计** Spring Data JPA 从 `findByUsername` 推导查询条件，用 `Optional` 表达查无此人。本次查询通过 `@EntityGraph` 加载角色和会员，账号停用状态留给后续认证逻辑判断。接口只开放按用户名查询。
  - **验收** 在隔离 MySQL 中验证相似用户名、无会员的管理员、停用账号及不存在的用户名。Hibernate 日志显示按用户名绑定参数，左连接会员表，保留没有会员的管理员。Java 21 和 25 下均通过全部 56 项测试，原有 52 项无回归。网站登录方式未变。

- **将账号、角色和会员三张表映射成 Java 实体。**

  - **对应文件** `PlatformUser.java`、`PlatformRole.java`、`PlatformMember.java`、`AccountSchemaTest.java`、`docs/accounts.md` 和 `README.md`。现有登录仍使用内存账号。
  - **技术与设计** 用 JPA 的 `@ManyToOne` 和 `@JoinColumn` 从账号单向关联角色和会员。每个账号必须有角色，管理员允许无会员。账号和会员各自保留启用状态，方便区分员工离职和整家会员停用。关联按需加载，避免在角色和会员中额外维护账号列表。
  - **验收** 新增 3 项映射测试，用 JDBC 插入记录，再由 Hibernate 读取管理员、停用的商家账号和所属媒体已停用的账号。Java 21 与 25 下均通过全部 52 项测试。开发库备份后单独执行 004，原有 9 条广告逐条比对一致，只读连接的 Spring 启动校验通过。

- **为广告平台新增用户、角色与会员表，保留当前内存登录。**

  - **对应文件** `004_platform_accounts.sql`、`AccountSchemaTest.java`、`docs/accounts.md` 和 `README.md`。文档包含表关系图和旧库升级方法。
  - **技术与设计** 账号用于登录，角色区分系统管理员、广告投放商和广告位提供者，会员编号划分数据范围。一个会员可关联多个账号。用唯一索引防止重复用户名，用检查约束和组合外键限制角色与会员归属。不预置密码，不改动广告表。
  - **验收** 新增 6 个 MySQL 约束测试，完整测试从 43 个增加到 49 个，全部通过。另在临时旧库中验证 5 条广告升级前后完全一致，再次执行 004 后保留已修改的会员名称与停用状态。开发数据库未改动。

- **按登录账号隔离两家演示商户的广告。**

  - **实现** `MerchantAccounts.java` 绑定两个内存账号和商家编号，`SecurityConfig.java` 在启用账号后保护商家页面。`AdvertiserAdController.java` 从 Spring Security 提供的 Principal 取得登录身份，`AdvertiserAdService.java` 将对应商家编号用于查询、创建、编辑和条件更新。页面显示登录账号，`start-ad.cmd merchants` 可启用双账号演示。
  - **验收** `AdvertiserAdControllerTest.java` 验证商家 B 登录后即使提交 `merchantId=1`，数据库中的归属仍为 2。商家 B 修改商家 A 的广告返回 403，原记录不变。JDK 21 和 25 下各通过 43 个测试，两个独立的 Chrome 会话分别看到篮球广告和咖啡机广告。
  - **范围** 基于 PR #3 的版本开发。未接入数据库会员表。未设置任何商家密码时仍保留本机匿名演示模式。

- **商家可以在广告列表中修改被拒广告并重新提交。**

  - **页面和交互** `ads.html` 复用创建与编辑表单，`ads.css` 适配宽屏和手机。编辑时展示原名称、拒绝原因和已有素材、预算。输入无效时保留本次输入。成功后重定向到待审核列表并高亮原编号，刷新后提示消失。
  - **权限和数据** `AdRow.java` 增加编号，公开列表不输出原素材与预算。`SecurityConfig.java` 限制编辑页角色，`AdvertiserAdController.java` 通过 `AdvertiserAdService.java` 和 `AdRepository.java` 读取本商家的被拒广告。`Ad.java` 提供只读访问方法，`AdEdit.java` 传递编辑字段。`start-ad.cmd merchant` 支持启动时输入临时密码。
  - **验证结果** `AdvertiserAdControllerTest.java` 新增 3 个测试，并加强错误回显及成功跳转断言。JDK 21 与 25 均从原有 37 个用例扩展到 40 个且全部通过。用临时 MySQL 和无头 Chrome 验证登录、取消、错误回显、成功重提、旧编辑链接、新建广告和三种屏幕宽度，图片响应由测试模拟。

- **修复新测试库中演示广告名称和拒绝原因乱码。**

  - **对应文件** `ad-platform/demo/db/002_insert_demo_ads.sql` 在导入前指定连接字符集为 `utf8mb4`。浏览器复测确认“篮球广告”和“图片未显示完整商品”显示正常。该修复作用于后续导入，不改写已有记录。

- **商家可以通过 POST 接口重新提交被拒广告。**

  - **对应文件** `AdvertiserAdController.java` 读取广告编号、素材地址和预算，`SecurityConfig.java` 校验角色和 CSRF 令牌，`AdvertiserAdService.java` 与 `AdRepository.java` 校验广告归属。接口约定见 `README.md`。
  - **技术与设计** 先校验归属，写库时再次用广告编号、商家编号和被拒状态限制更新。成功后重定向到待审核列表，重复提交返回 409。表单无效时保留输入，其他商家的广告和不存在的广告统一返回 403。演示账号只对应商家 1，编辑按钮和真实多商家登录尚未接入。
  - **验证结果** `AdvertiserAdControllerTest.java` 新增 9 个测试。MockMvc 从列表页获取会话和令牌，模拟登录及提交，直接查询隔离 MySQL 核对数据。改动前 28 个测试通过，改动后 JDK 25 工作区与 JDK 21 暂存版本均通过 37 个测试，无失败、错误或跳过。

## 12.20

- **升级 Java 运行时到 25。**

  - **对应文件** `ad-platform/demo/pom.xml`、`.github/workflows/ad-check.yml`、`README.md`。
  - **技术与设计** Maven 模块目标和 GitHub Actions 分别将 Java 21 更新为 Java 25，README 固化新的验证环境；应用代码、依赖和业务行为保持不变。
  - **验证结果** 使用 JDK 25 编译主源与测试源，并通过隔离 MySQL 的 `check-ad.ps1` 复测。验收证据以升级完成后的进度记录为准。

- **新增商家重新提交被拒广告的后端逻辑。**

  - **对应文件** `AdvertiserAdService.java`、`AdRepository.java`、`AdvertiserAdServiceTest.java`。
  - **技术与设计** 新建和重新提交共用素材地址与预算校验。通过一条 JPQL 更新同时匹配广告编号、演示商家编号和被拒状态，保留原编号与名称，更新素材和预算，清空旧拒绝原因并转回待审核。根据受影响的行数判断是否成功，避免重复点击覆盖第一次提交。
  - **验证结果** 在独立 MySQL 中用 JdbcTemplate 回查记录。新增 4 个测试，覆盖原记录更新与重复提交、其他商家的广告、待审核及已通过的广告、无效素材地址和预算。全套测试从 24 个增加到 28 个，全部通过。当前商家编号仍为演示值，重新提交的 HTTP 接口和页面尚未接入。

- **固化分层约束和自动验收流程。**

  - **对应文件** `AGENTS.md`、`README.md`、`.github/pull_request_template.md`、`check-ad.ps1` 和 `.github/workflows/ad-check.yml`。
  - **技术与设计** 用同一份 PowerShell 脚本执行本地与 GitHub Actions 检查。通过随机回环端口连接临时 MySQL，按顺序加载建表、演示数据和字段变更脚本。每次检查从空库开始，结束后释放临时容器。
  - **验证结果** 本地隔离环境中 24 个测试通过。独立反例验证了 Web 层直接导入 Repository 时，脚本会在启动数据库前中止。浏览器交互和任务验收条件保留人工复核。

- **按职责整理广告平台的 Java 包，保留现有接口。**

  - **对应文件** 两个 Controller 和对应的 MockMvc 测试移入 `controller/`，`Ad.java` 和 `AdRepository.java` 分别移入 `entity/` 与 `repository/`，`AdRow.java` 和 `PendingAd.java` 移入 `dto/`。同步更新 `AGENTS.md` 与 `check-ad.ps1`。
  - **技术与设计** 由 `AdvertiserAdService.toRow()` 将数据库实体转换为页面数据，DTO 只保留展示字段。共享的广告审核状态仍由 `domain/AdStatus.java` 定义。保留 Spring Boot 启动类和根包，页面路径、表结构与审核规则不变。
  - **验证结果** 用临时 MySQL 运行检查，改名前后 JDK 25 均通过 28 个测试，独立导出的 JDK 21 版本也通过 28 个测试。单独构造的 Controller 直接导入 Repository 的示例被分层检查拦截。

- **分批整理审核和商家提交代码，保留原有接口。**

  - **对应文件** `AdminAdController.java`、`AdReviewService.java`、`AdvertiserAdService.java`、`ad-submission.js`。
  - **技术与设计** 内部变量改为 `reviewSvc`、`adRepo`、`submitBtn` 等简写。五个业务接口和表单参数保持兼容。统一 Java 缩进，移除无效导入和项目模板注释。
  - **版本管理** 在功能分支保存拒绝操作和测试，在独立分支分六批提交。每批修改后都执行测试，便于定位回归并单独回退。

- **统一广告状态和页面数据结构。**

  - **对应文件** `AdStatus.java`、`Ad.java`、`AdRepository.java`、`AdRow.java`、`PendingAd.java`。
  - **技术与设计** 使用共享枚举和 Hibernate 字符串映射兼容现有 MySQL 字段。通过 Java record 明确商家列表和待审核列表各自需要的数据。
  - **答辩要点** 审核更新同时检查编号和待审核状态。重复审核时受影响行数为零，保留第一次审核的结果和原因。

- **完善表单错误反馈，增加回归测试。**

  - **对应文件** `AdvertiserAdController.java`、`AdFixture.java`、`AdReviewServiceTest.java`、`AdminAdControllerTest.java`、`AdvertiserAdControllerTest.java`。
  - **技术与设计** 缺失或非数字预算返回原表单并提示原因。拒绝原因与浏览器输入框统一按 UTF-16 长度限制。MockMvc 分别检查缺少 CSRF 令牌和模拟商家角色越权。商家列表仍使用演示商家编号。
  - **验证结果** 在独立目录从提交 `9cf5366` 全新编译，连接本机 Docker 中的开发数据库，24 个测试全部通过。测试前后广告均为 9 条，未发现测试广告残留。另用 Node 模拟图片加载失败、超时、地址变化和重复提交。

## 12.09

- **实现只批准待审核广告的规则。**

  - **对应文件** `AdRepository.java`、`AdReviewService.java`。
  - **技术与设计** Repository 用 Spring Data JPA 的 `@Query`、`@Modifying` 和 `@Transactional` 执行 JPQL 更新。更新语句同时匹配广告 ID 和 `PENDING` 状态，再把状态改为 `APPROVED`。Service 将更新行数转为批准成功或失败。
  - **答辩要点** 第一次批准改变状态。重复批准时，原记录已不满足更新条件，因此更新 `0` 行。状态条件放在更新语句里，可以让数据库在同一次操作中判断并修改记录。

- **新增审核集成测试，排查测试运行中的环境和目录问题。**

  - **对应文件** `AdReviewServiceTest.java`、`ad-platform/demo/pom.xml` 和 `compose.yaml`。
  - **技术与设计** 用 `@SpringBootTest` 加载真实的 Service 和 Repository。测试通过 `JdbcTemplate` 插入并查询一条独立的测试广告，结束时回滚数据。启动容器后让测试连接本地 MySQL，用 Maven 的 `-f` 指定广告平台的 POM，并把测试类放到 `src/test/java`，让 Maven 在测试编译阶段加载 JUnit 和 Spring Boot 测试库。
  - **验证与展示** 第一次批准返回成功，数据库状态为 `APPROVED`，第二次批准返回失败。测试输出为 `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0`。

- **使用功能分支和 PR 合入审核改动。**

  - **对应文件** 审核 Repository、Service 和集成测试。
  - **版本管理** 先用 Git stash 保存审核练习中的改动，再切到 `feature/ad-review` 恢复它们。将这三个文件提交为 `b71b9f2`，推送分支并通过 PR #1 合入 `main`。合并提交是 `477718f`，本地 `main` 已同步到同一提交。

## 12.05

- **搭建广告平台的 MySQL 开发环境。**

  - **对应文件** `compose.yaml`、`.gitignore`、`ad-platform/demo/db/001_create_ads.sql` 和 `002_insert_demo_ads.sql`。
  - **技术与设计** 用 Docker Compose 启动 MySQL 8.4，将容器的 `3306` 映射到本机 `127.0.0.1:3307`。数据保存在 Docker 命名卷里，数据库密码从被 Git 忽略的 `.env` 提供。两份 SQL 分别负责建表和导入演示数据。
  - **验证与展示** 查到两个演示商家的四条广告。两家各有一条被拒广告，可以用来验证商家之间的查询范围。

- **把广告列表接到 MySQL，保留审核状态筛选。**

  - **对应文件** 广告平台的 `pom.xml`、`application.properties`、`Ad.java`、`AdRepository.java` 和 `AdvertiserAdService.java`。
  - **技术与设计** Maven 加载 Spring Data JPA 和 MySQL 驱动。Hibernate 把 `ads` 表的记录映射为 `Ad` 对象，并在启动时检查表结构。Repository 按商家 ID 和审核状态查询，Service 把结果整理成页面需要的名称和状态。身份在此阶段使用固定的演示商家 ID。
  - **验证与展示** 全量列表显示商家 A 的三条广告。打开 `/advertiser/ads?status=REJECTED` 只显示篮球广告。先后打开两个页面时，MySQL 的相关查询计数增加两次，可以证明筛选是在查询真实数据库。

- **完成本地广告提交流程，新广告进入「待审核」。**

  - **对应文件** `ad-platform/demo/db/003_add_ad_submission_fields.sql`、`Ad.java`、`AdvertiserAdController.java`、`AdvertiserAdService.java` 和 `ads.html`。
  - **技术与设计** 用 SQL 给现有广告表增添素材地址和总预算，预算在 Java 中用 `BigDecimal`、在 MySQL 中用 `DECIMAL(12, 2)` 表示。浏览器用 `POST /advertiser/ads` 提交表单，Controller 接收参数，Service 检查后调用 Repository 保存，平台为新广告设置 `PENDING`。提交成功后返回列表，刷新时只重新查询。
  - **验证与展示** 本地提交的 `Demo submission 01` 在 MySQL 中保存为 `PENDING`，预算为 `150.50`，待审核列表能查到该记录。

- **修复素材地址错填时的提示，并增加提交前的图片检查。**

  - **对应文件** `AdvertiserAdService.java`、`AdvertiserAdController.java`、`ads.html` 和 `src/main/resources/static/js/ad-submission.js`。
  - **技术与设计** Java 用 URI 解析检查地址格式，校验失败时由 Controller 把中文原因和已填内容交回 Thymeleaf。JavaScript 在提交前让浏览器实际加载图片，可以发现格式正确但图片打不开的地址。
  - **验证与展示** 在本地用 Chrome 测试了格式错误、图片返回 `404` 和链接指向普通网页。页面都显示了提示，也保留了已填内容。有效图片只发出一次 POST。Maven 的应用启动测试通过。

- **在仓库根目录新增每日更新日志。**

  - **对应文件** `CHANGELOG.md`。
  - **记录方式** 结合 Git 提交、数据库查询和浏览器验收记录，按日期写明对应文件、技术实现及可在答辩时复现的结果。

## 12.03

- **梳理多站点的职责和精准投放验收场景。**

  - **对应文件** `docs/requirements.md`。
  - **架构设计** 电商站负责提供素材、预算和商品浏览事件。广告平台负责审核、分发和结算。新闻站和图文站提供广告位，并上报曝光和点击。项目要求各站独立建站、独立管理数据库，站点之间通过 HTTP 传递所需的数据。
  - **验收标准** 用户 A 浏览运动鞋，用户 B 浏览衣服，再访问新闻站的同一个广告位。在两条广告均审核通过、预算充足且适合广告位的前提下，两人应分别看到运动鞋和衣服广告。

- **定下广告审核、角色权限和数据归属规则。**

  - **对应文件** `docs/requirements.md`。
  - **架构设计** 划分系统管理员、广告投放商、广告位提供者三种角色。管理员负责审核与会员管理，商家查看自己的广告，媒体查看所属广告位的数据和账单。广告被拒后，商家能看到原因并修改素材，重新提交后回到「待审核」。
  - **验收标准** 商家审核自己的广告，或媒体查询其他媒体的账单时，平台应返回 `403`。商家 A 筛选被拒广告时，只应看到商家 A 的记录。

- **定下兴趣更新、通用广告和曝光结算规则。**

  - **对应文件** `docs/requirements.md`。
  - **业务设计** 管理员可以设置兴趣档案，后续以最新浏览的商品类目为准。没有兴趣档案的用户进入媒体站时，从满足广告位条件的通用广告中随机选择。同一个 `eventId` 重复上报时，账单只记录一次。
  - **验收标准** `demo-a` 的兴趣最初是运动鞋，后来浏览衣服时，同等投放条件下优先看到衣服广告。对同一笔曝光重复上报，费用记录仍然只有一条。

- **建立 Spring Boot 广告平台并调通本地运行。**

  - **对应文件** `ad-platform/demo/pom.xml`、`DemoApplication.java` 和 `application.properties`。
  - **技术与设计** 用 Maven 管理 Java 项目依赖，由 `DemoApplication` 启动应用。在 `application.properties` 中将 Web 端口配置为 `8081`，避开本机已占用的 `8080`。
  - **验证与展示** 在 PowerShell 中运行 `mvn spring-boot:run`，从启动日志确认 Spring Boot 已运行，再通过 `8081` 打开广告列表。

- **做出广告列表初版和审核状态筛选。**

  - **对应文件** `AdvertiserAdController.java`、`AdvertiserAdService.java` 和 `ads.html`。
  - **技术与设计** 按 Spring MVC 分工。Controller 接收 `GET /advertiser/ads` 和可选的 `status` 参数，Service 查询并筛选当时的内存演示数据，Thymeleaf 模板展示名称和中文状态。
  - **验证与展示** 全部列表显示运动鞋、衣服和篮球三条广告。打开 `?status=REJECTED` 时只显示篮球广告，下拉框保留选中的状态。该页面在 12.05 接入了 MySQL。

## 12.02

- **初始化项目仓库。**

  - **对应文件** `README.md`。
  - **版本管理** 用 Git 提交项目入口，为后续记录需求、代码和更新日志建立版本历史。
