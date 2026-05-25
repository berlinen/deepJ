package learning.spring.security.api;

import java.util.List;

import learning.spring.mvc.common.ApiResult;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/secure")
public class SecureProfileController {

    @GetMapping("/me")
    @PreAuthorize("hasAuthority('USER_READ')")
    public ApiResult<ProfileResponse> me(Authentication authentication) {
        List<String> authorities = authentication.getAuthorities().stream()
                .map(Object::toString)
                .toList();
        return ApiResult.success(new ProfileResponse(authentication.getName(), authorities));
    }

    public record ProfileResponse(String username, List<String> authorities) {
    }
}
