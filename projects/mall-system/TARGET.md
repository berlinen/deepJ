# 项目二：B2C 电商平台 (mall-system) — 学习目标与计划

> **定位**：微服务架构综合实战。从单体到微服务拆分，完整运用 Spring Cloud Alibaba 全家桶，掌握真实业务场景下的分布式系统设计。
> **预计周期**：28 天（每日 4 小时）
> **前置要求**：完成 Java 基础、数据库设计、Spring Boot 核心学习。配合 `learning/microservices` 模块同步进行。

---

## 项目背景

实现一个标准的 B2C 电商平台，包含用户、商品、订单、支付等核心业务。初期可使用模块化单体架构开发，后续配合微服务学习拆分为 `mall-gateway`、`mall-user`、`mall-product`、`mall-order`、`mall-pay` 五个微服务，并通过 Nacos、Seata、Sentinel、RocketMQ 解决分布式环境下的各种问题。

## 总体目标

完成本项目后，你必须能做到：
- 熟练进行电商核心业务的表结构设计（商品 SPU/SKU、订单状态流转）
- 掌握 Spring Cloud Alibaba 组件的生产级使用配置
- 解决分布式事务（跨库下单扣库存）、分布式锁、分布式会话问题
- 使用 RocketMQ 处理延迟任务（超时未支付自动取消订单）
- 配置 API 网关进行统一鉴权与路由转发

---

## 模块一：数据库设计与单体搭建（第 1-5 天）

### 必须掌握
- **商品设计**：SPU（标准化产品单元）与 SKU（库存量单位）的区别与关联
- **订单设计**：主订单与子订单、订单状态机（待支付、已支付、已发货、已完成、已取消）
- **多模块 Maven 工程**：父 POM 管理依赖版本，公共模块（common）与业务模块分离

### 实战任务
```sql
-- 任务 1：核心表结构设计
-- 商品 SPU 表
CREATE TABLE pms_product (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL,
    category_id BIGINT NOT NULL,
    publish_status TINYINT DEFAULT 0 COMMENT '上架状态：0->下架；1->上架',
    price DECIMAL(10,2) NOT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 商品 SKU 表 (关联具体的库存和价格)
CREATE TABLE pms_sku (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    sku_code VARCHAR(64) UNIQUE NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    stock INT NOT NULL DEFAULT 0,
    lock_stock INT NOT NULL DEFAULT 0 COMMENT '锁定库存',
    sp_data JSON COMMENT '销售属性JSON，如颜色、尺码'
);

-- 订单表
CREATE TABLE oms_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_sn VARCHAR(64) UNIQUE NOT NULL COMMENT '订单编号',
    member_id BIGINT NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL,
    pay_amount DECIMAL(10,2) NOT NULL,
    status TINYINT NOT NULL DEFAULT 0 COMMENT '0->待付款；1->待发货；2->已发货；3->已完成；4->已关闭',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);
```

---

## 模块二：微服务拆分与网关鉴权（第 6-10 天）

### 必须掌握
- **服务注册与配置**：使用 Nacos 作为注册中心和配置中心（实现配置热更新）
- **服务间调用**：OpenFeign 声明式调用，配置超时与日志级别
- **API 网关**：Spring Cloud Gateway 路由配置，全局 Filter 鉴权拦截

### 实战任务
```java
// 任务：在 mall-gateway 实现统一鉴权，将解析后的 userId 传给下游服务
@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        // 排除白名单路径（如登录注册）
        if (isWhiteList(path)) {
            return chain.filter(exchange);
        }
        
        String token = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (StringUtils.isBlank(token) || !token.startsWith("Bearer ")) {
            return unauthorizedResponse(exchange);
        }
        
        try {
            // 解析 JWT 获取用户 ID
            Claims claims = JwtUtils.parse(token.substring(7));
            String userId = claims.getSubject();
            
            // 将 userId 放入请求头，传递给下游微服务
            ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .header("X-User-Id", userId)
                .build();
            return chain.filter(exchange.mutate().request(mutatedRequest).build());
        } catch (Exception e) {
            return unauthorizedResponse(exchange);
        }
    }
    
    @Override
    public int getOrder() {
        return 0; // 优先级最高
    }
}
```

---

## 模块三：分布式事务（第 11-15 天）

### 必须掌握
- **下单流程的事务挑战**：创建订单（mall-order）、扣减库存（mall-product）、扣减余额（mall-pay）跨越多个数据库，本地事务失效。
- **Seata AT 模式**：两阶段提交，理解 `undo_log` 原理，配置 `@GlobalTransactional`。
- **分布式锁**：使用 Redisson 解决超卖问题与并发库存锁定。

### 实战任务
```java
// 任务：实现下单逻辑的分布式事务
@Service
public class OrderServiceImpl implements OrderService {
    @Autowired
    private ProductFeignClient productClient;
    @Autowired
    private OrderMapper orderMapper;

    @GlobalTransactional(name = "create-order-tx", rollbackFor = Exception.class)
    @Override
    public OrderResponse createOrder(OrderRequest request) {
        // 1. 获取当前用户
        Long userId = SecurityContextUtil.getCurrentUserId();
        
        // 2. 远程调用商品服务：锁定库存（校验库存是否足够）
        // 如果库存不足，商品服务会抛出异常，Seata 会自动回滚
        Result<Boolean> lockResult = productClient.lockStock(request.getSkuId(), request.getQuantity());
        if (!lockResult.isSuccess()) {
            throw new BusinessException("库存锁定失败");
        }
        
        // 3. 生成订单号 (基于雪花算法)
        String orderSn = IdGenerator.generateOrderSn();
        
        // 4. 保存订单信息到本地数据库
        OmsOrder order = new OmsOrder();
        order.setOrderSn(orderSn);
        order.setMemberId(userId);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        // ... 设值其他属性
        orderMapper.insert(order);
        
        // 5. 模拟抛出异常，测试 Seata 是否能自动回滚商品服务的库存
        // int i = 1 / 0;
        
        return new OrderResponse(orderSn);
    }
}
```

---

## 模块四：消息队列与延迟任务（第 16-22 天）

### 必须掌握
- **削峰填谷**：在秒杀或大促场景下，将写请求放入消息队列异步处理。
- **可靠消息投递**：RocketMQ 发送端确认机制，消费端幂等性处理（Message ID + Redis）。
- **延迟消息**：用于实现 "订单超时 30 分钟未支付自动取消" 业务。

### 实战任务
```java
// 任务：订单创建成功后，发送 RocketMQ 延迟消息
@Component
public class OrderMessageSender {
    @Autowired
    private RocketMQTemplate rocketMQTemplate;

    public void sendOrderTimeoutMessage(String orderSn) {
        Message<String> message = MessageBuilder.withPayload(orderSn).build();
        // 级别 16 对应 30 分钟 (1s 5s 10s 30s 1m 2m 3m 4m 5m 6m 7m 8m 9m 10m 20m 30m 1h 2h)
        rocketMQTemplate.syncSend("ORDER_TIMEOUT_TOPIC", message, 3000, 16);
    }
}

// 任务：消费延迟消息，处理超时订单
@Slf4j
@Component
@RocketMQMessageListener(topic = "ORDER_TIMEOUT_TOPIC", consumerGroup = "order-timeout-group")
public class OrderTimeoutConsumer implements RocketMQListener<String> {
    @Autowired
    private OrderService orderService;
    
    @Override
    public void onMessage(String orderSn) {
        log.info("收到订单超时检查消息: {}", orderSn);
        // 检查订单支付状态，如果未支付，则执行取消订单、释放库存操作
        orderService.cancelOrderIfUnpaid(orderSn);
    }
}
```

---

## 模块五：Sentinel 限流与降级（第 23-28 天）

### 必须掌握
- **接口限流**：根据 QPS 限制下单接口访问频率。
- **服务熔断**：当下游服务（如推荐系统、积分系统）响应慢或报错比例过高时，快速失败，保护上游。
- **自定义降级逻辑**：使用 `blockHandler` 和 `fallback` 兜底响应。

### 实战任务
```java
// 任务：为获取商品详情接口添加限流保护与降级兜底
@RestController
@RequestMapping("/product")
public class ProductController {

    @GetMapping("/{id}")
    @SentinelResource(
        value = "getProductDetail",
        blockHandler = "handleBlock", // 触发限流时调用
        fallback = "handleFallback"   // 代码抛出异常时调用
    )
    public Result<ProductInfo> getDetail(@PathVariable Long id) {
        // 正常业务逻辑
        return Result.ok(productService.getDetail(id));
    }
    
    // 必须与原方法参数一致，并在最后加上 BlockException
    public Result<ProductInfo> handleBlock(Long id, BlockException ex) {
        return Result.fail(429, "当前访问人数过多，请稍后再试！");
    }
    
    public Result<ProductInfo> handleFallback(Long id, Throwable ex) {
        // 降级策略：可以返回一个空对象或者从本地缓存加载的旧数据
        return Result.fail(500, "服务暂时不可用，已触发降级方案");
    }
}
```

---

## 完成标准（自测 Checklist）

- [ ] 成功使用 Nacos 实现 5 个微服务的注册发现，并通过 Gateway 统一访问。
- [ ] 所有的内部服务间调用均通过 OpenFeign 完成。
- [ ] 测试跨服务下单接口：正常下单成功，库存正确扣减。
- [ ] 测试 Seata 分布式事务：在下单流程末尾抛出异常，观察微服务控制台，确认库存扣减已被自动回滚。
- [ ] 测试 RocketMQ 延迟消息：下达一个订单，不支付，等待 30 分钟后，查看订单状态是否变更为已取消，锁定库存是否释放。
- [ ] 在 Sentinel 控制台配置 QPS 限流规则为 1，快速刷新接口，验证是否返回自定义的 Block 提示。

---

## 预期产出文件

```
projects/mall-system/
├── pom.xml (父级，管理 Spring Cloud Alibaba 版本)
├── mall-common/            # 公共依赖、异常处理、Result 封装、工具类
├── mall-gateway/           # 端口 9000，路由配置、全局鉴权 Filter
├── mall-user/              # 端口 8001，用户注册、登录、地址管理
├── mall-product/           # 端口 8002，商品分类、SPU/SKU 管理、库存管理
├── mall-order/             # 端口 8003，购物车、订单创建、延迟消息生产
└── mall-pay/               # 端口 8004，模拟支付、支付回调、支付状态变更
```
