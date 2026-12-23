# JPA 查询

[UserRepository](../../ad-platform/demo/src/main/java/com/example/adplatform/repository/UserRepository.java) 中有这样一个接口方法。

```java
@EntityGraph(attributePaths = {"role", "member"})
Optional<PlatformUser> findByUsername(String username);
```

Spring Data 为接口创建代理对象，即运行时负责执行接口方法的对象。Spring 创建 AccountService 时把这个对象传入构造方法，这个过程叫依赖注入。

- `findBy` 表示按条件查询，`Username` 对应 Java 实体的 `username` 属性。
- Hibernate 根据映射生成 SQL。JDBC 负责绑定查询参数并与 MySQL 通信。
- 用户名有唯一索引。查到了就返回包含账号的 Optional，查不到就返回空 Optional。服务层用 `orElseThrow` 处理查不到的情况。
- `@EntityGraph` 指定这次还需要角色和会员。本项目实测的 SQL 对会员表用了左连接，因此管理员没有会员也能被返回。

### 什么时候手写查询

简单筛选可以用方法名推导。首次建号需要一次写入三条记录，所以 `seedUsers` 用原生 SQL。广告审核要同时检查广告编号和待审核状态，所以 [AdRepository](../../ad-platform/demo/src/main/java/com/example/adplatform/repository/AdRepository.java) 使用条件更新。更新一行才代表操作成功，重复请求不会覆盖第一次的结果。

**验证** [UserRepositoryTest](../../ad-platform/demo/src/test/java/com/example/adplatform/repository/UserRepositoryTest.java) 在查询后清空持久化上下文，再读取关联字段，验证登录所需数据已经加载。

参考 [Spring Data JPA 查询说明](https://docs.spring.io/spring-data/jpa/reference/jpa/query-methods.html)。
