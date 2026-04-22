package learning.spring.ioc.fixtures;

import learning.spring.ioc.annotation.Autowired;
import learning.spring.ioc.annotation.Component;

/**
 * 用于验证字段注入（@Autowired）。
 */
@Component
public final class UserService {

    @Autowired
    private UserRepository userRepository;

    public String getUsername(long id) {
        return userRepository.findUsername(id);
    }
}

