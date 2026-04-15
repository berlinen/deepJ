# 阶段八：微服务架构 — 学习目标与计划

> **定位**：微服务是大厂系统的主流架构。Spring Cloud Alibaba + Kafka + Seata 是国内大厂标配技术栈，不懂就是职场天花板。
> **预计周期**：4 周（每日 4 小时）
> **对应项目**：projects/mall-system（拆分为多个微服务）

---

## 总体目标

完成本阶段后，你必须能做到：
- 独立完成单体应用到微服务的拆分，合理划定服务边界
- 用 Nacos 实现服务注册发现与配置中心
- 用 Sentinel 实现熔断降级、限流保护
- 用 Seata 实现分布式事务（AT 模式）
- 用 Kafka/RocketMQ 实现异步解耦、削峰填谷
- 通过大厂微服务专项面试（CAP/分布式事务/消息队列方向）

---

## 模块一：微服务拆分与 Spring Cloud Alibaba（第 1-5 天）

### 必须掌握
- **微服务拆分原则**：
  - 按业务领域拆分（DDD 限界上下文）
  - 服务粒度：高内聚、低耦合，单一职责
  - 拆分反模式：过度拆分（纳米服务）、数据耦合（跨服务直连数据库）
- **Spring Cloud Alibaba 组件栈**：
  - Nacos：注册中心 + 配置中心
  - Sentinel：熔断限流
  - Seata：分布式事务
  - RocketMQ：消息队列
  - Dubbo：RPC 通信（可选，HTTP/REST 更通用）
- **服务间通信**：
  - OpenFeign：声明式 HTTP 客户端，`@FeignClient`
  - Ribbon/LoadBalancer：客户端负载均衡（轮询/随机/权重）
  - Feign 超时配置：connectTimeout、readTimeout
- **API 网关**：Spring Cloud Gateway
  - 路由断言（Predicate）：Path、Method、Header
  - 过滤器（Filter）：全局认证、限流、日志
  - `@GatewayFilter` vs `GlobalFilter`

### 实战任务
```java
// 任务 1：将 mall-system 拆分为以下微服务
// mall-gateway      —— API 网关（端口 9000）
// mall-user         —— 用户服务（端口 8001）
// mall-product      —— 商品服务（端口 8002）
// mall-order        —— 订单服务（端口 8003）
// mall-pay          —— 支付服务（端口 8004）
// 每个服务有独立的数据库（数据库级别的物理隔离）

// 任务 2：OpenFeign 跨服务调用
// 订单服务调用商品服务查询库存：
@FeignClient(name = "mall-product", fallback = ProductFeignFallback.class)
public interface ProductFeignClient {
    @GetMapping("/api/products/{id}/stock")
    Result<Integer> getStock(@PathVariable Long id);
}

// 任务 3：Gateway 统一鉴权
// GlobalFilter 拦截所有请求
// 解析 JWT Token，校验有效性
// 无效 Token 直接返回 401，不转发到下游
// 将用户 ID 注入到请求头（X-User-Id）供下游服务使用
```

### 面试题
1. 微服务和单体架构的区别？什么情况下应该拆分微服务？
2. 服务注册与发现的原理是什么？Nacos 和 Eureka 的区别？
3. OpenFeign 如何实现负载均衡？底层原理是什么？
4. API 网关在微服务架构中的作用是什么？
5. 如何处理微服务中的跨域问题？

---

## 模块二：Nacos 配置中心与注册中心（第 6-8 天）

### 必须掌握
- **Nacos 注册中心**：
  - 服务注册：启动时自动向 Nacos 注册实例信息（IP、Port、权重、健康状态）
  - 服务发现：客户端从 Nacos 拉取服务列表并缓存（pull + push 双模式）
  - 健康检查：心跳机制（默认 5s），超时摘除实例（15s 警告，30s 删除）
  - 临时实例 vs 持久实例：临时实例（AP 模式），持久实例（CP 模式）
- **Nacos 配置中心**：
  - `DataId`、`Group`、`Namespace` 三级结构
  - 配置动态刷新：`@RefreshScope` + `@Value`，或 `@NacosValue(autoRefreshed=true)`
  - 配置灰度发布：不同 Namespace 隔离 dev/test/prod 环境
  - 配置共享：多服务共享 `shared-configs`
- **Nacos 集群部署**：3 节点集群，MySQL 持久化，Nginx 负载均衡

### 实战任务
```yaml
# 任务 1：Nacos 配置中心实战
# 将 mall-order 的数据库配置迁移到 Nacos
# bootstrap.yml 中配置 Nacos 地址和 DataId
spring:
  cloud:
    nacos:
      config:
        server-addr: 127.0.0.1:8848
        file-extension: yaml
        namespace: dev
        shared-configs:
          - data-id: common.yaml
            group: DEFAULT_GROUP
            refresh: true

# 任务 2：配置热更新验证
# 修改 Nacos 中 mall-order 的配置
# 在不重启服务的情况下，验证配置是否生效
# 实现：动态修改 Redis TTL、线程池大小等参数
```

### 面试题
1. Nacos 和 Zookeeper 作为注册中心的区别？CAP 理论如何体现？
2. Nacos 的配置动态刷新原理是什么？`@RefreshScope` 如何工作？
3. 如何实现不同环境（dev/test/prod）的配置隔离？
4. Nacos 集群如何保证高可用？

---

## 模块三：Sentinel 熔断限流（第 9-11 天）

### 必须掌握
- **限流算法**：
  - 固定窗口：QPS 统计，简单但存在突刺
  - 滑动窗口：更平滑，Sentinel 默认使用
  - 令牌桶：平滑突发流量（Guava RateLimiter）
  - 漏桶：严格限速，不允许突发
- **Sentinel 核心概念**：
  - 资源（Resource）：被保护的代码块（方法、URL）
  - 规则（Rule）：流控规则、熔断规则、系统规则
  - 流控模式：直接、关联、链路
  - 流控效果：快速失败、Warm Up（预热）、排队等待
- **熔断降级**：
  - 慢调用比例：响应时间超阈值
  - 异常比例：异常占比超阈值
  - 异常数：异常数量超阈值
  - 熔断状态机：CLOSED → OPEN → HALF_OPEN → CLOSED
- **`@SentinelResource`**：`blockHandler`（限流处理）、`fallback`（降级处理）

### 实战任务
```java
// 任务 1：商品服务接口限流
@SentinelResource(
    value = "getProductDetail",
    blockHandler = "handleBlockException",
    fallback = "handleFallback"
)
@GetMapping("/products/{id}")
public Result<ProductVO> getProduct(@PathVariable Long id) {
    return productService.getById(id);
}

public Result<ProductVO> handleBlockException(Long id, BlockException e) {
    return Result.fail(429, "访问过于频繁，请稍后再试");
}

public Result<ProductVO> handleFallback(Long id, Throwable t) {
    // 返回缓存数据或默认值
    return Result.ok(productCache.get(id));
}

// 任务 2：Sentinel Dashboard 配置持久化到 Nacos
// 默认规则在重启后丢失，需要持久化
// 实现：Sentinel 规则从 Nacos 读取，Nacos 变更后实时推送

// 任务 3：服务熔断演练
// 模拟支付服务 90% 请求超时
// 订单服务调用支付服务触发熔断
// 验证熔断状态机切换过程（CLOSED→OPEN→HALF_OPEN→CLOSED）
```

### 面试题
1. 熔断器的三种状态是什么？状态之间如何切换？
2. 限流和熔断的区别？各自解决什么问题？
3. Hystrix 和 Sentinel 的区别？为什么选择 Sentinel？
4. 如何实现服务降级？降级策略有哪些？

---

## 模块四：消息队列 RocketMQ/Kafka（第 12-17 天）

### 必须掌握
- **消息队列使用场景**：异步解耦、削峰填谷、分布式事务（最终一致性）
- **RocketMQ 核心概念**：
  - Topic / Tag / Queue（Message Queue）
  - Producer Group / Consumer Group
  - 消费模式：推模式（Push）vs 拉模式（Pull）
  - 消费位点（Offset）管理
  - 死信队列（Dead Letter Queue）：消费失败 3 次后进入
- **Kafka 核心概念**：
  - Topic / Partition（分区）/ Replica（副本）
  - Producer：消息发送确认（acks=0/1/all）
  - Consumer Group：同一 Group 内并发消费，不同 Group 独立消费
  - Offset 管理：自动提交 vs 手动提交
  - 顺序消息：同一 Partition 内有序
- **消息可靠性三要素**：
  - 生产者确认（Producer Confirm）
  - Broker 持久化（fsync/刷盘策略）
  - 消费者确认（Consumer Ack）
- **消息幂等性**：唯一 Message ID + Redis 去重
- **消息积压处理**：扩消费者、临时扩 Partition、跳过非关键消息

### 实战任务
```java
// 任务 1：RocketMQ 实现订单超时关闭（延迟消息）
// 下单时发送延迟消息（30分钟后消费）
// 消费时检查订单状态，若未支付则关闭订单

@Component
public class OrderTimeoutProducer {
    @Autowired
    private RocketMQTemplate rocketMQTemplate;

    public void sendDelayMessage(Long orderId) {
        Message<Long> msg = MessageBuilder.withPayload(orderId).build();
        // RocketMQ 延迟级别：1s 5s 10s 30s 1m 2m 3m 4m 5m 6m 7m 8m 9m 10m 20m 30m 1h 2h
        rocketMQTemplate.syncSend("order-timeout-topic", msg, 3000, 16); // 16 = 30min
    }
}

@Component
@RocketMQMessageListener(topic = "order-timeout-topic", consumerGroup = "order-timeout-consumer")
public class OrderTimeoutConsumer implements RocketMQListener<Long> {
    @Override
    public void onMessage(Long orderId) {
        orderService.closeIfUnpaid(orderId);
    }
}

// 任务 2：Kafka 实现用户行为日志收集
// 每次用户浏览商品/下单/支付，发送埋点事件到 Kafka
// 消费者将事件写入 Elasticsearch（用于数据分析）
// 要求：Producer 手动提交（保证可靠），Consumer 手动提交（防止数据丢失）

// 任务 3：消息幂等性处理
// 消费者处理前，先检查 Redis 中是否存在该 Message ID
// 若存在则跳过（已处理），若不存在则处理并记录到 Redis（TTL 24h）
```

### 面试题
1. RocketMQ 和 Kafka 的区别？各自适合什么场景？
2. 如何保证消息不丢失？
3. 如何保证消息幂等性？
4. 消息积压了如何处理？
5. 如何实现延迟消息？RocketMQ 的延迟级别有哪些？

---

## 模块五：分布式事务 Seata（第 18-21 天）

### 必须掌握
- **分布式事务问题**：跨服务、跨数据库的操作无法用本地事务保证一致性
- **CAP 理论**：
  - C（一致性）：所有节点数据一致
  - A（可用性）：系统正常响应
  - P（分区容错性）：网络分区时仍可用
  - CA（放弃 P）：单机系统；AP（放弃 C）：微服务常选；CP（放弃 A）：强一致场景
- **BASE 理论**：Basically Available、Soft State、Eventually Consistent
- **Seata 四种模式**：
  - **AT 模式**（最常用）：两阶段提交，自动生成回滚 SQL（undo_log）
    - 一阶段：执行业务 SQL + 记录 undo_log
    - 二阶段提交：删除 undo_log
    - 二阶段回滚：执行 undo_log 中的逆向 SQL
  - **TCC 模式**：Try-Confirm-Cancel，代码侵入性强，需手动实现回滚
  - **Saga 模式**：长事务，正向服务 + 补偿服务
  - **XA 模式**：数据库级 XA 协议，强一致，性能差
- **@GlobalTransactional**：标注在事务发起方，所有下游服务自动参与全局事务

### 实战任务
```java
// 任务 1：下单扣库存分布式事务（AT 模式）
// 业务流程：订单服务创建订单 → 商品服务扣库存 → 积分服务加积分
// 任意步骤失败 → 全局回滚

@Service
public class OrderService {
    @Autowired
    private ProductFeignClient productClient;
    @Autowired
    private PointFeignClient pointClient;

    @GlobalTransactional(timeoutMills = 300000, name = "create-order-tx")
    public void createOrder(OrderRequest req) {
        // 1. 创建订单
        orderMapper.insert(buildOrder(req));
        // 2. 调用商品服务扣库存（通过 Feign，自动传播 XID）
        productClient.deductStock(req.getProductId(), req.getQuantity());
        // 3. 调用积分服务加积分
        pointClient.addPoints(req.getUserId(), req.getPoints());
        // 任意步骤抛异常 → Seata 自动回滚所有参与者
    }
}

// 任务 2：TCC 模式实现（了解原理）
// Try：预留资源（冻结库存）
// Confirm：真正扣减库存
// Cancel：释放预留资源（解冻库存）
// 解决 AT 模式的数据锁定时间过长问题

// 任务 3：分布式事务测试
// 模拟积分服务超时/抛异常
// 验证 AT 模式回滚：订单被删除、库存被恢复
// 用 Seata 控制台查看全局事务状态和 undo_log
```

### 面试题
1. 分布式事务有哪些解决方案？各自的优缺点？
2. Seata AT 模式的实现原理是什么？undo_log 是什么？
3. TCC 和 AT 的区别？什么场景用 TCC？
4. 如果 Seata 服务（TC）宕机了怎么办？
5. 最终一致性如何实现？消息队列方案（可靠消息最终一致性）是什么？

---

## 完成标准（自测 Checklist）

- [ ] 完成 mall-system 微服务拆分（5 个独立服务 + 1 个网关）
- [ ] Nacos 注册中心可正常运行，服务互相发现
- [ ] 配置中心动态刷新验证通过
- [ ] Sentinel 限流规则生效，Dashboard 可查看实时数据
- [ ] 下单超时关闭（RocketMQ 延迟消息）功能完整运行
- [ ] Seata AT 模式分布式事务，回滚场景验证通过
- [ ] 能不看资料回答本阶段所有面试题

---

## 预期产出文件

```
projects/mall-system/
├── mall-gateway/
│   └── src/main/java/mall/gateway/
│       ├── config/GatewayConfig.java
│       └── filter/AuthGlobalFilter.java
├── mall-order/
│   └── src/main/java/mall/order/
│       ├── service/OrderService.java   (@GlobalTransactional)
│       ├── mq/OrderTimeoutProducer.java
│       └── mq/OrderTimeoutConsumer.java
├── mall-product/
│   └── src/main/java/mall/product/
│       └── service/StockService.java   (分布式事务参与者)
└── docs/
    ├── architecture.md   (服务架构图)
    └── seata-at-flow.md  (AT模式时序图)
```
