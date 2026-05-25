package learning.spring.security.auth;

import java.util.Map;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 教学用内存用户，后续 RBAC 项目会替换为数据库查询用户和权限。
 */
@Service
public class LearningUserDetailsService implements UserDetailsService {

    private final Map<String, UserDetails> users;

    public LearningUserDetailsService(PasswordEncoder passwordEncoder) {
        this.users = Map.of(
                "admin", User.withUsername("admin")
                        .password(passwordEncoder.encode("admin123"))
                        .authorities("USER_READ", "ROLE_ADMIN")
                        .build(),
                "auditor", User.withUsername("auditor")
                        .password(passwordEncoder.encode("audit123"))
                        .authorities("USER_READ")
                        .build());
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        UserDetails user = users.get(username);
        if (user == null) {
            throw new UsernameNotFoundException("user not found");
        }
        return user;
    }
}
