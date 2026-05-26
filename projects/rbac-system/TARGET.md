# 项目一：企业权限管理系统（RBAC）— 项目目标与实现计划

> **定位**：Spring Boot 实战入门项目，掌握企业级认证授权体系。这是每个 Java 工程师必须独立完成的基础项目。
> **技术栈**：Spring Boot 3 + Spring Security + JWT + MyBatis-Plus + MySQL + Redis
> **预计周期**：3 周（结合 learning/spring 阶段同步推进）

---

## 项目背景

企业内部系统需要精细化的权限控制：不同角色的用户只能访问和操作被授权的资源。
本项目实现一个完整的 RBAC（Role-Based Access Control）权限管理系统，包含用户管理、角色管理、权限管理、动态鉴权等核心功能。

---

## 总体目标

完成本项目后，你必须能做到：
- 独立搭建 Spring Boot 3 多层架构项目（Controller / Service / DAO）
- 实现 JWT 双 Token（Access + Refresh）认证机制
- 实现基于数据库的动态 RBAC 权限控制（无需重启服务更新权限）
- 用 Redis 缓存权限数据，提高鉴权性能
- 提供标准 RESTful API + 统一响应格式 + 全局异常处理
- 通过大厂面试中的 Spring Security / JWT 专项问题

---

## 模块一：项目初始化与数据库设计（第 1-3 天）

### 必须掌握
- Maven 多层依赖管理，`<parent>` 继承 Spring Boot BOM
- Spring Boot 多环境配置（dev / prod）
- RBAC 数据模型设计（5 张核心表）
- 索引策略：联合索引、覆盖索引
- 软删除设计：`is_deleted` + `deleted_at`

### 实战任务
```sql
-- RBAC 核心表设计
CREATE TABLE sys_user (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    username    VARCHAR(50) NOT NULL UNIQUE,
    password    VARCHAR(100) NOT NULL,         -- BCrypt 加密
    email       VARCHAR(100),
    phone       VARCHAR(20),
    status      TINYINT DEFAULT 1,             -- 1:启用 0:禁用
    is_deleted  TINYINT DEFAULT 0,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username),
    INDEX idx_status_deleted (status, is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

CREATE TABLE sys_role (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_name   VARCHAR(50) NOT NULL UNIQUE,   -- ROLE_ADMIN, ROLE_USER
    description VARCHAR(200),
    is_deleted  TINYINT DEFAULT 0,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

CREATE TABLE sys_permission (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    perm_name       VARCHAR(100) NOT NULL,      -- 权限名称
    perm_code       VARCHAR(100) NOT NULL UNIQUE, -- user:list, user:create
    resource_url    VARCHAR(200),               -- 对应 API URL
    method          VARCHAR(10),               -- GET/POST/PUT/DELETE
    parent_id       BIGINT DEFAULT 0,           -- 父权限 ID（菜单树）
    sort_order      INT DEFAULT 0,
    is_deleted      TINYINT DEFAULT 0,
    INDEX idx_perm_code (perm_code),
    INDEX idx_resource (resource_url, method)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限表';

CREATE TABLE sys_user_role (
    id      BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    UNIQUE KEY uk_user_role (user_id, role_id),
    INDEX idx_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

CREATE TABLE sys_role_permission (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    UNIQUE KEY uk_role_perm (role_id, permission_id),
    INDEX idx_permission_id (permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联表';
```

```xml
<!-- pom.xml 核心依赖 -->
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-security</artifactId>
    </dependency>
    <dependency>
        <groupId>com.baomidou</groupId>
        <artifactId>mybatis-plus-boot-starter</artifactId>
        <version>3.5.5</version>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-api</artifactId>
        <version>0.12.3</version>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-redis</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-validation</artifactId>
    </dependency>
</dependencies>
```

---

## 模块二：统一基础设施（第 4-5 天）

### 必须掌握
- `Result<T>` 统一响应格式
- `@ControllerAdvice` + `@ExceptionHandler` 全局异常处理
- `@Valid` 参数校验 + 自定义校验注解
- MyBatis-Plus `MetaObjectHandler` 自动填充

### 实战任务
```java
// 统一响应体
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Result<T> {
    private int code;
    private String message;
    private T data;
    private long timestamp;

    public static <T> Result<T> ok(T data) {
        return new Result<>(200, "success", data, System.currentTimeMillis());
    }

    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null, System.currentTimeMillis());
    }
}

// 全局异常处理
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
            .forEach(e -> errors.put(e.getField(), e.getDefaultMessage()));
        return Result.fail(400, "参数校验失败");
    }

    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusiness(BusinessException ex) {
        log.warn("业务异常: {}", ex.getMessage());
        return Result.fail(ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public Result<Void> handleAccessDenied(AccessDeniedException ex) {
        return Result.fail(403, "无权限访问");
    }

    @ExceptionHandler(Exception.class)
    public Result<Void> handleGeneral(Exception ex) {
        log.error("系统异常", ex);
        return Result.fail(500, "系统内部错误");
    }
}

// 自动填充
@Component
public class MetaObjectHandlerImpl implements MetaObjectHandler {
    @Override
    public void insertFill(MetaObject metaObject) {
        this.strictInsertFill(metaObject, "createdAt", LocalDateTime.class, LocalDateTime.now());
        this.strictInsertFill(metaObject, "updatedAt", LocalDateTime.class, LocalDateTime.now());
        // 从 SecurityContext 获取当前操作用户
        String currentUser = getCurrentUsername();
        this.strictInsertFill(metaObject, "createdBy", String.class, currentUser);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        this.strictUpdateFill(metaObject, "updatedAt", LocalDateTime.class, LocalDateTime.now());
    }

    private String getCurrentUsername() {
        return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
            .map(Authentication::getName)
            .orElse("system");
    }
}
```

---

## 模块三：JWT 认证体系（第 6-10 天）

### 必须掌握
- JWT 结构（Header.Payload.Signature）
- Access Token（15min）+ Refresh Token（7d）双 Token 机制
- `OncePerRequestFilter` 拦截请求，解析 Token，注入 SecurityContext
- Refresh Token 存 Redis，支持主动失效（踢人下线）

### 实战任务
```java
// JWT 工具类
@Component
public class JwtUtils {
    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-token-expire:900}")    // 15分钟
    private long accessTokenExpire;

    @Value("${jwt.refresh-token-expire:604800}") // 7天
    private long refreshTokenExpire;

    // 生成 Access Token
    public String generateAccessToken(Long userId, String username, List<String> roles) {
        return Jwts.builder()
            .subject(String.valueOf(userId))
            .claim("username", username)
            .claim("roles", roles)
            .claim("type", "access")
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + accessTokenExpire * 1000))
            .signWith(getSigningKey())
            .compact();
    }

    // 生成 Refresh Token（简单随机 UUID，不含敏感信息）
    public String generateRefreshToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    // 解析 Token
    public Claims parseToken(String token) {
        return Jwts.parser()
            .verifyWith(getSigningKey())
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}

// JWT 认证过滤器
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtUtils jwtUtils;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = resolveToken(request);
        if (StringUtils.hasText(token) && jwtUtils.validateToken(token)) {
            Claims claims = jwtUtils.parseToken(token);
            Long userId = Long.valueOf(claims.getSubject());
            String username = claims.get("username", String.class);

            // 构建认证对象（不重复查 DB，Token 中已有必要信息）
            List<String> roles = claims.get("roles", List.class);
            List<GrantedAuthority> authorities = roles.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());

            UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(userId, null, authorities);
            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(auth);
        }
        filterChain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String bearer = request.getHeader("Authorization");
        if (StringUtils.hasText(bearer) && bearer.startsWith("Bearer ")) {
            return bearer.substring(7);
        }
        return null;
    }
}

// 登录服务
@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final RedisTemplate<String, String> redisTemplate;
    private static final long REFRESH_TOKEN_EXPIRE = 7 * 24 * 3600;

    public LoginResponse login(LoginRequest req) {
        // 1. 查用户
        SysUser user = userMapper.selectOne(
            new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, req.getUsername())
        );
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        if (user.getStatus() != 1) {
            throw new BusinessException(403, "账号已禁用");
        }

        // 2. 查权限
        List<String> roles = userMapper.selectRolesByUserId(user.getId());

        // 3. 生成 Token
        String accessToken = jwtUtils.generateAccessToken(user.getId(), user.getUsername(), roles);
        String refreshToken = jwtUtils.generateRefreshToken();

        // 4. Refresh Token 存 Redis
        String redisKey = "refresh_token:" + user.getId();
        redisTemplate.opsForValue().set(redisKey, refreshToken, REFRESH_TOKEN_EXPIRE, TimeUnit.SECONDS);

        return new LoginResponse(accessToken, refreshToken, "Bearer", 900L);
    }

    public TokenResponse refresh(String refreshToken) {
        // 此处应先从 refreshToken 反查 userId（可用 Redis Hash 双向索引）
        // 简化示例：实际需要存 refreshToken→userId 的映射
        // ...
        return null;
    }
}
```

---

## 模块四：动态 RBAC 权限控制（第 11-14 天）

### 必须掌握
- 从数据库动态加载 URL → 权限的映射关系
- `FilterSecurityInterceptor` 或 Spring Security 6 的 `AuthorizationManager`
- Redis 缓存权限数据，`@RefreshScope` 或手动 cache evict
- 权限热更新：修改数据库后无需重启

### 实战任务
```java
// 权限缓存 Service
@Service
@RequiredArgsConstructor
@Slf4j
public class PermissionCacheService {
    private final PermissionMapper permissionMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private static final String PERM_CACHE_KEY = "sys:url_perm_map";

    // 从缓存或数据库加载 URL → 权限code 的映射
    @SuppressWarnings("unchecked")
    public Map<String, List<String>> getUrlPermissionMap() {
        Map<String, List<String>> cached = (Map<String, List<String>>)
            redisTemplate.opsForValue().get(PERM_CACHE_KEY);
        if (cached != null) {
            return cached;
        }
        return refreshCache();
    }

    // 刷新缓存（权限变更后调用）
    public Map<String, List<String>> refreshCache() {
        List<SysPermission> perms = permissionMapper.selectList(
            new LambdaQueryWrapper<SysPermission>()
                .isNotNull(SysPermission::getResourceUrl)
                .eq(SysPermission::getIsDeleted, 0)
        );

        Map<String, List<String>> urlPermMap = perms.stream()
            .collect(Collectors.groupingBy(
                p -> p.getMethod() + ":" + p.getResourceUrl(),
                Collectors.mapping(SysPermission::getPermCode, Collectors.toList())
            ));

        redisTemplate.opsForValue().set(PERM_CACHE_KEY, urlPermMap, 30, TimeUnit.MINUTES);
        log.info("权限缓存已刷新，共 {} 条 URL 映射", urlPermMap.size());
        return urlPermMap;
    }
}

// 动态权限校验
@Component
@RequiredArgsConstructor
public class DynamicAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {
    private final PermissionCacheService permissionCacheService;
    private final UserPermissionService userPermissionService;

    @Override
    public AuthorizationDecision check(Supplier<Authentication> authentication,
                                       RequestAuthorizationContext context) {
        HttpServletRequest request = context.getRequest();
        String method = request.getMethod();
        String uri = request.getRequestURI();
        String key = method + ":" + uri;

        // 查询该 URL 需要哪些权限
        Map<String, List<String>> urlPermMap = permissionCacheService.getUrlPermissionMap();
        List<String> requiredPerms = urlPermMap.get(key);

        // URL 不在权限表中 → 公开接口，放行
        if (requiredPerms == null || requiredPerms.isEmpty()) {
            return new AuthorizationDecision(true);
        }

        Authentication auth = authentication.get();
        if (auth == null || !auth.isAuthenticated()) {
            return new AuthorizationDecision(false);
        }

        // 查询当前用户拥有的权限
        Long userId = (Long) auth.getPrincipal();
        Set<String> userPerms = userPermissionService.getUserPermCodes(userId);

        // 判断是否有任意一个所需权限
        boolean granted = requiredPerms.stream().anyMatch(userPerms::contains);
        return new AuthorizationDecision(granted);
    }
}
```

---

## 模块五：API 接口实现（第 15-18 天）

### 必须掌握
- RESTful API 设计规范（版本号、资源路径、HTTP 方法语义）
- 分页查询：`IPage<T>` + 前端参数 `PageQuery`
- 批量操作：角色分配、权限分配
- 操作日志切面：`@OperationLog` 自定义注解

### 实战任务
```java
// 用户管理 Controller
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Validated
public class UserController {
    private final UserService userService;

    @GetMapping
    @PreAuthorize("hasAuthority('user:list')")
    public Result<PageResult<UserVO>> listUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword) {
        return Result.ok(userService.listUsers(page, size, keyword));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('user:create')")
    public Result<Long> createUser(@Valid @RequestBody UserCreateRequest req) {
        return Result.ok(userService.createUser(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('user:update')")
    public Result<Void> updateUser(@PathVariable Long id,
                                   @Valid @RequestBody UserUpdateRequest req) {
        userService.updateUser(id, req);
        return Result.ok(null);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('user:delete')")
    public Result<Void> deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return Result.ok(null);
    }

    // 分配角色
    @PutMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('user:assign-role')")
    public Result<Void> assignRoles(@PathVariable Long id,
                                    @RequestBody List<Long> roleIds) {
        userService.assignRoles(id, roleIds);
        return Result.ok(null);
    }
}

// 操作日志切面
@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
public class OperationLogAspect {
    private final OperationLogMapper logMapper;

    @Around("@annotation(operationLog)")
    public Object around(ProceedingJoinPoint pjp, OperationLog operationLog) throws Throwable {
        long start = System.currentTimeMillis();
        Object result = null;
        Throwable error = null;
        try {
            result = pjp.proceed();
            return result;
        } catch (Throwable t) {
            error = t;
            throw t;
        } finally {
            saveLog(pjp, operationLog, result, error, System.currentTimeMillis() - start);
        }
    }

    private void saveLog(ProceedingJoinPoint pjp, OperationLog annotation,
                         Object result, Throwable error, long cost) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            SysOperationLog log = new SysOperationLog();
            log.setOperator(auth != null ? auth.getName() : "anonymous");
            log.setModule(annotation.module());
            log.setAction(annotation.action());
            log.setMethod(pjp.getSignature().toShortString());
            log.setParams(JSON.toJSONString(pjp.getArgs()));
            log.setResult(error == null ? "SUCCESS" : "FAIL:" + error.getMessage());
            log.setCostMs(cost);
            log.setCreatedAt(LocalDateTime.now());
            logMapper.insert(log);
        } catch (Exception e) {
            // 日志不能影响主流程
        }
    }
}
```

---

## 模块六：测试与优化（第 19-21 天）

### 必须掌握
- `@SpringBootTest` + `@WithMockUser` 集成测试
- `MockMvc` 测试 Controller 层
- Testcontainers 启动真实 MySQL/Redis 做集成测试
- 接口压测：JMeter / wrk，分析性能瓶颈

### 实战任务
```java
// Controller 测试
@SpringBootTest
@AutoConfigureMockMvc
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @Test
    @WithMockUser(authorities = "user:list")
    void listUsers_shouldReturn200() throws Exception {
        PageResult<UserVO> pageResult = PageResult.of(List.of(), 0, 1, 20);
        when(userService.listUsers(1, 20, null)).thenReturn(pageResult);

        mockMvc.perform(get("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200));
    }

    @Test
    @WithMockUser(authorities = "other")
    void listUsers_withoutPermission_shouldReturn403() throws Exception {
        mockMvc.perform(get("/api/v1/users"))
            .andExpect(status().isForbidden());
    }
}
```

---

## 完成标准（自测 Checklist）

- [x] 数据库 5 张表设计完成，索引合理，有注释
- [x] Spring Security + JWT 认证链路完整（登录 → Token → 鉴权 → 刷新 → 退出）
- [x] 动态权限：修改数据库权限配置后，无需重启即生效
- [x] Redis 缓存权限数据，命中率可验证（已替换为 RedisTemplate，支持分布式共享 + TTL）
- [x] RESTful API 符合规范，统一响应格式
- [x] 全局异常处理覆盖所有异常类型
- [x] 操作日志切面正常记录（OperationLogAspect @Around，SysOperationLog 写入 DB）
- [x] Controller 层测试覆盖率 ≥ 80%（UserControllerTest 12项 + RoleControllerTest 11项，全部通过）

### 进度记录

- 2026-05-26：完成模块四（动态 RBAC 权限控制）
  - 缓存服务：PermissionCacheService（URL→权限映射懒加载+双重检查锁）、UserPermissionService（用户权限缓存）
  - 动态鉴权：DynamicAuthorizationManager（AuthorizationManager 实现+通配符匹配）
  - Controller：UserController（演示动态鉴权效果，无需 @PreAuthorize）
  - 配置：SecurityConfig 更新（anyRequest().access(dynamicAuthManager)）
  - ErrorCode：新增 PERMISSION_DENIED(1006)
  - 测试：16 项动态鉴权集成测试，全部通过

- 2026-05-26：完成模块七（Redis 缓存集成）
  - 依赖：添加 spring-boot-starter-data-redis（Lettuce 客户端）
  - 配置：application.yml 添加 Redis 连接配置（host/port/password/Lettuce 连接池）
  - RedisConfig：自定义 RedisTemplate 序列化策略（Key=StringRedisSerializer, Value=GenericJackson2JsonRedisSerializer）
  - PermissionCacheService：ConcurrentHashMap → RedisTemplate（Cache Aside Pattern + TTL 30min）
  - UserPermissionService：ConcurrentHashMap → RedisTemplate（防穿透缓存空值 + 按 userId 清除）
  - AuthService：ConcurrentHashMap → Redis 双向索引（正向 userId→token + 反向 token→userId + TTL）
  - 测试：105 项全部通过（无破坏性变更）
  - 创建学习笔记：`docs/notes/spring/2026-05-26-rbac-redis-integration.md`
  - 内容覆盖：序列化配置、Cache Aside、双向索引、Key 设计规范、穿透/击穿/雪崩
  - 包含 5 道面试题 + 4 个练习

- 2026-05-25：完成模块六（测试与优化）
  - Service 层单元测试：UserServiceTest 12 项 + RoleServiceTest 10 项（Mockito + JUnit 5）
  - 权限热更新端到端测试：修改权限 → 刷新缓存 → 验证鉴权变化
  - 操作日志验证测试：创建用户 → 查 sys_operation_log 确认字段正确
  - 测试总数：从 80 项增加到 105 项，全部通过
  - 创建学习笔记：`docs/notes/spring/2026-05-25-rbac-testing-optimization.md`
  - 内容覆盖：单元测试 vs 集成测试、Mockito 核心用法、@Transactional 陷阱、权限热更新链路
  - 包含 5 道面试题 + 4 个练习

- 2026-05-25：学习文档整理（模块三 ~ 五）
  - 创建学习笔记：`docs/notes/spring/2026-05-25-rbac-jwt-auth-rbac-learning.md`
  - 内容覆盖：JWT 双 Token 机制、JwtAuthenticationFilter 流程、动态 RBAC 鉴权、权限缓存设计、Service 层事务、AOP 操作日志
  - 包含 8 道面试题延伸 + 5 个动手练习
  - 更新 `docs/notes/spring/README.md` 索引
  - 审计全部源码文件注释质量：确认 security/service/controller/aspect 层所有文件已有完整教学注释

- 2026-05-26：完成模块五（API 接口实现）
  - DTO 层：UserVO, UserCreateRequest, UserUpdateRequest, PageQuery, RoleVO, RoleCreateRequest
  - 通用：PageResult<T> 分页包装器，屏蔽 IPage 细节
  - Service 层：UserService（完整 CRUD + 分配角色 + 事务设计）、RoleService（完整 CRUD + 分配权限 + 缓存失效）
  - Controller 层：UserController 升级（完整 CRUD + 分配角色）、RoleController 新增（完整 CRUD + 分配权限）
  - 操作日志：@OperationLog 自定义注解 + OperationLogAspect（@Around + saveLog try-catch）
  - 实体：SysOperationLog（不继承 BaseEntity，不可变审计日志）
  - SQL：sys_operation_log 表 + user:assign-role 权限（id=6）
  - 测试：UserControllerTest 12项 + RoleControllerTest 11项，全部通过
  - 总测试：80 项全部通过
  - 缓存服务：PermissionCacheService（URL→权限映射懒加载+双重检查锁）、UserPermissionService（用户权限缓存）
  - 动态鉴权：DynamicAuthorizationManager（AuthorizationManager 实现+通配符匹配）
  - Controller：UserController（演示动态鉴权效果，无需 @PreAuthorize）
  - 配置：SecurityConfig 更新（anyRequest().access(dynamicAuthManager)）
  - ErrorCode：新增 PERMISSION_DENIED(1006)
  - 测试：16 项动态鉴权集成测试，全部通过

---

## 预期产出文件

```
projects/rbac-system/
└── src/main/java/com/example/rbac/
    ├── config/
    │   ├── SecurityConfig.java          # Spring Security 配置
    │   ├── MyBatisPlusConfig.java       # 分页插件、自动填充
    │   └── RedisConfig.java
    ├── security/
    │   ├── JwtUtils.java
    │   ├── JwtAuthenticationFilter.java
    │   ├── DynamicAuthorizationManager.java
    │   └── UserDetailsServiceImpl.java
    ├── controller/
    │   ├── AuthController.java          # 登录、刷新、退出
    │   ├── UserController.java
    │   ├── RoleController.java
    │   └── PermissionController.java
    ├── service/
    │   ├── AuthService.java
    │   ├── UserService.java
    │   ├── RoleService.java
    │   └── PermissionCacheService.java
    ├── mapper/
    │   ├── UserMapper.java
    │   ├── RoleMapper.java
    │   └── PermissionMapper.java
    ├── entity/
    │   ├── SysUser.java
    │   ├── SysRole.java
    │   └── SysPermission.java
    ├── dto/
    │   ├── request/LoginRequest.java
    │   ├── request/UserCreateRequest.java
    │   └── response/LoginResponse.java
    ├── aspect/
    │   └── OperationLogAspect.java
    └── common/
        ├── Result.java
        ├── PageResult.java
        ├── BusinessException.java
        └── GlobalExceptionHandler.java
```
