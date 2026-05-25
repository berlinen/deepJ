package learning.spring.security.auth;

import java.time.Clock;
import java.time.Instant;

import learning.spring.security.jwt.JwtPrincipal;
import learning.spring.security.jwt.JwtTokenService;
import learning.spring.security.jwt.JwtTokenType;
import learning.spring.security.jwt.JwtValidationException;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final LearningUserDetailsService userDetailsService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final Clock clock;

    public AuthService(
            LearningUserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            Clock clock) {
        this.userDetailsService = userDetailsService;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.clock = clock;
    }

    public TokenPairResponse login(LoginRequest request) {
        UserDetails user = loadUser(request.username());
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("bad credentials");
        }
        return issueTokens(user, clock.instant());
    }

    public TokenPairResponse refresh(String refreshToken) {
        JwtPrincipal principal = jwtTokenService.parseAndValidate(refreshToken, clock.instant());
        if (principal.tokenType() != JwtTokenType.REFRESH) {
            throw new JwtValidationException("refresh token is required");
        }
        UserDetails user = loadUser(principal.username());
        return issueTokens(user, clock.instant());
    }

    private UserDetails loadUser(String username) {
        try {
            return userDetailsService.loadUserByUsername(username);
        } catch (UsernameNotFoundException ex) {
            throw new BadCredentialsException("bad credentials", ex);
        }
    }

    private TokenPairResponse issueTokens(UserDetails user, Instant now) {
        var authorities = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();
        return new TokenPairResponse(
                jwtTokenService.createAccessToken(user.getUsername(), authorities, now),
                jwtTokenService.createRefreshToken(user.getUsername(), now),
                "Bearer");
    }
}
