package com.deepjava.rbacsystem.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis 配置 — 自定义 RedisTemplate 序列化策略
 *
 * <h3>学习要点</h3>
 *
 * <p><b>1. 为什么要自定义 RedisTemplate？</b><br>
 * Spring Boot 自动配置的 RedisTemplate 默认使用 JDK 序列化（JdkSerializationRedisSerializer），<br>
 * 存入 Redis 的 value 是二进制字节流（不可读），调试时用 redis-cli 看到的是乱码。<br>
 * 自定义序列化器，让 value 以 JSON 格式存储，redis-cli 中直接可读。</p>
 *
 * <p><b>2. 序列化策略选择</b><br>
 * <ul>
 *   <li><b>Key 用 StringRedisSerializer</b>：key 是字符串，直接 UTF-8 编码，最直观</li>
 *   <li><b>Value 用 GenericJackson2JsonRedisSerializer</b>：<br>
 *     将 Java 对象序列化为 JSON 字符串，存入 Redis 可读可调试。<br>
 *     内部使用 Jackson ObjectMapper，支持多态类型（会写入 @class 字段）。</li>
 * </ul>
 * 面试追问：为什么不用 Jackson2JsonRedisSerializer？→ Generic 版本自动处理类型信息，<br>
 * 反序列化时能还原为原始类型；非 Generic 版本需要手动指定 Class。</p>
 *
 * <p><b>3. RedisTemplate vs StringRedisTemplate</b><br>
 * <ul>
 *   <li><b>RedisTemplate&lt;K, V&gt;</b>：泛型，Key 和 Value 可以是任意类型，需要配置序列化器</li>
 *   <li><b>StringRedisTemplate</b>：继承 RedisTemplate&lt;String, String&gt;，Key 和 Value 都是 String<br>
 *     适合简单的字符串操作（如计数器、分布式锁）</li>
 * </ul>
 * 本项目用 RedisTemplate&lt;String, Object&gt;：Key 是 String，Value 是 Java 对象（JSON 序列化）。</p>
 *
 * <p><b>4. Lettuce vs Jedis</b><br>
 * Spring Boot 默认用 Lettuce 作为 Redis 客户端：<br>
 * - <b>Lettuce</b>：基于 Netty，非阻塞 IO，线程安全，一个连接可被多线程共享<br>
 * - <b>Jedis</b>：阻塞 IO，每个线程需要独立连接，需要连接池管理<br>
 * 生产环境推荐 Lettuce（性能好、支持集群/哨兵）。</p>
 *
 * <p><b>5. 面试追问：Redis 存 JSON 和存 Protobuf/Hessian 有什么区别？</b><br>
 * JSON：可读性好、调试方便、跨语言，但体积大、序列化慢。<br>
 * Protobuf/Hessian：二进制格式，体积小、速度快，但不可读。<br>
 * 企业实践：缓存数据用 JSON（方便排查），RPC 通信用 Protobuf（追求性能）。</p>
 */
@Configuration
public class RedisConfig {

    /**
     * 自定义 RedisTemplate — Key 用 String 序列化，Value 用 JSON 序列化
     *
     * <p>配置后可直接用 redis-cli 查看缓存数据：<br>
     * {@code GET "rbac:perm:url_map"} → 返回 JSON 格式的 URL→权限映射</p>
     *
     * @param connectionFactory Spring Boot 自动注入的 Redis 连接工厂
     * @return 配置好序列化器的 RedisTemplate
     */
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        // Key 序列化：StringRedisSerializer（UTF-8 编码，redis-cli 中 key 可读）
        StringRedisSerializer stringSerializer = new StringRedisSerializer();
        template.setKeySerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);

        // Value 序列化：GenericJackson2JsonRedisSerializer（JSON 格式，支持类型还原）
        GenericJackson2JsonRedisSerializer jsonSerializer = new GenericJackson2JsonRedisSerializer();
        template.setValueSerializer(jsonSerializer);
        template.setHashValueSerializer(jsonSerializer);

        // 必须调用 afterPropertiesSet() 使配置生效
        template.afterPropertiesSet();
        return template;
    }
}
