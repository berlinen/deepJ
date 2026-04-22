package learning.spring.ioc.fixtures;

import learning.spring.ioc.annotation.Component;

/**
 * 用于验证 @Component 扫描。
 */
@Component
public final class UserRepository {

    public String findUsername(long id) {
        return "user-" + id;
    }
}

