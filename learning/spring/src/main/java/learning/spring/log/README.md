## how to use
1. 引入依赖（打包 install 后引入）

2. 配置文件 application.yml
```yml
custom:
  log:
    record:
      enabled: true
      print-args: true
      print-result: true
```

3. 业务方法直接加注解
```java
@Service
public class UserService {

    @LogRecord("查询用户信息")
    public User getUser(Long id) {
        // 业务逻辑
        return new User();
    }
}
```

### 核心原理总结

1. @AutoConfiguration 标识自动配置类
2. @EnableConfigurationProperties 绑定配置
3. @ConditionalOnProperty 做开关控制
4. imports 文件让 SpringBoot 启动自动发现配置类
5. AOP 切面拦截 @LogRecord 方法，统一记录日志

```plaintext
配置文件 yml
       ↓
LogRecordProperties（接收配置）
       ↓
LogAutoConfiguration（自动创建Bean）
       ↓
LogRecordAspect（AOP拦截方法）
       ↓
@LogRecord（贴在方法上）
       ↓
LogRecorder（打印日志）
```