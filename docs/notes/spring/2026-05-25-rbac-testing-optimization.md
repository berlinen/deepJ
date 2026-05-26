# RBAC 项目：测试与优化（模块六）

## 需求背景

模块 1-5 完成了完整的功能实现（JWT 认证 + 动态 RBAC + RESTful API + AOP 日志），本阶段为项目补齐测试体系，验证测试覆盖率、权限热更新链路和操作日志记录的正确性。

企业项目中，测试不是可选项：
- 没有测试的代码 = 不可靠的代码
- Service 层是业务逻辑最密集的地方，必须有充分的单元测试
- 权限系统的正确性关乎安全，必须有端到端验证

## 测试体系总览

```
RBAC 项目测试分层：

┌────────────────────────────────────────────┐
│ 端到端集成测试（@SpringBootTest + MockMvc）    │  ← 验证完整链路协作
├────────────────────────────────────────────┤
│ Controller 集成测试（MockMvc + JWT）           │  ← 验证 API 层行为
├────────────────────────────────────────────┤
│ Service 单元测试（Mockito + JUnit 5）          │  ← 验证业务逻辑正确性
├────────────────────────────────────────────┤
│ 工具类单元测试（纯 Java，无 Spring）            │  ← 验证 JWT、Result 等
└────────────────────────────────────────────┘

当前测试数量：105 项全部通过
```

## 代码路径

| 文件 | 类型 | 说明 |
|------|------|------|
| `service/UserServiceTest.java` | 单元测试 | 12 项：CRUD + 角色分配 + 缓存清除验证 |
| `service/RoleServiceTest.java` | 单元测试 | 10 项：CRUD + 权限分配 + 级联删除 + 缓存刷新 |
| `service/PermissionHotUpdateAndOpLogTest.java` | 集成测试 | 3 项：权限热更新端到端 + 操作日志验证 |
| `controller/UserControllerTest.java` | 集成测试 | 12 项：用户 API 全链路（认证+授权+业务） |
| `controller/RoleControllerTest.java` | 集成测试 | 11 项：角色 API 全链路 |
| `controller/AuthControllerTest.java` | 集成测试 | 6 项：登录/刷新/Token 认证 |
| `security/DynamicAuthorizationTest.java` | 集成测试 | 16 项：动态鉴权 + 缓存验证 |
| `security/JwtUtilsTest.java` | 单元测试 | 11 项：Token 生成/解析/验证 |
| `RbacInfrastructureIntegrationTest.java` | 集成测试 | 14 项：种子数据 + CRUD + 关联查询 |
| `common/ResultTest.java` | 单元测试 | 6 项：Result/BusinessException |

---

## 核心原理

### 1. 单元测试 vs 集成测试的选择

**单元测试（UserServiceTest / RoleServiceTest）：**
- 用 `@ExtendWith(MockitoExtension.class)` 启用 Mockito
- 用 `@Mock` 模拟 Mapper、PasswordEncoder 等依赖
- 用 `@InjectMocks` 自动注入到目标 Service
- 不启动 Spring 容器，毫秒级执行

**集成测试（Controller 测试 + 热更新测试）：**
- 用 `@SpringBootTest + @AutoConfigureMockMvc` 加载完整上下文
- 验证 Filter 链 + Controller + Service + Mapper 的真实协作
- 用 H2 内存数据库，秒级执行

**什么时候选哪个？**
- 业务逻辑复杂、分支多 → 单元测试（隔离测试每个分支）
- 组件协作、HTTP 状态码、Filter 链 → 集成测试
- 两者互补，不能替代

### 2. Mockito 核心用法

```java
// 模拟行为
when(userMapper.selectById(1L)).thenReturn(user);
when(passwordEncoder.encode("abc")).thenReturn("$2a$10$hash");

// 验证调用
verify(userMapper).insert(any(SysUser.class));
verify(userPermissionService).clearUserPermCache(1L);
verify(userMapper, never()).deleteById(anyLong());

// 捕获参数
ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
verify(userMapper).insert(captor.capture());
assertEquals("encrypted", captor.getValue().getPassword());
```

**MyBatis-Plus 3.5.7 的 Mock 坑：**
BaseMapper 的 `insert(T)` 和 `insert(Collection<T>)` 重载导致 `any()` 歧义。
解决方案：用 `any(SysUser.class)` 替代 `any()`，明确类型。

### 3. @Transactional 在测试中的陷阱

**@Transactional 让测试自动回滚**，保证测试间隔离。但有些场景不能用：

- **权限热更新测试**：需要在请求间保持数据变更（权限分配后刷新缓存），@Transactional 会回滚这些变更
- **操作日志测试**：日志写入和后续查询需要在同一事务可见范围内

**解决方案：**
- 不用 @Transactional
- 测试末尾手动清理数据（回滚权限变更、删除测试用户）
- 或者用 `@DirtiesContext` 标记测试类（每次测试后重建上下文，但速度慢）

### 4. 权限热更新的完整链路

```
管理员修改权限（数据库操作）
  → PermissionCacheService.refreshCache() 刷新 URL→权限映射
  → UserPermissionService.clearUserPermCache(userId) 清除用户权限缓存
  → 下次请求时缓存 miss → 从 DB 重新加载 → 新权限生效
```

**测试验证步骤：**
1. zhangsan 访问 POST /api/v1/users → 403（无 user:create 权限）
2. 为 ROLE_USER 添加 user:create 权限（直接操作 role_permission 表）
3. 刷新缓存
4. zhangsan 重新登录 + 访问 POST /api/v1/users → 200（权限生效）

### 5. 操作日志的验证策略

操作日志由 AOP 切面自动记录，测试需要验证：
- **module/action 正确**：从 @OperationLog 注解中读取
- **result 正确**：SUCCESS 或 FAIL
- **method 包含方法签名**：如 `UserController.createUser(..)`
- **costMs ≥ 0**：操作耗时

验证方法：执行操作前记录日志数量，操作后查询最新日志，断言字段正确。

---

## 面试题延伸

1. **Mockito 的 @Mock 和 @MockBean 有什么区别？**
   - @Mock：纯 Mockito，不依赖 Spring 容器
   - @MockBean：Spring Boot Test，替换容器中的 Bean 为 Mock
   - 单元测试用 @Mock，集成测试用 @MockBean

2. **为什么单元测试比集成测试快？**
   - 不启动 Spring 容器（省 2-5 秒）
   - 不连接数据库（省网络 IO）
   - 直接调用方法，无 AOP/事务代理

3. **如何测试 @Transactional 事务回滚？**
   - 方式一：用 @SpringBootTest + @Transactional，测试自动回滚
   - 方式二：手动触发异常，查询数据库确认操作被回滚
   - 注意：同类内部调用不走 AOP 代理，@Transactional 不生效

4. **verifyNoInteractions 和 verify(never) 的区别？**
   - verifyNoInteractions(mock)：mock 对象完全没有被调用过
   - verify(mock, never()).method()：某个特定方法没被调用
   - 前者更严格（所有方法都没调用），后者只检查指定方法

5. **为什么权限热更新测试不加 @Transactional？**
   - @Transactional 在测试结束时回滚所有数据
   - 权限修改需要在 MockMvc 请求间可见
   - 回滚会导致缓存刷新后查到的数据丢失

---

## 练习

1. **增加 AuthService 单元测试**：用 Mockito 模拟 UserMapper、PasswordEncoder、JwtUtils，测试 login/refresh/logout 的业务逻辑
2. **增加 OperationLogAspect 单元测试**：模拟 ProceedingJoinPoint，验证 saveLog 方法的参数序列化和异常处理
3. **增加分页边界测试**：page=0（非法）、size=200（超限）、keyword 包含 SQL 注入字符
4. **对比测试执行时间**：`mvn test` 后记录单元测试 vs 集成测试的平均耗时差异
