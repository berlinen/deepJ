# RBAC 项目 · 第 3 步：MyBatis-Plus 配置层 + Mapper 数据访问层

> 日期：2026-06-01
> 项目：`projects/rbac-system`
> 范围：config/ 包（MybatisPlusConfig、AuditingMetaObjectHandler、RedisConfig）+ mapper/ 包（6 个 Mapper）

---

## 一、MybatisPlusConfig — MP 插件链

### 核心结构
```
MybatisPlusInterceptor（外层拦截器）
    ├── PaginationInnerInterceptor（分页，必须最先注册）
    ├── OptimisticLockerInnerInterceptor（乐观锁）
    └── 其他（租户、防全表更新等）
```

### 关键知识点
1. **插件顺序至关重要** — 分页必须在最前，否则 SQL 改写冲突
2. **DbType 决定分页方言** — H2 用 `LIMIT/OFFSET`，MySQL 用 `LIMIT ?,?`，Oracle 用 `ROWNUM`
3. **@MapperScan vs @Mapper** — 等价，企业推荐 @MapperScan 统一管理

### 面试题
- MP 插件的工作原理？→ 基于 MyBatis Interceptor 动态代理，在 SQL 执行前后介入
- 分页插件怎么工作的？→ 拦截 SQL，自动追加 LIMIT/OFFSET（根据 DbType 选择方言）

---

## 二、AuditingMetaObjectHandler — 审计自动填充

### 触发时机
```
userMapper.insert(user) → MP 检测 @TableField(fill) → 回调 insertFill()
userMapper.updateById(user) → MP 检测 @TableField(fill) → 回调 updateFill()
```

### INSERT 填充 4 个字段 vs UPDATE 填充 2 个字段
| 字段 | INSERT | UPDATE | 原因 |
|------|--------|--------|------|
| createdAt | ✅ | ❌ | 创建时间不变 |
| createdBy | ✅ | ❌ | 创建人不变 |
| updatedAt | ✅ | ✅ | 每次操作都更新 |
| updatedBy | ✅ | ✅ | 每次操作都更新 |

### strict 模式 vs 强制填充
- `strictInsertFill`：只在字段为 null 时填充（推荐）
- `setFieldValByName`：强制覆盖（危险）

### currentOperator() 获取当前登录人
- 从 `SecurityContextHolder` 取用户名
- 未登录（定时任务/初始化）回退 "system"
- **面试追问**：异步线程拿不到 SecurityContext → `MODE_INHERITABLETHREADLOCAL` 或 `TaskDecorator`

---

## 三、RedisConfig — 序列化策略

### 为什么自定义？
默认 JDK 序列化 → Redis 中存的是二进制字节流（乱码不可读）

### 序列化方案
| 部分 | 序列化器 | 原因 |
|------|---------|------|
| Key | StringRedisSerializer | UTF-8 编码，redis-cli 直接可读 |
| HashKey | StringRedisSerializer | 同上 |
| Value | GenericJackson2JsonRedisSerializer | JSON 格式 + 自动类型还原 |
| HashValue | GenericJackson2JsonRedisSerializer | 同上 |

### Generic vs 非 Generic Jackson 序列化器
- Generic 版：自动写入 `@class` 字段，反序列化还原原始类型 → 推荐
- 非 Generic 版：需手动指定 Class，默认返回 LinkedHashMap

### Lettuce vs Jedis
| | Lettuce（默认） | Jedis |
|---|---|---|
| IO 模型 | 非阻塞（Netty） | 阻塞 |
| 线程安全 | ✅ 一个连接多线程共享 | ❌ 每线程需独立连接 |
| 集群支持 | 原生支持 | 需连接池 |

---

## 四、Mapper 层

### BaseMapper 提供的零 SQL CRUD
| 方法 | 等价 SQL |
|------|---------|
| insert(entity) | INSERT INTO ... |
| deleteById(id) | UPDATE SET is_deleted=1（逻辑删除） |
| updateById(entity) | UPDATE ... WHERE id=? AND version=?（乐观锁） |
| selectById(id) | SELECT * WHERE id=? AND is_deleted=0 |
| selectList(wrapper) | SELECT * WHERE 条件 |
| selectPage(page, wrapper) | SELECT * WHERE 条件 LIMIT ? OFFSET ? |

### UserMapper 的 RBAC 核心查询

**查询用户角色（3 表联查）：**
```sql
SELECT r.role_code FROM sys_role r
INNER JOIN sys_user_role ur ON ur.role_id = r.id
WHERE ur.user_id = #{userId} AND r.is_deleted = 0
```

**查询用户权限（4 表联查）：**
```sql
SELECT p.perm_code FROM sys_permission p
INNER JOIN sys_role_permission rp ON rp.permission_id = p.id
INNER JOIN sys_user_role ur ON ur.role_id = rp.role_id
WHERE ur.user_id = #{userId} AND p.is_deleted = 0
```

### `#{}` vs `${}`
- `#{userId}` → PreparedStatement 预编译，安全防注入 → ✅ 永远优先用
- `${tableName}` → 字符串拼接，有 SQL 注入风险 → ❌ 仅动态表名/列名时用

---

## 五、6 个文件对照 RBAC 代码清单

| 文件 | 行数 | 核心能力 |
|------|------|---------|
| MybatisPlusConfig | 52 | 插件链注册 + @MapperScan |
| AuditingMetaObjectHandler | 68 | INSERT/UPDATE 审计自动填充 |
| RedisConfig | 81 | Key=String, Value=JSON 序列化 |
| UserMapper | 63 | BaseMapper + 2 个多表联查 |
| RoleMapper | 47 | BaseMapper + 1 个多表联查 |
| PermissionMapper | 30 | 纯 BaseMapper 单表 |
| UserRoleMapper | 29 | 纯 BaseMapper 关联表 |
| RolePermissionMapper | 29 | 纯 BaseMapper 关联表 |
| OperationLogMapper | 16 | 纯 BaseMapper 日志 |
