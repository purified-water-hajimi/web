# Java 命名与异常

读代码时先分清类型、方法和变量。比如这行教学示例。

```java
catch (UsernameNotFoundException ex) {
    throw ex;
}
```

`UsernameNotFoundException` 是 Spring Security 定义的异常类，表示没有找到账号。这里的 `ex` 是我们起的变量名，代表这一次发生的异常。类名由框架定义，变量名可以自己定。

项目的 [AccountService](../../ad-platform/demo/src/main/java/com/example/adplatform/service/AccountService.java) 在查不到账号时抛出这个异常。它实现了 `UserDetailsService`，因此方法名 `loadUserByUsername` 和参数类型必须符合接口要求。`@Override` 让编译器检查我们是否真的实现了这个方法。把它随意缩成 `loadUser` 就无法实现原接口。

| 自定义名称 | 例子 | 怎么读 |
| --- | --- | --- |
| 类 | `LoginUser` | 登录后的用户身份 |
| 方法 | `seedUsers` | 一次写入初始账号 |
| 变量 | `userRepo`、`pwd` | 用户仓库、密码 |
| 常量 | `MAX_BUDGET` | 预算上限 |

类名用大驼峰，方法和变量用小驼峰，常量用大写与下划线。项目优先用一两个英文单词，最多三个。保留能说明业务含义的词，避免把所有东西都叫 `x`、`tmp`。

**自测** 同样输入一个不存在的账号，为什么服务测试可以断言“找不到用户”，而网页只返回 401？服务需要说明失败原因，认证入口会把账号不存在与密码错误都作为认证失败处理。见 [AccountServiceTest](../../ad-platform/demo/src/test/java/com/example/adplatform/service/AccountServiceTest.java) 和 [DbLoginTest](../../ad-platform/demo/src/test/java/com/example/adplatform/controller/DbLoginTest.java)。

参考 [Spring Security 接口约定](https://docs.spring.io/spring-security/reference/api/java/org/springframework/security/core/userdetails/UserDetailsService.html)。
