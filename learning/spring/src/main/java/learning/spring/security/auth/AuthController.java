package learning.spring.security.auth;

import jakarta.validation.Valid;

import learning.spring.mvc.common.ApiResult;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ApiResult<TokenPairResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResult.success(authService.login(request));
    }

    @PostMapping("/refresh")
    public ApiResult<TokenPairResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ApiResult.success(authService.refresh(request.refreshToken()));
    }
}
