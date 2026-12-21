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

- **账号与会员分开。** 员工离职时只需停用个人账号，广告继续归属原商家。会员整体停用时，后续登录逻辑还应检查会员状态。表里的开关本身不会拦截 HTTP 请求。
- **当前一个账号对应一个角色。** 在用户表中存角色代码，外键指向角色表。修改中文显示名只需改一行。三种角色的具体接口权限仍由 Spring Security 实施。若将来同一账号必须同时担任多个角色，再引入用户角色关联表并调整会员约束。
- **角色和数据范围分别判断。** 角色决定能否提交广告，会员编号决定能提交或修改哪家的广告。商家查询应将登录账号的 `member_id` 用于匹配 `ads.merchant_id`，不能用账号本身的 `id`。本次未对旧广告表新增外键。
- **管理员没有会员归属。** `CHECK` 要求管理员的会员编号为空，商家和媒体的会员编号必填。组合外键同时核对会员编号和角色代码，避免把广告投放商绑定到媒体会员。为此会员表需要对应的唯一索引。当前商家和媒体各有一种业务角色。

## 初始化和升级

[004_platform_accounts.sql](../ad-platform/demo/db/004_platform_accounts.sql) 建立三张表、三种角色和两个演示商家，沿用编号 1 和 2。不会生成默认登录账号或密码。现有登录仍由 `MerchantAccounts` 和 Spring Security 在内存中处理。

新库按 001 到 004 的顺序初始化。对于已有 001 到 003 的数据库，先备份并核对商家编号 1 和 2 的归属，再单独执行 004。重复执行 004 会保留同主键的现有记录，不会修复手工改错的表结构。若需回退本阶段应用代码，可暂时保留未被读取的新表，避免丢失后续录入的数据。

在根目录运行 `.\check-ad.ps1 -Offline`，脚本会使用独立的 MySQL，加载全部 SQL 并运行 [AccountSchemaTest](../ad-platform/demo/src/test/java/com/example/adplatform/repository/AccountSchemaTest.java)。测试结束后回滚测试记录。检查通过后应看到 `BUILD SUCCESS` 和 `Ad platform checks passed`。
