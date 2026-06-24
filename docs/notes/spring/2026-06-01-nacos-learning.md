# Nacos：注册中心 + 配置中心

> **定位**：Spring Cloud Alibaba 的核心组件，一个服务搞定「服务注册发现」+「动态配置管理」，替代 Eureka + Spring Cloud Config。
> **版本**：Nacos 2.x（gRPC 长连接，性能提升 10 倍）

---

## 一、为什么需要 Nacos

### 单体 vs 微服务

| 问题 | 单体 | 微服务 |
|------|------|--------|
| 服务地址 | 写死配置文件 | 实例动态上下线，IP 经常变 |
| 配置修改 | 改 yml 重启 | 几十上百个服务，不可能挨个重启 |
| 健康检查 | 不需要 | 某个实例挂了要自动摘除 |

### Nacos = Eureka + Config + Bus

| 能力 | Eureka | Spring Cloud Config | Nacos |
|------|--------|---------------------|-------|
| 注册发现 | ✅ | ❌ | ✅ |
| 配置管理 | ❌ | ✅ | ✅ |
| 动态刷新 | ❌ | 需要 Bus + MQ | ✅ 原生 |
| CAP 模型 | AP（仅临时） | 无 | AP/CP 可切换 |

---

## 二、注册中心

### 核心流程

```
服务提供者                          Nacos Server                        服务消费者
    │                                  │                                  │
    ├── 注册(服务名+IP+端口) ─────────→│                                  │
    │                                  │←─ 拉取服务列表(定时30s) ─────────┤
    │                                  │── 推送变更(实例上下线) ──────────→│
    ├── 心跳(5s) ─────────────────────→│                                  │
    │                                  │── 15s无心跳标记不健康 ──────────→│
    │                                  │── 30s无心跳删除实例 ────────────→│
```

### 临时实例 vs 持久实例

| | 临时实例（默认） | 持久实例 |
|---|---|---|
| CAP | AP 模式（Distro 协议） | CP 模式（Raft 协议） |
| 心跳 | 客户端主动发（5s） | 服务端主动探测 |
| 宕机处理 | 标记不健康→摘除 | 保留但标记不健康 |
| 适用场景 | 微服务（大部分场景） | 数据库/中间件 |
| 配置 | `ephemeral=true`（默认） | `ephemeral=false` |

### 服务注册（Spring Cloud 侧）

```yaml
# application.yml
spring:
  application:
    name: mall-order          # 服务名（注册到 Nacos 的名字）
  cloud:
    nacos:
      discovery:
        server-addr: 127.0.0.1:8848
        namespace: dev        # 环境隔离（Namespace）
        group: DEFAULT_GROUP  # 分组（可选）
        cluster-name: hangzhou # 集群（同集群优先调用）
        metadata:
          version: v1         # 元数据（灰度发布用）
```

### 服务发现（消费者侧）

```java
// 方式1：@LoadBalanced RestTemplate
@Bean
@LoadBalanced
public RestTemplate restTemplate() {
    return new RestTemplate();
}

// 调用：服务名代替 IP
restTemplate.getForObject("http://mall-product/api/products/1", ProductVO.class);

// 方式2：OpenFeign（推荐）
@FeignClient(name = "mall-product", fallback = ProductFallback.class)
public interface ProductFeignClient {
    @GetMapping("/api/products/{id}")
    Result<ProductVO> getProduct(@PathVariable Long id);
}
```

### 负载均衡策略

| 策略 | 说明 | 配置 |
|------|------|------|
| 轮询（默认） | 依次分配 | Ribbon 默认 |
| 随机 | 随机选一个 | `NFLoadBalancerRuleClassName=com.netflix.loadbalancer.RandomRule` |
| 权重 | Nacos 实例权重 | Nacos 控制台设置 |
| 同集群优先 | 优先调用同 cluster-name 的实例 | `NacosRule` |

---

## 三、配置中心

### 核心概念

```
Namespace（命名空间）    ── 环境隔离：dev / test / prod
  └── Group（分组）       ── 项目分组：DEFAULT_GROUP / ORDER_GROUP
       └── DataId（配置集）── 具体配置文件：mall-order.yaml
```

### DataId 命名规则

```
${spring.application.name}-${spring.profiles.active}.${file-extension}

示例：
  mall-order.yaml              # 默认 profile
  mall-order-dev.yaml          # dev 环境
  mall-order-dev.yaml          # 推荐写法
```

### 配置读取（Spring Cloud 侧）

```yaml
# bootstrap.yml（必须用 bootstrap，不能用 application）
spring:
  application:
    name: mall-order
  cloud:
    nacos:
      config:
        server-addr: 127.0.0.1:8848
        file-extension: yaml
        namespace: dev-namespace-id     # Namespace ID（不是名字）
        group: DEFAULT_GROUP
        # 共享配置（多个服务共用）
        shared-configs:
          - data-id: common-redis.yaml
            group: DEFAULT_GROUP
            refresh: true               # 支持动态刷新
          - data-id: common-mybatis.yaml
            group: DEFAULT_GROUP
            refresh: true
        # 扩展配置（优先级从低到高）
        extension-configs:
          - data-id: order-extra.yaml
            refresh: true
```

### 配置优先级

```
高 ← Nacos 配置 > 本地 application.yml > 本地 bootstrap.yml ← 低

同 DataId：extension-configs[2] > extension-configs[1] > extension-configs[0]
同服务：  服务专属配置 > shared-configs > extension-configs
```

### 动态刷新

```java
// 方式1：@RefreshScope + @Value（推荐，Spring Cloud 原生）
@RefreshScope
@RestController
public class OrderController {
    @Value("${order.timeout-minutes:30}")
    private int timeoutMinutes;
    
    @GetMapping("/config")
    public Map<String, Object> getConfig() {
        return Map.of("timeoutMinutes", timeoutMinutes);
    }
}

// 方式2：@NacosValue(autoRefreshed = true)（Nacos 原生，不推荐混用）
@NacosValue(value = "${order.timeout-minutes:30}", autoRefreshed = true)
private int timeoutMinutes;
```

### 配置热更新原理

```
Nacos 控制台修改配置
    ↓
Nacos Server 推送变更事件（gRPC 长连接）
    ↓
Spring Cloud Nacos Config 监听器收到事件
    ↓
拉取最新配置 → 刷新 @RefreshScope Bean
    ↓
@Value 值更新（下次调用时生效）
```

---

## 四、Nacos 架构

### 核心组件

```
                    ┌──────────────────────┐
                    │   Nacos Server 集群    │
                    │                      │
客户端 ──gRPC──→   │  Naming Service        │  注册发现
                    │  (Distro AP / Raft CP) │
                    │                      │
客户端 ──gRPC──→   │  Config Service        │  配置管理
                    │  (Raft CP)            │
                    │                      │
                    │  MySQL (持久化)        │  配置存储
                    └──────────────────────┘
```

### 2.x 的改进（gRPC）

| | 1.x | 2.x |
|---|---|---|
| 通信 | HTTP 短连接 | gRPC 长连接 |
| 推送 | 客户端轮询（pull） | 服务端推送（push） |
| 性能 | QPS ~1000 | QPS ~10000 |
| 心跳 | 5s/次 HTTP | 长连接保活 |

---

## 五、部署

### 单机（开发用）

```bash
# Docker
docker run -d --name nacos \
  -e MODE=standalone \
  -p 8848:8848 \
  -p 9848:9848 \
  nacos/nacos-server:v2.3.0

# 访问控制台
# http://localhost:8848/nacos
# 账号：nacos / nacos
```

### 集群（生产用，3 节点）

```yaml
# docker-compose.yml
version: '3.8'
services:
  nacos1:
    image: nacos/nacos-server:v2.3.0
    environment:
      - MODE=cluster
      - NACOS_SERVERS=nacos1:8848,nacos2:8848,nacos3:8848
      - SPRING_DATASOURCE_PLATFORM=mysql
      - MYSQL_SERVICE_HOST=mysql
      - MYSQL_SERVICE_DB_NAME=nacos
    ports:
      - "8848:8848"

  nacos2: # 同上，改端口映射
  nacos3: # 同上，改端口映射
```

### 持久化到 MySQL

```sql
-- Nacos 需要初始化数据库表
-- 官方 SQL：https://github.com/alibaba/nacos/blob/develop/distribution/conf/mysql-schema.sql
-- 核心表：
--   config_info       配置信息
--   config_info_tag   标签配置
--   users             用户
--   roles             角色
--   permissions       权限
```

---

## 六、面试高频题

### Q1：Nacos 和 Eureka 的区别？

| | Nacos | Eureka |
|---|---|---|
| 协议 | gRPC（2.x）/ HTTP（1.x） | HTTP |
| CAP | AP + CP 可切换 | 仅 AP |
| 配置中心 | ✅ 内置 | ❌ 无 |
| 动态刷新 | ✅ 原生 | ❌ |
| 维护状态 | 活跃 | 已停止维护 |

### Q2：Nacos 如何保证高可用？

- **集群部署**：至少 3 节点，任意 1 个挂掉不影响服务
- **数据一致性**：Raft 协议（CP）或 Distro 协议（AP）
- **客户端容灾**：本地缓存服务列表，Nacos 全挂也能用缓存调用

### Q3：@RefreshScope 原理？

1. Bean 加 `@RefreshScope` → 创建代理对象
2. 配置变更 → 清除代理缓存
3. 下次调用 → 重新从容器获取 Bean（重新注入 `@Value`）
4. 注意：`final` 字段不会刷新；构造器注入的值不会刷新

### Q4：Namespace ID 是名字还是 ID？

是 **ID**（UUID 格式），不是 Namespace 的显示名称。在 Nacos 控制台创建 Namespace 时自动生成，复制 ID 填入 `spring.cloud.nacos.config.namespace`。

### Q5：服务启动时 Nacos 不可用怎么办？

- 注册：启动失败（默认行为），可配 `spring.cloud.nacos.discovery.fail-fast=false` 降级启动
- 配置：可配 `spring.cloud.nacos.config.fail-fast=false`，使用本地配置降级启动

---

## 七、常见坑

| 问题 | 原因 | 解决 |
|------|------|------|
| 服务注册了但找不到 | Namespace 不匹配 | 确认两边 namespace ID 一致 |
| 配置不生效 | 用了 `application.yml` 而不是 `bootstrap.yml` | Nacos config 必须用 bootstrap |
| @Value 不刷新 | 没加 @RefreshScope | 加 @RefreshScope 在类上 |
| 心跳超时 | 防火墙阻断 9848 端口 | 开放 8848 + 9848（gRPC 端口） |
| 多环境配置混乱 | 没规划 Namespace | 规划：dev/test/prod 各一个 Namespace |
