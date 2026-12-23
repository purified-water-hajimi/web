# 广告平台的账号、角色和会员

商家 A 的两名员工可以分别登录，操作同一家商户的广告。商家 B 的员工也能创建广告，但只能操作 B 的数据。这需要同时回答三个问题。

| 问题 | 表 | 关键字段 |
| --- | --- | --- |
| 谁在登录 | `platform_users` | `id` 标识账号，`username` 唯一，`password_hash` 保存密码哈希，`enabled` 控制账号状态 |
| 登录后可以做哪类操作 | `platform_roles` | `code` 是程序识别的角色代码，`name` 是中文显示名 |
| 账号代表哪家组织 | `platform_members` | `id` 标识平台会员，`member_type` 区分商家和媒体，`enabled` 记录整家会员的状态 |

这里的用户是广告平台后台账号。浏览商品的 `demo-a` 和 `demo-b` 属于访客标识，不需要注册成平台操作员。三个表都只属于广告平台数据库。

## 表之间的关系

```mermaid
erDiagram
    platform_roles ||--o{ platform_users : "一个角色可分配给多个账号"
    platform_members o|--o{ platform_users : "一个会员可以有多个账号"
    platform_roles {
        varchar code PK
        varchar name
    }
    platform_users {
        bigint id PK
        varchar username UK
        varchar password_hash
        varchar role_code FK
        bigint member_id FK
        boolean enabled
    }
    platform_members {
        bigint id PK
        varchar name
        varchar member_type
        boolean enabled
    }
```

主键唯一标识一行。外键让一张表引用另一张表已有的记录。下表是设计示例，脚本不会创建这些登录账号。

| 账号 | 角色代码 | 会员编号 | 允许的业务范围 |
| --- | --- | --- | --- |
| admin | ADMIN | NULL | 管理会员，审核广告 |
| merchant | ADVERTISER | 1 | 商家 A 的广告 |
| colleague | ADVERTISER | 1 | 同属商家 A，账号可独立停用 |
| merchant-b | ADVERTISER | 2 | 商家 B 的广告 |
| news-editor | PUBLISHER | 3 | 示例新闻站的广告位与收入 |

## 为什么这样设计

- **账号与会员分开。** 员工离职时只需停用个人账号，广告继续归属原商家。数据库账号服务会同时检查个人和会员状态。表里的开关本身不会拦截 HTTP 请求。
- **当前一个账号对应一个角色。** 在用户表中存角色代码，外键指向角色表。修改中文显示名只需改一行。三种角色的具体接口权限仍由 Spring Security 实施。若将来同一账号必须同时担任多个角色，再引入用户角色关联表并调整会员约束。
- **角色和数据范围分别判断。** 角色决定能否提交广告，会员编号决定能提交或修改哪家的广告。商家查询应将登录账号的 `member_id` 用于匹配 `ads.merchant_id`，不能用账号本身的 `id`。本次未对旧广告表新增外键。
- **管理员没有会员归属。** `CHECK` 要求管理员的会员编号为空，商家和媒体的会员编号必填。组合外键同时核对会员编号和角色代码，避免把广告投放商绑定到媒体会员。为此会员表需要对应的唯一索引。当前商家和媒体各有一种业务角色。

## 从数据库的一行到 Java 对象

在 [PlatformUser.java](../ad-platform/demo/src/main/java/com/example/adplatform/entity/PlatformUser.java) 中，`@Table` 指向账号表，`@Id` 标记主键，`@Column` 映射普通字段。Hibernate 可以通过受保护的无参构造方法和字段访问还原对象。当前只提供读取方法，暂不开放修改角色或会员的入口。

| 账号表字段 | Java 访问方式 | 关联规则 |
| --- | --- | --- |
| `role_code` | `user.getRole().getCode()` | 指向 [PlatformRole](../ad-platform/demo/src/main/java/com/example/adplatform/entity/PlatformRole.java) 的字符串主键。每个账号都必须有角色 |
| `member_id` | `user.getMember().getId()` | 指向 [PlatformMember](../ad-platform/demo/src/main/java/com/example/adplatform/entity/PlatformMember.java) 的自增主键。管理员没有会员，先检查归属再取编号 |

两处都是单向的 `@ManyToOne`，多个账号可以指向同一个角色或会员。会员编号已经能唯一定位会员，数据库的组合外键额外校验角色和会员类型是否匹配。无需再将 `role_code` 映射到第二个可写字段。

查询账号时通常不需要反向列出该会员的全部员工，因此会员和角色中没有账号集合。两处关联均指定 `LAZY`，建议 Hibernate 按需加载。登录服务在只读事务中读取所需数据，避免把实体交给页面延迟取值。密码哈希只供认证使用，不应放进页面模型或日志。

## 按用户名查账号

[UserRepository.java](../ad-platform/demo/src/main/java/com/example/adplatform/repository/UserRepository.java) 通过 `findByUsername` 读取登录账号。另有 `count` 和 `seedUsers`，供首次设置时检查空表并一次写入三个账号。

Spring Data JPA 为接口创建代理对象。调用方法时，代理使用从方法名推导出的查询。`findBy` 后的 `Username` 对应 Java 属性 `username`。Hibernate 根据实体映射生成 SQL，再通过 JDBC 把参数传给 MySQL。数据库的用户名唯一索引保证最多命中一行，返回值 `Optional<PlatformUser>` 用来表示一个账号或空结果。

登录需要同时读取角色、会员及各自的状态。方法上的 `@EntityGraph` 指定本次加载 `role` 和 `member`，保留其他场景的延迟加载设置。本次 MySQL 测试观察到以下查询结构，简化了列名和别名。

```sql
SELECT u.username, u.enabled, r.code, m.id, m.enabled
FROM platform_users u
LEFT JOIN platform_members m ON m.id = u.member_id
JOIN platform_roles r ON r.code = u.role_code
WHERE u.username = ?
```

管理员没有所属会员，`LEFT JOIN` 仍保留账号行。问号代表绑定的用户名。具体 SQL 由 Hibernate 决定，加载要求由实体图指定。停用账号仍可被查询，认证组件根据服务返回的状态拒绝登录。

[UserRepositoryTest.java](../ad-platform/demo/src/test/java/com/example/adplatform/repository/UserRepositoryTest.java) 验证两个相似用户名能区分、管理员无会员、停用账号可读、未知用户名返回空结果。前两项在读取关联字段前调用 `em.clear()`，使已查出的对象脱离当前持久化上下文，避免测试因会话内还能补查数据而误判通过。

## 登录资格与密码校验

[AccountService.java](../ad-platform/demo/src/main/java/com/example/adplatform/service/AccountService.java) 在只读事务中调用 `findByUsername`。它从数据库读取身份和归属，按以下规则生成供认证使用的 [LoginUser](../ad-platform/demo/src/main/java/com/example/adplatform/service/LoginUser.java)。

| 账号 | 所属会员 | 服务交给认证组件的状态 |
| --- | --- | --- |
| 启用的管理员 | 无 | 启用，会员编号为空 |
| 启用的商家或媒体员工 | 类型匹配且启用 | 启用，保留自己的会员编号 |
| 已停用的员工 | 会员仍然启用 | 该员工停用，其他员工分别判断 |
| 启用的员工 | 会员已停用 | 停用，即使密码正确也无法通过认证 |

例如两个商家员工都有 `ROLE_ADVERTISER`，一个属于商家 1，另一个属于商家 2。登录身份保留各自的 `memberId`，广告查询据此限制数据范围。管理员没有会员编号，不能把空编号当作默认商家。

在 [AccountServiceTest.java](../ad-platform/demo/src/test/java/com/example/adplatform/service/AccountServiceTest.java) 中，`accountSvc::loadUserByUsername` 提供了 Spring Security 所需的 `UserDetailsService` 实现。认证组件校验密码，成功后 `ProviderManager` 清除登录对象里的密码哈希。账号不存在时服务抛出 `UsernameNotFoundException`，测试中的认证组件将它和密码错误统一为 `BadCredentialsException`。

**网站认证** [AccountService](../ad-platform/demo/src/main/java/com/example/adplatform/service/AccountService.java) 实现 `UserDetailsService`。Spring Security 通过它加载账号并校验密码。[MerchantController](../ad-platform/demo/src/main/java/com/example/adplatform/controller/MerchantController.java) 使用 `@AuthenticationPrincipal` 获取登录身份，查询、提交、编辑和重提都读取其中的会员编号。HTTP Basic 保留浏览器原有弹窗，CSRF 令牌仍由表单携带。

**首次建号** [启动脚本](../start-ad.cmd) 检测空表，依次安全读取三个密码并通过进程环境交给应用。仅在设置 `AD_INIT_ENABLED=true` 时运行初始化。对应的 `AD_INIT_ADMIN`、`AD_INIT_FIRST`、`AD_INIT_SECOND` 可由本机进程预先提供。不要提交或打印它们。启动脚本会自行设置开关。[AccountSetup](../ad-platform/demo/src/main/java/com/example/adplatform/service/AccountSetup.java) 在事务中再次核对空表，把三个密码转换为带编码器标识的哈希，用一条 INSERT 写入。已有账号时不修改数据。初始化失败时先检查 004、会员编号 1 和 2 及启动日志，修复后再启动。

## 初始化和升级

[004_platform_accounts.sql](../ad-platform/demo/db/004_platform_accounts.sql) 建立三张表、三种角色和两个演示商家，沿用编号 1 和 2。SQL 脚本本身不会配置账号密码。

新库按 001 到 004 的顺序初始化。对于已有 001 到 003 的数据库，先备份并核对商家编号 1 和 2 的归属，再单独执行 004。启动前应能查到三张账号表。Hibernate 会在启动时校验实体对应的表结构。重复执行 004 会保留同主键的现有记录，不会修复手工改错的表结构。若需回退本阶段应用代码，可保留新表，避免丢失后续录入的数据。

在根目录运行 `.\check-ad.ps1 -Offline`，脚本会使用独立的 MySQL，加载全部 SQL 并运行 [AccountSchemaTest](../ad-platform/demo/src/test/java/com/example/adplatform/repository/AccountSchemaTest.java)。测试结束后回滚测试记录。检查通过后应看到 `BUILD SUCCESS` 和 `Ad platform checks passed`。
