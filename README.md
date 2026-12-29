# 多站点广告精准投放生态圈

当前可运行[广告平台](ad-platform/demo)、[电商站](shop)、[新闻站](news)和[拾刻图文站](feed)。电商上报浏览，平台匹配广告，两家媒体展示素材并分别上报曝光和点击。见[需求清单](docs/requirements.md)。

## 商品标签

先用 `./start-ad.cmd` 启动平台，已有数据库会补建标签表。再启动电商，选 demo-a 打开轻量网面跑鞋。在平台管理端的用户兴趣档案查询 demo-a，应看到运动鞋和跑步。标签只在同类合格广告中影响优先级。详见[原理、限制和答辩演示](docs/知识点/25-商品标签.md)。

## 可选的本地演示样例

先按下方说明完成广告平台初始化，启动 `./start-ad.cmd` 设置缺少的媒体账号，并在另一个窗口启动 `./start-shop.ps1`。确认是本机课程演示库后，在根目录另开 PowerShell，运行 `./demo/load.ps1`。该操作会写入本地广告平台开发库，正常启动不会自动导入。

脚本按 merchant、merchant-b、news、feed 四个已存在的会员账号添加五条预审通过的演示广告和两家媒体各自的 feed-card-01。已有同名广告或同编号广告位保持原状。图片来自电商站 8082，演示时请让它持续运行。再按“四站验收”启动两个媒体站，已创建的广告位无需重复建。详见[演示数据与页面交互](docs/知识点/24-页面与样例.md)。

## 电商商家后台

启动 Docker Desktop，在仓库根目录运行 `.\start-shop.ps1`。第一次升级会提示为本店账号 `seller` 设置新密码，保存在电商库中的是密码哈希。随后输入的 `merchant` 密码属于广告平台，用于上报浏览。两者请分开设置。

打开[商品管理](http://127.0.0.1:8082/seller)，使用 seller 登录。新增商品默认上架。可修改名称、类目和售价，或下架后再恢复。刷新[商城](http://127.0.0.1:8082/)核对列表。旧版四件商品升级后归 seller，已有商品不会因重启而恢复原价或自动上架。见[答辩与演示](docs/知识点/19-商品管理.md)。

## 从电商站提交广告

1. 关闭旧的两个应用进程。在仓库根目录分别运行 `.\start-ad.cmd` 和 `.\start-shop.ps1`。前者会补建 011 商品来源表。后者提示输入平台密码时使用 merchant 的密码。
2. 在商品管理用 seller 登录，在售商品旁点击“创建广告”。输入可直接访问的 HTTP 或 HTTPS 图片地址和预算，点击“提交平台审核”。记下返回的广告编号。
3. 使用 admin 登录[待审核广告](http://localhost:8081/admin/ads/pending)，按编号核对名称、类目、素材与预算。审核后可用 merchant 在[我的广告](http://localhost:8081/advertiser/ads)查看结果。切换平台账号时使用不同浏览器会话。
4. 若未确认提交结果，保持原表单内容重试。关闭重开会生成新请求编号。见[跨站提交答辩材料](docs/知识点/20-跨站广告提交.md)。

## 在电商后台查询审核结果

在[商品管理](http://127.0.0.1:8082/seller)点击商品旁的“审核记录”，按广告编号核对预算和状态。管理员在平台批准或填写原因拒绝后，回到电商弹窗点击“刷新结果”。下架商品也能查询。每条广告显示当前状态，不保存历次审核轨迹。见[接口和答辩](docs/知识点/21-审核结果查询.md)。

## 从电商重新提交被拒广告

先重启新版广告平台和电商站。在商品的“审核记录”中找到已拒绝的广告，点“修改并重新提交”。按拒绝原因更换图片地址、调整预算，点“重新提交审核”。重新打开记录，核对原编号回到待审核、旧原因消失。下架商品请先上架。若提示无法确认结果，重新查询状态后再决定是否重试。见[演示与答辩](docs/知识点/22-电商重新提交.md)。

## 四站验收

1. 先按下方三站验收准备平台、商品和新闻站。用独立浏览器会话以 `feed` 登录[广告位管理](http://localhost:8081/publisher/slots)，在图文站名下新增并启用 `feed-card-01`。新闻站已有同名位置也要单独建。
2. 在第四个 PowerShell 终端运行 `.\start-feed.ps1`，提示时输入 feed 的平台登录密码。第一次启动会生成忽略提交的 `feed/.env`，MySQL 使用 3310 端口。保留密码文件和数据卷。
3. 打开[拾刻](http://127.0.0.1:8084/)。先看广场第一条动态下的广告，切换 demo-a、demo-b。给普通动态点赞，再点击广告打开大图，刷新两个媒体的后台分别检查。只有图文站应新增这次广告点击。没有广告时仍可发帖、评论和点赞。
4. 根目录运行 `.\check-feed.ps1` 检查图文模块，追加 `-Browser` 使用四个临时库和 Chrome 联测。详见[图文站知识点](docs/知识点/18-图文站.md)。

## 三站验收

已有环境先重启平台和新闻站，平台启动脚本会补建账单表。新闻图片加载并进入视口后计一次曝光，点击打开大图计一次点击。演示费率分别为 0.01 元和 0.10 元，刷新商家广告页和媒体广告位页查看统计。重复点开同一次投放不重复扣费，重新请求广告会产生新的投放编号。详见[结算验收](docs/知识点/17-广告结算.md)。

1. 先完成下方两站联调。商家提交运动鞋、衣服两条广告，提供可访问的图片和正预算，管理员批准。用 news 登录[广告位管理](http://localhost:8081/publisher/slots)，创建并启用编号为 `feed-card-01` 的广告位。
2. 在第三个 PowerShell 窗口运行 `.\start-news.ps1`，输入 news 的平台登录密码。首次运行会在忽略提交的 news/.env 中生成独立数据库密码。
3. 在电商站让 demo-a 打开跑鞋，demo-b 打开短袖。确认上报成功，打开[江岸日报](http://127.0.0.1:8083/)，切换右上角的访客，检查头条下方的广告。如果没有合适的广告，页面只显示新闻。
4. 根目录运行 `.\check-news.ps1 -Browser` 可使用三个临时库自动验证。见[新闻站知识点](docs/知识点/16-新闻站.md)。

## 两站联调

1. 启动 Docker Desktop。按下文准备好平台账号，在仓库根目录运行 `.\start-ad.cmd`。
2. 保留第一个终端，另开 PowerShell 在仓库根目录运行 `.\start-shop.ps1`。首次启动会生成电商库密码，保存在忽略提交的 `shop/.env`。出现提示时输入平台商家 merchant 的网页登录密码。不要删除已有数据卷对应的密码文件。
3. 进入[电商站](http://127.0.0.1:8082/)，选 demo-a，打开运动鞋。出现“浏览已上报”后用管理员账号进入[兴趣档案](http://localhost:8081/admin/interests)，查询 demo-a。再打开衣服、重新查询，兴趣应变成衣服。
4. 运行 `.\check-shop.ps1 -Browser` 可以使用临时库自动验收，需安装 Chrome。详见[浏览上报](docs/知识点/12-浏览上报.md)。

广告平台采用 Java 25、Spring Boot MVC、Vue 3 和 Vite。前端源码在 [ui](ad-platform/ui)，Java 后端在 [demo](ad-platform/demo)。`start-ad.cmd` 先构建 Vue，再由 Spring Boot 在 8081 端口提供页面和 JSON 接口。刷新原页面网址仍可访问。本次新增兴趣表，已有账号库通过启动脚本自动补建。

学习材料见[项目知识点](docs/知识点/README.md)。

## 先运行自动检查

本项目用 JDK 25、Maven 3.9、Node.js 24、Git、PowerShell 和 Docker Linux 引擎验证。保持 Docker 运行，在仓库根目录执行以下命令。

```powershell
.\check-ad.ps1
```

脚本先检查 Git 变更中的空白错误、根目录 `.env` 是否被跟踪、Java 分层导入和 JS 语法。再用 MySQL 8.4 启动独立的 `ad_checks` 数据库，按文件名顺序执行 [db](ad-platform/demo/db) 中的 SQL。最后运行 Maven 测试并停止临时容器。测试使用本机随机端口和随机密码，无需填写开发库密码。

第一次运行需要下载镜像、npm 和 Maven 依赖。缓存完成后可运行 `.\check-ad.ps1 -Offline` 让前端安装和 Maven 测试离线执行。看到 `Failures: 0, Errors: 0`、`BUILD SUCCESS` 和 `Ad platform checks passed` 表示检查通过。失败时查看首条错误及 `ad-platform/demo/target/surefire-reports/`。

[GitHub Actions](.github/workflows/ad-check.yml) 在推送和 PR 时运行相同检查。普通 `mvn test` 直接使用当前数据源，建议优先使用隔离脚本。

安装 Chrome 后可在根目录运行 `.\check-ad.ps1 -Browser`。它在临时库上用 18652 端口启动网站，Playwright 用临时账号验证会员、广告位、兴趣、审核、提交和重新提交。普通检查和 CI 编译 Vue 并执行 Java 测试，不启动 Chrome。

## 启动开发网站

Windows 用户可以在仓库根目录运行以下启动脚本。

```powershell
.\start-ad.cmd
```

这个脚本通过 [build-ui.ps1](build-ui.ps1) 安装锁定的前端依赖并构建页面，随后启动 Docker 和开发数据库，检查应用账号后运行 Spring Boot。保留终端窗口，使用 Ctrl+C 停止网站。它和自动检查使用不同的数据库。

- 已有开发库时，继续使用原有 `.env` 和数据卷。修改密码文件不会自动修改已有 MySQL 账号。
- 首次配置时，在根目录新建仅保存在本机的 `.env`，分别设置 `AD_DB_ROOT_PASSWORD` 和 `AD_DB_PASSWORD`。新库先用 `docker compose up -d ad-platform-db` 启动，再连接 `127.0.0.1:3307/course_ad_platform`，在空库中按 001 到 005 顺序执行 [SQL 脚本](ad-platform/demo/db)。之后再启动网站。开发环境的 Hibernate 只校验表结构，切勿对已有表重复执行 003。
- 已运行 001 到 003 的库需要在首次启动本版本前按[账号与会员表说明](docs/accounts.md)备份并单独执行 004。Hibernate 启动时会检查三张账号表，缺表会导致启动失败。账号表为空时使用启动脚本完成首次设置。

| 页面 | 地址与预期行为 |
| --- | --- |
| 商家广告 | [我的广告](http://localhost:8081/advertiser/ads) 使用 `merchant` 或 `merchant-b` 登录，可提交、筛选和编辑被拒广告 |
| 管理员审核 | [待审核广告](http://localhost:8081/admin/ads/pending) 使用 `admin` 登录 |
| 管理员会员管理 | [会员管理](http://localhost:8081/admin/members) 使用 `admin` 登录，可按电商和媒体筛选 |
| 媒体广告位 | [我的广告位](http://localhost:8081/publisher/slots) 使用 `news` 或 `feed` 登录，可新增、停用、启用本媒体广告位 |

## 首次登录与重启

在仓库根目录执行 `.\start-ad.cmd`。当 `platform_users` 为空时，依次为 `admin`、`merchant`、`merchant-b` 设置网站密码。输入时不回显。使用各自独立的强密码，避免空白密码，UTF-8 编码后不能超过 72 字节。不要使用 MySQL 密码。两个商家账号分别绑定会员 1、2。

脚本会另外检查新闻站 `news` 和图文站 `feed`，仅为缺少的媒体账号提示设置密码并创建会员。首次升级前需停止旧进程。已有密码和停用状态保持不变。直接执行 Maven 启动不会提示创建账号。此项目使用 HTTP Basic，仅在本机练习。切换账号时可用另一个浏览器或新的隐私会话。

## 兴趣档案验收

用管理员打开[兴趣档案](http://localhost:8081/admin/interests)，首次查询 demo-a 不创建记录。选择运动鞋并保存，刷新后改为衣服，再查询 demo-b，确认其他访客未变化。可用类目根据演示商品设定。此步骤只管理当前兴趣，未接入浏览上报和广告推荐。

已有 004 的开发库在启动时执行 [005_interests.sql](ad-platform/demo/db/005_interests.sql)，仅在表缺失时创建，不修改现有记录。绕过启动脚本直接运行 Maven 时应先执行 005。回退代码可保留该表。设计和答辩见[兴趣档案笔记](docs/知识点/11-兴趣档案.md)。

## 会员管理验收

1. 用 `admin` 打开[会员管理](http://localhost:8081/admin/members)，选择“新增会员”。填写组织名称，选择电商或媒体，设置首个登录账号和初始密码。登录名全平台唯一，不区分大小写。
2. 在另一个浏览器或隐私窗口用 `merchant` 打开广告列表。管理员确认停用会员 1 后，重新请求商家页应收到 401，浏览器可能再次弹出登录框。会员 2 的 `merchant-b` 仍能访问。
3. 管理员重新启用会员 1 后，`merchant` 可用原密码登录。已有的个人停用状态、广告审核结果和预算保持不变。

4. 在新会员的操作列点“分配账号”，为同一组织新增一名员工。用新的浏览器会话登录平台。电商账号打开[我的广告](http://localhost:8081/advertiser/ads)，媒体账号打开[广告位管理](http://localhost:8081/publisher/slots)。这些是平台账号，电商站本地登录仍用自己的账号。
5. 再新增一家会员，复用刚才的登录账号。应提示账号已存在，刷新列表后看不到这家创建失败的会员。

接口、状态码与重复提交的处理见[会员管理笔记](docs/知识点/09-会员管理.md)。测试见 [MemberMvcTest](ad-platform/demo/src/test/java/com/example/adplatform/controller/MemberMvcTest.java)。

## 双商家验收

用普通窗口和隐私窗口分别登录，访问相同的[广告列表](http://localhost:8081/advertiser/ads)。页头显示当前账号。初始演示库里，商家 1 能看到篮球广告，商家 2 能看到咖啡机广告。用商家 2 创建一个名称唯一的广告，刷新商家 1 的列表，该广告只应出现在商家 2 的列表中。

`GET /api/advertiser/ads/{id}/edit` 只为已认证的广告投放商读取本商家被拒广告的名称、拒绝原因、素材地址和预算。`POST /api/advertiser/ads/{id}/resubmit` 提交 JSON中的 `creativeUrl` 和 `budgetAmount`（元）。编号来自路径，商家身份由服务端限定。

商家列表、创建、编辑和重新提交都要求以广告投放商身份登录。未登录或密码错误时访问列表返回 401，角色不匹配返回 403。两个 POST 都需要同一会话的 CSRF 令牌，[api.js](ad-platform/ui/src/api.js) 从 `/api/session` 取得令牌并放入请求头。测试见 [MerchantMvcTest](ad-platform/demo/src/test/java/com/example/adplatform/controller/MerchantMvcTest.java) 和 [DbLoginTest](ad-platform/demo/src/test/java/com/example/adplatform/controller/DbLoginTest.java)。

| 重新提交的结果 | HTTP 响应 |
| --- | --- |
| 本商家的被拒广告修改成功 | 200，返回 `savedId`，Vue 跳转到 `/advertiser/ads?status=PENDING` |
| 素材地址或预算无效 | 400，编辑页显示错误并保留刚才的输入 |
| 令牌有效但缺少身份认证 | 401 |
| 角色不符、缺少有效令牌、广告不存在或不属于当前商家 | 403 |
| 已认证的商家使用 GET 执行重新提交 | 405 |
| 本商家广告已不处于被拒状态，且提交内容有效 | 409 |

## 页面与接口

| 页面 | JSON 接口及响应 |
| --- | --- |
| `/admin/interests` | 管理员 GET `/api/admin/interests?visitor=demo-a`，POST 同一接口发送 `{"visitor":"demo-a","category":"运动鞋"}`。200 返回 visitor、category、choices，无记录时 category 为空。标识限 1–64 位英文字母、数字、下划线或短横线，区分大小写。非法标识或类目返回 400 |
| `/admin/members` | GET `/api/admin/members?type=PUBLISHER` 返回会员数组。POST `/api/admin/members/{id}/enable` 或 `disable` 返回编号、启用状态和是否修改 |
| `/admin/ads/pending` | GET `/api/admin/ads/pending` 返回广告和 version。POST `/api/admin/ads/{id}/approve` 传 `{"version":0}`，reject 另传 reason。使用列表实际版本。成功 200，缺版本、负版本或原因无效 400，重复操作或版本过期 409。旧页面需刷新。 |
| `/advertiser/ads` | GET `/api/advertiser/ads?status=REJECTED` 返回本商家被拒广告。省略筛选条件返回全部。POST `/api/advertiser/ads` 读取 `name`、`creativeUrl`、`budgetAmount`，成功返回 201，参数无效返回 400 |
| `/advertiser/ads/{id}/edit` | 页面仅加载 Vue。具体广告的归属、审核状态和编辑数据由上面的编辑接口判断 |

旧页面 POST 路径已迁至 `/api`，调用方应改发 JSON。管理员与商家接口分别要求对应角色。GET `/api/session` 返回当前账号名、CSRF 请求头名和令牌。登录失败为 401，越权或令牌不正确为 403。业务错误读取 `message`，无响应体时按状态码提示。

调试 Vue 时先启动后端，再在 `ad-platform/ui` 执行 `npm run dev`。打开 Vite 打印的本地地址并加上原页面路径。开发服务器把 `/api` 转给 8081。直接执行 Maven 前先在根目录运行 `.\build-ui.ps1` 生成 `ui/dist`，确保页面资源被打包。

## 手动验收

1. 提交有效广告，确认状态为待审核。尝试无效图片、空名称和非正预算，确认提示清楚且不新增记录。
2. 两个管理员窗口打开同一条待审核广告。一个批准后，另一个再拒绝，确认第二次无法覆盖第一次的结果。
3. 对另一条广告先输入空白原因，再填写有效原因拒绝。确认仅成功操作后该广告从待审核列表消失，商家按拒绝状态筛选时能看到原原因。
4. 打开该广告的编辑页，确认原名称和拒绝原因可见。检查取消不改数据、无效图片或预算可纠正。填入有效图片直链和预算后重新提交，待审核列表应高亮原编号，刷新后一次性提示消失。

开发前阅读 [AGENTS.md](AGENTS.md)，提交时参考 [PR 模板](.github/pull_request_template.md) 和 [更新日志](CHANGELOG.md)。

### 审核并发测试

平台启动脚本自动补建 013 的版本列。手工启动应先在平台库执行 `ad-platform/demo/db/013_review_version.sql`。升级时停止旧版审核服务后再启用新接口。更多用例见[审核并发与游戏测试](docs/知识点/26-审核并发.md)。

设置 `JMETER_HOME` 为 Apache JMeter 5.6.3 解压目录，运行 `./check-ad.ps1 -Offline -Load` 会在浏览器测试中额外执行八线程审核。首次下载依赖时去掉 -Offline。负载测试只使用 127.0.0.1 上的临时测试服务。
