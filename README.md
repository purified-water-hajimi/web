# 多站点广告精准投放生态圈

当前模块是 [广告平台](ad-platform/demo)。商家可以提交和筛选广告，管理员可以批准广告或填写拒绝原因。商家仍使用固定演示编号。多角色登录、电商和媒体站、兴趣匹配与结算见[需求清单](docs/requirements.md)，目前尚未完整实现。

## 先运行自动检查

本项目用 JDK 21、Maven 3.9、Node.js 24、Git、PowerShell 和 Docker Linux 引擎验证。保持 Docker 运行，在仓库根目录执行以下命令。

```powershell
.\check-ad.ps1
```

脚本先检查 Git 变更中的空白错误、根目录 `.env` 是否被跟踪、Java 分层导入和 JS 语法。再用 MySQL 8.4 启动独立的 `ad_checks` 数据库，按文件名顺序执行 [db](ad-platform/demo/db) 中的 SQL。最后运行 Maven 测试并停止临时容器。测试使用本机随机端口和随机密码，无需填写开发库密码。

第一次运行需下载镜像和 Maven 依赖。若两者已经缓存，可运行 `.\check-ad.ps1 -Offline` 让 Maven 离线执行。看到 `Failures: 0, Errors: 0`、`BUILD SUCCESS` 和 `Ad platform checks passed` 表示检查通过。失败时查看首条错误及 `ad-platform/demo/target/surefire-reports/`。

[GitHub Actions](.github/workflows/ad-check.yml) 在推送和 PR 时运行相同检查。普通 `mvn test` 直接使用当前数据源，建议优先使用隔离脚本。

## 启动开发网站

Windows 用户可以在仓库根目录运行以下启动脚本。

```powershell
.\start-ad.cmd
```

这个脚本启动 Docker 和开发数据库，检查应用账号后运行 Spring Boot。保留终端窗口，使用 Ctrl+C 停止网站。它和自动检查使用不同的数据库。

- 已有开发库时，继续使用原有 `.env` 和数据卷。修改密码文件不会自动修改已有 MySQL 账号。
- 首次配置时，在根目录新建仅保存在本机的 `.env`，分别设置 `AD_DB_ROOT_PASSWORD` 和 `AD_DB_PASSWORD`。新库先用 `docker compose up -d ad-platform-db` 启动，再连接 `127.0.0.1:3307/course_ad_platform`，在空库中按 001、002、003 顺序执行 [SQL 脚本](ad-platform/demo/db)。之后再启动网站。开发环境的 Hibernate 只校验表结构，切勿对已有表重复执行 003。

| 页面 | 地址与预期行为 |
| --- | --- |
| 商家广告 | [我的广告](http://localhost:8081/advertiser/ads) 可提交、筛选、查看拒绝原因。启用商家账号后可编辑被拒广告 |
| 管理员审核 | [待审核广告](http://localhost:8081/admin/ads/pending) 使用 admin 和本次启动日志里的临时密码登录 |

## 修改被拒广告

先用 Ctrl+C 停止原应用，在仓库根目录执行 `.\start-ad.cmd merchant`。看到 `Choose a password for merchant` 时输入本次启动使用的密码。若进程已设置 `AD_MERCHANT_PASSWORD`，脚本沿用该值并跳过提示。等待 `Started DemoApplication` 后打开 [被拒广告](http://localhost:8081/advertiser/ads?status=REJECTED)。

点击“修改并重新提交”，浏览器提示登录时输入 `merchant` 和本次启动的密码。若已在同一浏览器用管理员账号登录，可用隐私窗口单独测试商家。普通启动未配置商家密码时，列表显示“如何启用编辑”。演示账号只对应商家 1，请勿将密码提交到仓库。

`GET /advertiser/ads/{id}/edit` 只为已认证的广告投放商读取本商家被拒广告的名称、拒绝原因、素材地址和预算。`POST /advertiser/ads/{id}/resubmit` 提交表单中的 `creativeUrl` 和 `budgetAmount`（元）。编号来自路径，商家身份由服务端限定。

列表和创建广告仍允许匿名访问。两个 POST 都需要 CSRF 令牌。先访问 `GET /advertiser/ads`，保留会话 Cookie，提交时携带页面表单中的 `_csrf` 隐藏字段。自动化示例见 [AdvertiserAdControllerTest](ad-platform/demo/src/test/java/com/example/adplatform/controller/AdvertiserAdControllerTest.java)。

| 重新提交的结果 | HTTP 响应 |
| --- | --- |
| 本商家的被拒广告修改成功 | 302，跳转到 `/advertiser/ads?status=PENDING` |
| 素材地址或预算无效 | 400，编辑页显示错误并保留刚才的输入 |
| 令牌有效但缺少身份认证 | 401 |
| 角色不符、缺少有效令牌、广告不存在或不属于当前商家 | 403 |
| 已认证的商家使用 GET 执行重新提交 | 405 |
| 本商家广告已不处于被拒状态，且提交内容有效 | 409 |

## 手动验收

1. 提交有效广告，确认状态为待审核。尝试无效图片、空名称和非正预算，确认提示清楚且不新增记录。
2. 两个管理员窗口打开同一条待审核广告。一个批准后，另一个再拒绝，确认第二次无法覆盖第一次的结果。
3. 对另一条广告先输入空白原因，再填写有效原因拒绝。确认仅成功操作后该广告从待审核列表消失，商家按拒绝状态筛选时能看到原原因。
4. 打开该广告的编辑页，确认原名称和拒绝原因可见。检查取消不改数据、无效图片或预算可纠正。填入有效图片直链和预算后重新提交，待审核列表应高亮原编号，刷新后一次性提示消失。

开发前阅读 [AGENTS.md](AGENTS.md)，提交时参考 [PR 模板](.github/pull_request_template.md) 和 [更新日志](CHANGELOG.md)。
