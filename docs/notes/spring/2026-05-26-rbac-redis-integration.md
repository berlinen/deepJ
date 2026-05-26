# RBAC 项目 · 模块七：Redis 缓存集成实战

> 日期：2026-05-26  
> 项目：`projects/rbac-system`  
> 目标：将内存缓存（ConcurrentHashMap）替换为 Redis，学习企业级缓存架构

---

## 一、架构变更

```
改造前（内存缓存）                    改造后（Redis 缓存）
┌─────────────┐                    ┌─────────────┐    ┌─────────┐
│  Controller │                    │  Controller │    │         │
└──────┬──────┘                    └──────┬──────┘    │  Redis  │
       │                                  │           │         │
┌──────┴──────┐  ConcurrentHashMap ┌──────┴──────┐   │ perm:url│
│   Service   │◄───────────────────│   Service   │◄──│ user_   │
│             │                    │             │   │ refresh_│
└─────────────┘                    └─────────────┘   └─────────┘
```

### 改造清单

| 服务 | 改造内容 | Redis Key |
|------|---------|-----------|
| `PermissionCacheService` | URL→权限映射缓存 | `rbac:perm:url_map` |
| `UserPermissionService` | userId→权限集合缓存 | `rbac:user_perms:{userId}` |
| `AuthService` | Refresh Token 双向索引 | `rbac:refresh_token:{userId}` + `rbac:refresh_token_lookup:{token}` |
| `RedisConfig` | 自定义序列化策略 | — |

---

## 二、核心知识点

### 2.1 RedisTemplate 序列化配置

**问题**：Spring Boot 默认用 JDK 序列化（二进制乱码，redis-cli 不可读）

**解决**：自定义序列化器

```java
@Bean
public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory cf) {
    RedisTemplate<String, Object> t = new RedisTemplate<>();
    t.setConnectionFactory(cf);
    // Key: String 序列化（UTF-8，可读）
    t.setKeySerializer(new StringRedisSerializer());
    // Value: JSON 序列化（调试友好）
    t.setValueSerializer(new GenericJackson2JsonRedisSerializer());
    t.afterPropertiesSet();
    return t;
}
```

**面试追问**：
- `GenericJackson2JsonRedisSerializer` vs `Jackson2JsonRedisSerializer`？→ Generic 版自动写入 `@class` 类型信息，反序列化时还原原始类型
- JSON vs 二进制序列化？→ JSON 可读但体积大；Protobuf/Hessian 体积小但不可读。缓存用 JSON，RPC 用二进制

### 2.2 Cache Aside Pattern

```
读流程：
  查 Redis → 命中 → 返回
            → miss → 查 DB → 写 Redis（带 TTL）→ 返回

写流程：
  先更新 DB → 再删除 Redis 缓存
```

**为什么先更新 DB 再删缓存？**
- 如果先删缓存再更新 DB：删缓存成功但 DB 更新失败 → 缓存 miss 从 DB 加载旧数据 → 不一致
- 先更新 DB 再删缓存：即使删缓存失败，TTL 过期后也会自动刷新（双保险）

### 2.3 Refresh Token 双向索引

```
正向索引：rbac:refresh_token:1 → "uuid-xxx"      （userId → token）
反向索引：rbac:refresh_token_lookup:uuid-xxx → 1  （token → userId）
```

**为什么需要反向索引？**
- 刷新时客户端只传 `refreshToken`，需要反查 `userId`
- 没有反向索引：遍历所有 key → O(n)
- 有反向索引：直接 GET → O(1)

**TTL 管理**：
- Redis key 的 TTL = JWT 配置的 `refresh-token-expire`（7 天）
- 过期自动删除，不需要定时清理
- 退出登录主动 DEL，立即失效

### 2.4 Redis Key 设计规范

```
rbac:perm:url_map         → 权限缓存（冒号分隔命名空间）
rbac:user_perms:1         → 用户 ID=1 的权限集合
rbac:refresh_token:1      → 用户 ID=1 的刷新令牌
rbac:refresh_token_lookup:uuid → 反向索引
```

**企业规范**：
- 用冒号 `:` 分隔命名空间（RedisInsight 等工具会自动分组展示）
- 前缀统一用项目名（`rbac:`），避免与其他项目冲突
- key 不要太长（<128 字节），避免浪费内存

### 2.5 缓存穿透/击穿/雪崩

| 问题 | 描述 | 解决方案 |
|------|------|---------|
| **穿透** | 查不存在的 key，每次都打 DB | 缓存空值（短 TTL）、布隆过滤器 |
| **击穿** | 热点 key 过期瞬间并发打 DB | 互斥锁重建、逻辑过期 |
| **雪崩** | 大量 key 同时过期 | TTL 加随机值、多级缓存 |

**本项目实现**：
- 防穿透：`UserPermissionService` 缓存空集合（TTL=5min，比正常 TTL 短）
- 防雪崩：权限缓存 30 分钟 TTL + 主动刷新（双保险）

---

## 三、代码路径

| 文件 | 说明 |
|------|------|
| `config/RedisConfig.java` | RedisTemplate 序列化配置（Key=String, Value=JSON） |
| `service/PermissionCacheService.java` | URL→权限缓存（Cache Aside + TTL 30min） |
| `service/UserPermissionService.java` | 用户权限缓存（防穿透 + 按 userId 清除） |
| `service/AuthService.java` | Refresh Token 双向索引（正向 + 反向 + TTL） |
| `application.yml` | Redis 连接配置（host/port/password/Lettuce 连接池） |

---

## 四、验证方法

### 4.1 查看 Redis 中的数据

```bash
# 查看所有 RBAC 相关 key
redis-cli -a passwrod KEYS "rbac:*"

# 查看权限缓存（JSON 格式，可读）
redis-cli -a passwrod GET "rbac:perm:url_map"

# 查看用户权限
redis-cli -a passwrod GET "rbac:user_perms:1"

# 查看 TTL（秒）
redis-cli -a passwrod TTL "rbac:perm:url_map"
```

### 4.2 运行测试

```bash
cd projects
mvn test -pl rbac-system
# Tests run: 105, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS
```

---

## 五、面试题

### Q1：RedisTemplate 和 StringRedisTemplate 有什么区别？
**答**：
- `RedisTemplate<K, V>`：泛型，需要配置序列化器
- `StringRedisTemplate`：继承 `RedisTemplate<String, String>`，Key 和 Value 都是 String
- StringRedisTemplate 内部使用 StringRedisSerializer，适合简单字符串操作
- 存对象时用 RedisTemplate + JSON 序列化

### Q2：缓存和数据库不一致怎么办？
**答**：Cache Aside Pattern
- 写：先更新 DB → 再删缓存
- 删缓存失败？→ TTL 过期自动刷新（兜底）
- 强一致需求？→ 延迟双删 / Canal 监听 binlog 异步删缓存
- 追问：延迟双删的延迟时间怎么定？→ 从节点延迟 + 读请求处理时间

### Q3：Redis 缓存穿透怎么解决？
**答**：
1. 缓存空值（TTL 缩短）→ 简单有效
2. 布隆过滤器 → 大流量场景
3. 接口参数校验 → 前置拦截
- 追问：布隆过滤器的误判率？→ 可配置，通常 < 1%，不会漏判

### Q4：Lettuce 和 Jedis 有什么区别？
**答**：
- Lettuce：Netty 非阻塞 IO，线程安全，一个连接多线程共享
- Jedis：阻塞 IO，每线程需独立连接，需连接池管理
- Spring Boot 默认用 Lettuce（性能好、支持集群/哨兵）

### Q5：为什么 Refresh Token 要存 Redis 而不是放 JWT 里？
**答**：
- JWT 签发后无法撤回 → 无法主动踢人下线
- Refresh Token 存 Redis → 删除 key 就失效 → 支持主动失效
- 面试加分：Token 黑名单（存 Redis，TTL=Token 剩余有效期）可实现 Access Token 主动失效

---

## 六、练习

1. 用 `redis-cli` 手动查看和修改缓存数据，观察应用行为变化
2. 在 `AuthService` 中添加 Token 黑名单功能（退出登录后 Access Token 立即失效）
3. 将 `UserPermissionService` 的 `keys()` 调用替换为 `SCAN`（生产环境安全）
4. 添加 Redis 健康检查端点（`/api/v1/health/redis`），返回连接状态和数据量
