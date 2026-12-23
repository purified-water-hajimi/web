# 从服务器模板到 Vue 与 REST

## 为什么选 Vue，HTML 还要学吗

HTML 负责页面结构，CSS 负责样式，JavaScript 负责交互。Vue 帮你组织这些代码，并在数据变化时同步页面。在 [Members.vue](../../ad-platform/ui/src/Members.vue) 中仍然能看到 `<table>` 和 `<button>`。

| 做法 | 怎么维护“启用”和“停用” | 适用情况 |
| --- | --- | --- |
| Spring MVC + Thymeleaf | Java 组装数据，服务端模板渲染完整 HTML，提交后再加载页面 | 主要是阅读和少量表单，首次开发依赖少 |
| HTML + 原生 JS | 手动找到按钮、状态和提示元素，分别更新 | 交互少的小页面 |
| Vue 3 + REST | 组件声明数据和显示的关系，收到 JSON 后更新状态 | 多个页面共享逻辑，表单和筛选较多。需要 Node.js 和前端构建 |

最初沿用 Spring 网页教程，能够尽快跑通路由、数据库和模板。随着审核、会员和广告编辑增加，Java 方法开始同时负责错误提示、输入回填、组装列表和页面跳转。现在把显示逻辑放进 Vue，Java 保留权限、业务规则和数据访问。多站点只要求明确的 HTTP 边界，采用 Thymeleaf 的站点也能提供 REST 接口。这里选 Vue 主要为了简化页面状态的维护。

## 跟踪一次停用操作

1. [App.vue](../../ad-platform/ui/src/App.vue) 为管理员显示导航，调用 [api.js](../../ad-platform/ui/src/api.js) 加载当前用户名、CSRF 头名和令牌。[SessionApi](../../ad-platform/demo/src/main/java/com/example/adplatform/controller/SessionApi.java) 仅返回这三个字段。
2. `Members.vue` 使用 `ref` 保存列表。它像一个 Vue 会观察的变量。在脚本里通过 `rows.value` 访问，模板里直接用 `rows`。每个会员的编号是稳定的 `key`，即使过滤列表也能认出同一行。
3. 管理员点击“确认停用”，`@click` 绑定的函数通过 `fetch` 发出 `POST /api/admin/members/1/disable`。令牌放在请求头中。只有管理员能操作，绕过按钮直接发请求也会经过权限检查。
4. [MemberApi](../../ad-platform/demo/src/main/java/com/example/adplatform/controller/MemberApi.java) 调用业务层。首次成功的响应示例为 `{"id":1,"enabled":false,"changed":true}`。JSON 是浏览器和 Java 都能理解的数据格式。
5. 组件执行 `row.enabled = result.enabled`，Vue 根据新值切换状态文字和按钮。收到 403 时显示错误并保留原状态。不能只靠隐藏按钮保护数据。

## 广告表单怎么复用

[Ads.vue](../../ad-platform/ui/src/Ads.vue) 管理筛选、列表和编辑数据。[AdForm.vue](../../ad-platform/ui/src/AdForm.vue) 负责输入与提交。父组件通过 props 把广告传给表单。子组件用 `v-model` 保存输入，成功后通过 `emit('saved', data)` 通知父组件跳转。失败时表单仍在，预算和图片地址自然保留。

[image.js](../../ad-platform/ui/src/image.js) 预检图片。[AdApi](../../ad-platform/demo/src/main/java/com/example/adplatform/controller/AdApi.java) 从登录身份读取商家编号，用 BigDecimal 处理预算。后端仍需校验，因为调用者可以绕过浏览器。管理员使用 [Review.vue](../../ad-platform/ui/src/Review.vue) 和 [ReviewApi](../../ad-platform/demo/src/main/java/com/example/adplatform/controller/ReviewApi.java) 审核，重复审核返回 409。

## 哪些文件让网站跑起来

- [package.json](../../ad-platform/ui/package.json) 声明依赖和执行命令，`package-lock.json` 固定实际解析到的版本。只提交源码和锁文件。
- [main.js](../../ad-platform/ui/src/main.js) 把 Vue 挂载到 [index.html](../../ad-platform/ui/index.html) 的 `#app`。浏览器打开页面后，再请求 JSON。
- [vite.config.js](../../ad-platform/ui/vite.config.js) 支持编译 Vue 组件，开发时把 `/api` 转发到后端。启动脚本构建出 `ui/dist`，Maven 将其放入应用的静态资源目录。同一个 8081 端口就能提供页面和数据。
- [PageApi](../../ad-platform/demo/src/main/java/com/example/adplatform/controller/PageApi.java) 为原来的四个页面地址提供 HTML 入口。刷新编辑页时，服务器也能识别原地址。业务接口单独检查这条广告属于谁。
- [ApiTest](../../ad-platform/demo/src/test/java/com/example/adplatform/controller/ApiTest.java) 使用 MockMvc 测接口。[platform.spec.js](../../ad-platform/ui/tests/platform.spec.js) 使用 Playwright 在 Chrome 中操作页面。接口测试无法判断按钮是否能点击，页面测试也无法替代数据库断言。

## 自测

会员列表里的停用按钮消失，是否足以证明停用成功？

**答案** 还要确认 POST 成功，刷新后 GET 仍然返回停用状态，并用该会员下的账号重新访问网站。只改浏览器内存也能让按钮消失。

截至 2026-12-23，参考了 [Vue 入门](https://vuejs.org/guide/quick-start.html)、[Vue 项目示例](https://github.com/vuejs/create-vue)、[Spring REST 示例](https://spring.io/guides/gs/rest-service/)、[Vite 后端集成](https://vite.dev/guide/backend-integration)、[Spring Security 的 CSRF 保护](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)和 [fetch 遇到 403 的案例](https://stackoverflow.com/questions/70446346/how-to-add-the-csrf-token-to-the-http-header-using-fetch-api-and-vanillajs)。
