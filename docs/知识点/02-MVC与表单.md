# Spring MVC 与 Vue 表单

以商家筛选被拒广告为例，同一个操作会产生页面请求和数据请求。

1. 进入 `/advertiser/ads?status=REJECTED`。[PageApi](../../ad-platform/demo/src/main/java/com/example/adplatform/controller/PageApi.java) 返回 Vite 生成的 HTML 入口，浏览器再加载 JavaScript 和 CSS。
2. [App.vue](../../ad-platform/ui/src/App.vue) 按路径选择组件，先获取登录信息。[Ads.vue](../../ad-platform/ui/src/Ads.vue) 读取查询参数，让 [api.js](../../ad-platform/ui/src/api.js) 发起 `GET /api/advertiser/ads?status=REJECTED`。
3. **Controller** [AdApi](../../ad-platform/demo/src/main/java/com/example/adplatform/controller/AdApi.java) 通过 Spring Security 取得商家编号，把编号和状态交给业务层。
4. **Model** [AdvertiserAdService](../../ad-platform/demo/src/main/java/com/example/adplatform/service/AdvertiserAdService.java) 按归属查询广告，组装为 AdRow。模型包含业务规则和数据。这里通过 JSON 传输所需字段，省去了模板使用的 Model 参数。
5. **View** 由 Vue 组件负责。`v-for` 渲染每一行，`v-if` 控制被拒广告的编辑入口。即使有人绕过页面手动发请求，接口仍须验证归属。

原来的 `@Controller` 方法往往返回一个模板名，由 Thymeleaf 把数据和页面合成 HTML。现在使用 `@RestController`，返回值写入 HTTP 响应体。在本项目中，Java 列表和记录会转成 JSON。直接返回字符串通常只会得到文本。只改注解并保留原来的模板名会让浏览器看到一串名字。

### 为什么审核和重提使用 POST

GET 用于读取。浏览器、预加载工具都有可能自动访问链接，所以批准、拒绝和重提都要求显式 POST。[api.js](../../ad-platform/ui/src/api.js) 在 POST 请求头中携带 CSRF 令牌，防止第三方页面借用浏览器已有的登录状态发起操作。POST 本身无法证明用户身份。

**自测** 商家 B 在请求里额外传入 `merchantId=1` 会怎样？控制器始终使用已认证账号中的会员编号。见 [MerchantMvcTest](../../ad-platform/demo/src/test/java/com/example/adplatform/controller/MerchantMvcTest.java) 的 `usesLoginOwner`。
