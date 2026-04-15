# 项目三：高并发秒杀系统 (sec-kill) — 学习目标与计划

> **定位**：高并发架构实战。掌握解决“三高”（高并发、高性能、高可用）问题的核心套路：缓存、异步、限流、分布式锁。
> **预计周期**：14 天（每日 4 小时）
> **前置要求**：掌握 Redis 高级特性、RocketMQ、JUC 并发编程基础。

---

## 项目背景

秒杀活动（如双十一抢购、茅台抢购）具有明显的特征：读多写少、流量瞬时爆发。传统的数据库扣库存方式会瞬间击垮数据库（缓存击穿、数据库锁竞争）。本项目致力于解决瞬时几万 QPS 流量下的系统架构设计，保证系统不挂、商品不超卖。

## 总体目标

完成本项目后，你必须能做到：
- 解决超卖问题（Redis Lua 脚本、数据库乐观锁）
- 实现页面静态化与 CDN 缓存原理
- 掌握 Redis 预扣库存与 RocketMQ 异步下单机制
- 使用 Redisson 解决分布式环境下的并发锁问题
- 实现用户防刷限流与请求隐藏（动态秒杀地址）

---

## 模块一：秒杀系统基础与防超卖设计（第 1-4 天）

### 必须掌握
- **超卖问题剖析**：并发情况下 `查询库存 -> 扣减库存` 非原子操作导致的库存变为负数问题。
- **数据库乐观锁**：利用 `version` 字段或 `stock > 0` 条件解决数据库并发更新问题。
- **Redis Lua 脚本**：Redis 单线程执行 Lua 脚本保证多条命令执行的原子性。
- **秒杀接口隐藏**：防止脚本恶意刷接口，请求秒杀前必须先获取动态生成的秒杀 Path。

### 实战任务
```sql
-- 任务 1：秒杀商品表结构
CREATE TABLE seckill_goods (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    goods_id BIGINT NOT NULL COMMENT '关联普通商品ID',
    seckill_price DECIMAL(10,2) NOT NULL,
    stock_count INT NOT NULL COMMENT '秒杀库存数量',
    start_time DATETIME NOT NULL,
    end_time DATETIME NOT NULL,
    version INT DEFAULT 0 COMMENT '乐观锁版本号'
);
```

```java
// 任务 2：使用 Redis Lua 脚本原子预扣减库存
@Component
public class RedisScriptConfig {
    @Bean
    public DefaultRedisScript<Long> seckillScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        // KEYS[1] = 商品库存 Key, KEYS[2] = 用户购买记录集合 Key
        // ARGV[1] = 扣减数量, ARGV[2] = 用户ID
        script.setScriptText(
            "if (redis.call('sismember', KEYS[2], ARGV[2]) == 1) then " +
            "   return 2; " + // 重复购买
            "end; " +
            "local stock = tonumber(redis.call('get', KEYS[1])); " +
            "if (stock == nil or stock < tonumber(ARGV[1])) then " +
            "   return 1; " + // 库存不足
            "end; " +
            "redis.call('decrby', KEYS[1], ARGV[1]); " +
            "redis.call('sadd', KEYS[2], ARGV[2]); " +
            "return 0;"       // 成功
        );
        script.setResultType(Long.class);
        return script;
    }
}
```

---

## 模块二：Redis 缓存与页面静态化（第 5-8 天）

### 必须掌握
- **动静分离**：HTML/JS/CSS 静态文件部署到 Nginx 或 CDN，只通过 Ajax 请求动态数据。
- **多级缓存架构**：Nginx 缓存 -> 本地缓存（Caffeine） -> Redis 缓存 -> 数据库。
- **缓存三大问题**：缓存穿透（布隆过滤器或缓存空值）、缓存击穿（分布式锁）、缓存雪崩（随机过期时间、高可用 Redis）。

### 实战任务
```java
// 任务：解决获取秒杀商品详情时的缓存击穿问题
@Service
public class SeckillGoodsService {
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    @Autowired
    private RedissonClient redissonClient;
    @Autowired
    private GoodsMapper goodsMapper;

    public SeckillGoods getGoodsDetail(Long goodsId) {
        String cacheKey = "seckill:goods:" + goodsId;
        // 1. 查询缓存
        SeckillGoods goods = (SeckillGoods) redisTemplate.opsForValue().get(cacheKey);
        if (goods != null) {
            return goods; // 空对象也直接返回，解决缓存穿透
        }

        // 2. 缓存中没有，获取分布式锁，防止并发打垮数据库 (解决缓存击穿)
        String lockKey = "lock:goods:" + goodsId;
        RLock lock = redissonClient.getLock(lockKey);
        try {
            // 尝试加锁，最多等待3秒，上锁以后10秒自动解锁
            if (lock.tryLock(3, 10, TimeUnit.SECONDS)) {
                // 再次查询缓存 (双重检查锁)
                goods = (SeckillGoods) redisTemplate.opsForValue().get(cacheKey);
                if (goods != null) return goods;

                // 查询数据库
                goods = goodsMapper.selectById(goodsId);
                // 写入缓存，加上随机过期时间，防止缓存雪崩
                if (goods != null) {
                    long expire = 3600 + new Random().nextInt(600);
                    redisTemplate.opsForValue().set(cacheKey, goods, expire, TimeUnit.SECONDS);
                } else {
                    // 缓存空对象，解决缓存穿透，过期时间设置短一点
                    redisTemplate.opsForValue().set(cacheKey, new SeckillGoods(), 60, TimeUnit.SECONDS);
                }
            }
        } catch (InterruptedException e) {
            log.error("获取分布式锁异常", e);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
        return goods;
    }
}
```

---

## 模块三：RocketMQ 异步排队下单（第 9-11 天）

### 必须掌握
- **异步削峰机制**：在秒杀接口中，仅在 Redis 中完成预扣减，成功后发送消息到 MQ 即返回 "排队中"，前端轮询下单结果。
- **消费端真实下单**：MQ 消费者以平稳的速率拉取消息，在数据库中执行真实的扣减库存、创建订单操作。

### 实战任务
```java
// 任务 1：秒杀请求处理（仅操作 Redis + 发送 MQ，极速返回）
@PostMapping("/{path}/doSeckill")
public Result<String> doSeckill(@PathVariable String path, Long goodsId) {
    Long userId = SecurityContextUtil.getCurrentUserId();
    
    // 1. 验证动态 path 是否有效...
    
    // 2. 内存标记位优化：本地缓存标记该商品是否售罄，若售罄直接返回，不走 Redis
    if (LocalCache.isSoldOut(goodsId)) {
        return Result.fail("商品已售罄");
    }

    // 3. 执行 Lua 脚本预扣库存
    Long result = redisTemplate.execute(seckillScript, 
        Arrays.asList("seckill:stock:" + goodsId, "seckill:users:" + goodsId), 
        1, userId);
        
    if (result == 1) {
        LocalCache.setSoldOut(goodsId); // 设置本地售罄标记
        return Result.fail("商品已售罄");
    } else if (result == 2) {
        return Result.fail("您已经购买过该商品了");
    }

    // 4. 预扣成功，发送 MQ 消息异步处理订单
    SeckillMessage message = new SeckillMessage(userId, goodsId);
    rocketMQTemplate.convertAndSend("SECKILL_ORDER_TOPIC", message);

    return Result.ok("排队中...");
}

// 任务 2：消费者处理数据库落盘
@Component
@RocketMQMessageListener(topic = "SECKILL_ORDER_TOPIC", consumerGroup = "seckill-group")
public class SeckillOrderConsumer implements RocketMQListener<SeckillMessage> {
    
    @Override
    public void onMessage(SeckillMessage message) {
        // 1. 数据库通过 update goods set stock = stock - 1 where id = ? and stock > 0 扣减库存
        // 2. 插入订单记录，捕获 DuplicateKeyException 防止同一用户发送多条消息
    }
}
```

---

## 模块四：防刷与 Sentinel 限流（第 12-14 天）

### 必须掌握
- **Sentinel 规则网关层配置**：限制单 IP、单用户的访问频率。
- **算术验证码与风控**：秒杀前强制要求输入验证码，削峰并防止脚本。
- **系统压测**：使用 JMeter 进行高并发压测，观察系统吞吐量和瓶颈。

### 实战任务
```java
// 任务：自定义防刷限流注解 @AccessLimit
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface AccessLimit {
    int seconds(); // 时间窗口 (秒)
    int maxCount(); // 最大访问次数
    boolean needLogin() default true; // 是否需要登录
}

// 通过拦截器实现该注解逻辑
@Component
public class AccessLimitInterceptor implements HandlerInterceptor {
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (handler instanceof HandlerMethod) {
            HandlerMethod hm = (HandlerMethod) handler;
            AccessLimit limit = hm.getMethodAnnotation(AccessLimit.class);
            if (limit == null) return true;

            // 获取用户信息和 IP
            String ip = IpUtil.getIpAddr(request);
            String uri = request.getRequestURI();
            String key = "access:limit:" + uri + ":" + ip;
            
            // 使用 Redis 记录访问次数
            Integer count = (Integer) redisTemplate.opsForValue().get(key);
            if (count == null) {
                redisTemplate.opsForValue().set(key, 1, limit.seconds(), TimeUnit.SECONDS);
            } else if (count < limit.maxCount()) {
                redisTemplate.opsForValue().increment(key);
            } else {
                throw new BusinessException("访问过于频繁，请稍后再试");
            }
        }
        return true;
    }
}
```

---

## 完成标准（自测 Checklist）

- [ ] 完成 Jmeter 压测：10000 线程并发请求 100 个库存，无一超卖。
- [ ] 验证 Lua 脚本原子性，同一用户发送 100 个并发请求，只能秒杀成功一次。
- [ ] 观察日志：秒杀请求在 50ms 内响应“排队中”，异步消费端在后台平稳消费。
- [ ] 缓存穿透、击穿、雪崩问题的防范代码均已实装并能解释其原理。
- [ ] 能清楚解释为什么要有本地缓存标记（内存标记）优化 Redis 访问。

---

## 预期产出文件

```
projects/sec-kill/
├── src/main/java/com/example/seckill/
│   ├── config/
│   │   ├── RedisConfig.java        # Redis Lua 脚本 Bean
│   │   ├── RedissonConfig.java     # Redisson 客户端配置
│   │   └── WebConfig.java          # 注册防刷拦截器
│   ├── controller/
│   │   └── SeckillController.java  # 秒杀入口、获取动态 Path
│   ├── mq/
│   │   └── SeckillOrderConsumer.java # 异步排队下单消费者
│   ├── service/
│   │   └── impl/SeckillServiceImpl.java # 核心秒杀逻辑
│   └── interceptor/
│       └── AccessLimitInterceptor.java # 限流防刷拦截器
└── jmeter/
    └── seckill_test_plan.jmx       # Jmeter 压测脚本
```
