# RBAC 项目 · 第 6 步：测试与优化

> 日期：2026-06-01
> 项目：`projects/rbac-system`
> 范围：10 个测试文件，覆盖单元测试 + 集成测试 + 动态鉴权 + 权限热更新 + AOP 日志

---

## 一、测试全景图

| 测试文件 | 类型 | 核心验证 |
|---------|------|---------|
| RbacInfrastructureIntegrationTest | 集成 | 种子数据 + CRUD + 多表联查 |
| ResultTest | 单元 | Result/ErrorCode/异常/分页 |
| JwtUtilsTest | 纯单元 | Token 生成/解析/验证/过期 |
| UserServiceTest | 单元(Mockito) | 用户 CRUD + 角色分配逻辑 |
| RoleServiceTest | 单元(Mockito) | 角色 CRUD + 级联删除 + 缓存刷新 |
| AuthControllerTest | 集成(MockMvc) | 登录/刷新/认证链路 |
| UserControllerTest | 集成(MockMvc) | 用户 CRUD + 权限控制 |
| RoleControllerTest | 集成(MockMvc) | 角色 CRUD + 权限分配 |
| DynamicAuthorizationTest | 集成 | 动态 RBAC + 缓存验证 |
| PermissionHotUpdateAndOpLogTest | 集成(无@Transactional) | 权限热更新 + AOP 操作日志 |

---

## 二、单元测试 vs 集成测试

| | 单元测试 | 集成测试 |
|---|---|---|
| 注解 | @ExtendWith(MockitoExtension.class) | @SpringBootTest + @AutoConfigureMockMvc |
| 速度 | 毫秒级 | 秒级 |
| 依赖 | Mock 所有外部依赖 | 真实 H2 + 真实 Bean |
| 测什么 | "逻辑对不对" | "组件协作对不对" |

---

## 三、单元测试核心技巧

### Mockito 速查
| 方法 | 作用 |
|------|------|
| when(mock.method()).thenReturn(val) | 定义模拟行为 |
| when(mock.method()).thenAnswer(inv -> { ... }) | 自定义回调（模拟 ID 回填） |
| verify(mock).method() | 验证调用 1 次 |
| verify(mock, never()).method() | 验证未调用 |
| verifyNoInteractions(mock) | 验证完全未使用 |

### JwtUtilsTest — 纯 Java 测试
- 不启动 Spring，直接 `new JwtUtils()`
- 用 `ReflectionTestUtils.setField()` 注入 @Value 字段
- 覆盖：生成→解析→验证→篡改→过期→Refresh Token 格式

### UserServiceTest — Mock Mapper 测 Service
- 12 个测试：getUser(2) + createUser(2) + updateUser(2) + deleteUser(2) + assignRoles(3) + listUsers(1)
- 关键验证：密码加密、用户名唯一校验、先删后插、缓存清除

### RoleServiceTest — 测级联和缓存
- 10 个测试：getRole(2) + createRole(2) + deleteRole(2) + assignPermissions(3) + listRoles(1)
- 关键验证：删除角色 5 步级联全部执行、权限分配后缓存刷新

---

## 四、集成测试核心技巧

### MockMvc 测试模式
```java
mockMvc.perform(post("/api/v1/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(request)))
    .andExpect(status().isOk())
    .andExpect(jsonPath("$.code").value(200));
```

### @BeforeEach 登录获取 Token
```java
@BeforeEach
void setUp() throws Exception {
    adminToken = login("admin", "admin123");
    zhangsanToken = login("zhangsan", "user123");
}
```

### 三维度覆盖
| 维度 | 场景 |
|------|------|
| 认证 | 无 Token → 401 / 有效 Token → 200 |
| 授权 | admin → 200 / zhangsan → 403 |
| 业务 | 正常 / 参数校验(400) / 重复(1003) / 不存在(1001) |

### @Transactional 在测试中
- 加了：每个测试后自动回滚 → 适合 CRUD 测试
- 不加：数据保留 → 适合权限热更新（需要跨请求保持数据）

---

## 五、权限热更新完整链路（⭐最复杂测试）

```
1. zhangsan POST /users → 403
2. 手动给 ROLE_USER 添加 user:create 权限
3. refreshCache() + clearUserPermCache()
4. zhangsan 重新登录 → POST /users → 200 ✅
5. 清理：删除刚才添加的权限
```

---

## 六、操作日志验证

```java
// 执行 @OperationLog 标注的操作
mockMvc.perform(post("/api/v1/users")...)

// 验证 sys_operation_log
SysOperationLog log = ...;
assertEquals("用户管理", log.getModule());
assertEquals("创建用户", log.getAction());
assertEquals("SUCCESS", log.getResult());
assertTrue(log.getCostMs() >= 0);
```

---

## 七、测试最佳实践

1. **Mock 原则**：只 Mock 你不拥有代码的依赖（DB/Redis/HTTP → Mock；DTO/枚举 → 不 Mock）
2. **测试覆盖**：正常路径 + 异常路径 + 边界条件
3. **@Nested 分组**：按方法名分组，测试报告清晰
4. **@DisplayName**：中文描述，方便阅读
5. **verify 验证行为**：不只断言返回值，还要验证关键方法被调用
6. **@Transactional 测试坑**：权限热更新测试不能加 @Transactional

---

## 八、面试高频题

1. **单元测试和集成测试的区别？什么时候用哪个？**
2. **Mockito 的 when/verify/any 分别是什么？**
3. **@Transactional 在测试中的作用？为什么有些测试不能加？**
4. **如何测试 JWT Token 的有效性（过期、篡改、无效）？**
5. **如何测试动态 RBAC 鉴权（有权限 vs 无权限 vs 未认证）？**
6. **如何测试权限热更新（修改权限后不重启即生效）？**
7. **MockMvc 如何模拟 HTTP 请求和验证 JSON 响应？**
8. **ReflectionTestUtils 是什么？什么时候用？**
