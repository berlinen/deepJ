package learning.spring.ioc.fixtures;

import learning.spring.ioc.annotation.Component;
import learning.spring.ioc.annotation.Loggable;

/**
 * 用于验证 @Loggable + BeanPostProcessor 返回的 JDK 代理。
 */
@Component
@Loggable
public final class DefaultGreetingService implements GreetingService {

    @Override
    public String greet(String name) {
        return "hi " + name;
    }
}

