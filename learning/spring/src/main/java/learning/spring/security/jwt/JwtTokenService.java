package learning.spring.security.jwt;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 教学版 JWT 服务：只依赖 JDK HMAC-SHA256，便于看清 token 的三段式结构。
 */
@Component
public class JwtTokenService {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String JWT_ALGORITHM = "HS256";
    private static final String TOKEN_TYPE = "JWT";
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;
    private final byte[] secret;
    private final Duration accessTokenTtl;
    private final Duration refreshTokenTtl;

    @Autowired
    public JwtTokenService(ObjectMapper objectMapper) {
        this(
                objectMapper,
                "deepjava-learning-secret-key-change-me-32bytes",
                Duration.ofMinutes(15),
                Duration.ofDays(7));
    }

    JwtTokenService(ObjectMapper objectMapper, String secret, Duration accessTokenTtl, Duration refreshTokenTtl) {
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("jwt secret must be at least 32 bytes");
        }
        this.objectMapper = objectMapper;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.accessTokenTtl = accessTokenTtl;
        this.refreshTokenTtl = refreshTokenTtl;
    }

    public String createAccessToken(String username, List<String> authorities, Instant issuedAt) {
        return createToken(username, authorities, JwtTokenType.ACCESS, issuedAt, accessTokenTtl);
    }

    public String createRefreshToken(String username, Instant issuedAt) {
        return createToken(username, List.of(), JwtTokenType.REFRESH, issuedAt, refreshTokenTtl);
    }

    public JwtPrincipal parseAndValidate(String token, Instant now) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new JwtValidationException("jwt format is invalid");
        }
        String expectedSignature = sign(parts[0] + "." + parts[1]);
        if (!constantTimeEquals(expectedSignature, parts[2])) {
            throw new JwtValidationException("jwt signature is invalid");
        }
        Map<String, Object> payload = readJson(decode(parts[1]));
        String username = stringClaim(payload, "sub");
        JwtTokenType tokenType = tokenType(payload);
        Instant expiresAt = Instant.ofEpochSecond(longClaim(payload, "exp"));
        if (!expiresAt.isAfter(now)) {
            throw new JwtValidationException("jwt is expired");
        }
        return new JwtPrincipal(username, authorities(payload), tokenType, expiresAt);
    }

    private String createToken(
            String username,
            List<String> authorities,
            JwtTokenType tokenType,
            Instant issuedAt,
            Duration ttl) {
        Map<String, Object> header = new LinkedHashMap<>();
        header.put("alg", JWT_ALGORITHM);
        header.put("typ", TOKEN_TYPE);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sub", username);
        payload.put("authorities", List.copyOf(authorities));
        payload.put("typ", tokenType.name());
        payload.put("iat", issuedAt.getEpochSecond());
        payload.put("exp", issuedAt.plus(ttl).getEpochSecond());

        String signingInput = encode(writeJson(header)) + "." + encode(writeJson(payload));
        return signingInput + "." + sign(signingInput);
    }

    private String sign(String signingInput) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            byte[] signature = mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        } catch (Exception ex) {
            throw new IllegalStateException("failed to sign jwt", ex);
        }
    }

    private byte[] writeJson(Map<String, Object> value) {
        try {
            return objectMapper.writeValueAsBytes(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("failed to write jwt json", ex);
        }
    }

    private Map<String, Object> readJson(byte[] json) {
        try {
            return objectMapper.readValue(json, MAP_TYPE);
        } catch (Exception ex) {
            throw new JwtValidationException("jwt payload is invalid", ex);
        }
    }

    private String encode(byte[] value) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private byte[] decode(String value) {
        try {
            return Base64.getUrlDecoder().decode(value);
        } catch (IllegalArgumentException ex) {
            throw new JwtValidationException("jwt base64 is invalid", ex);
        }
    }

    private boolean constantTimeEquals(String left, String right) {
        byte[] leftBytes = left.getBytes(StandardCharsets.UTF_8);
        byte[] rightBytes = right.getBytes(StandardCharsets.UTF_8);
        if (leftBytes.length != rightBytes.length) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < leftBytes.length; i++) {
            result |= leftBytes[i] ^ rightBytes[i];
        }
        return result == 0;
    }

    private String stringClaim(Map<String, Object> payload, String name) {
        Object value = payload.get(name);
        if (value instanceof String text && !text.isBlank()) {
            return text;
        }
        throw new JwtValidationException("jwt claim is missing: " + name);
    }

    private long longClaim(Map<String, Object> payload, String name) {
        Object value = payload.get(name);
        if (value instanceof Number number) {
            return number.longValue();
        }
        throw new JwtValidationException("jwt claim is missing: " + name);
    }

    private List<String> authorities(Map<String, Object> payload) {
        Object value = payload.get("authorities");
        if (!(value instanceof List<?> values)) {
            return List.of();
        }
        return values.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .toList();
    }

    private JwtTokenType tokenType(Map<String, Object> payload) {
        try {
            return JwtTokenType.valueOf(stringClaim(payload, "typ"));
        } catch (IllegalArgumentException ex) {
            throw new JwtValidationException("jwt token type is invalid", ex);
        }
    }
}
