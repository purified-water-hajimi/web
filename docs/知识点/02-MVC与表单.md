# MVC 与表单

在商家列表里选择“被拒绝”，浏览器发出 `GET /advertiser/ads?status=REJECTED`。问号前是路径，后面是查询参数。服务器还要从登录身份取得会员编号。

1. **Controller 控制器** 在 [MerchantController](../../ad-platform/demo/src/main/java/com/example/adplatform/controller/MerchantController.java) 接收请求，把状态和登录身份交给业务层。
2. **Service 业务层** 让 [AdvertiserAdService](../../ad-platform/demo/src/main/java/com/example/adplatform/service/AdvertiserAdService.java) 根据会员编号和状态查广告，再把页面所需字段组装成 DTO。
3. **Model 模型** 携带传给模板的页面数据，如 `ads` 和 `merchantName`。Spring MVC 中的 Model 和数据库实体用途不同。
4. **View 视图** 使用 [ads.html](../../ad-platform/demo/src/main/resources/templates/advertiser/ads.html) 渲染列表。`th:each` 循环每条广告，`th:text` 输出文字。

控制器放在 `src/main/java`，会被编译成 Java 字节码。模板放在 `src/main/resources/templates`，运行时由 Thymeleaf 读取。浏览器收到的是渲染后的 HTML。

### 为什么审核和重提使用 POST

GET 用于读取。浏览器、预加载工具都有可能自动访问链接，所以批准、拒绝和重提都要求显式 POST。表单提交还要带 CSRF 令牌，防止第三方页面借用浏览器已有的登录状态发起操作。POST 本身无法证明用户身份。

**自测** 商家 B 在请求里额外传入 `merchantId=1` 会怎样？控制器始终使用已认证账号中的会员编号。见 [MerchantMvcTest](../../ad-platform/demo/src/test/java/com/example/adplatform/controller/MerchantMvcTest.java) 的 `usesLoginOwner`。
