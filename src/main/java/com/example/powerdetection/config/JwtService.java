package com.example.powerdetection.config;

import com.example.powerdetection.entity.UserRole;
import com.example.powerdetection.exception.InvalidTokenException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

@Service
public class JwtService {
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper;
    private final String secret;
    private final Duration expiration;

    public JwtService(
            ObjectMapper objectMapper,
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration}") Duration expiration) {
        this.objectMapper = objectMapper;
        this.secret = secret;
        this.expiration = expiration;
    }

    @PostConstruct
    void validateSecret() {
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("app.jwt.secret must contain at least 32 bytes.");
        }
        if (expiration.isZero() || expiration.isNegative()) {
            throw new IllegalStateException("app.jwt.expiration must be a positive duration.");
        }
    }

    public String createToken(long userId, String email, UserRole role) {
        Instant expiresAt = Instant.now().plus(expiration);
        try {
            String header = encode(objectMapper.writeValueAsBytes(Map.of("alg", "HS256", "typ", "JWT")));
            String payload = encode(objectMapper.writeValueAsBytes(Map.of(
                    "sub", email,
                    "userId", userId,
                    "role", role.name(),
                    "exp", expiresAt.getEpochSecond())));
            String unsignedToken = header + "." + payload;
            return unsignedToken + "." + ENCODER.encodeToString(sign(unsignedToken));
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to create an authentication token.", exception);
        }
    }

    public TokenClaims verifyToken(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3) {
                throw new InvalidTokenException();
            }
            Map<String, Object> header = readJson(DECODER.decode(parts[0]));
            if (!"HS256".equals(header.get("alg"))) {
                throw new InvalidTokenException();
            }
            byte[] expectedSignature = sign(parts[0] + "." + parts[1]);
            byte[] providedSignature = DECODER.decode(parts[2]);
            if (!MessageDigest.isEqual(expectedSignature, providedSignature)) {
                throw new InvalidTokenException();
            }
            Map<String, Object> claims = readJson(DECODER.decode(parts[1]));
            Object expiry = claims.get("exp");
            Object userId = claims.get("userId");
            Object email = claims.get("sub");
            Object role = claims.get("role");
            if (!(expiry instanceof Number expirationTime)
                    || !(userId instanceof Number identity)
                    || !(email instanceof String emailAddress)
                    || !(role instanceof String userRole)
                    || Instant.now().getEpochSecond() >= expirationTime.longValue()) {
                throw new InvalidTokenException();
            }
            return new TokenClaims(identity.longValue(), emailAddress, UserRole.valueOf(userRole));
        } catch (InvalidTokenException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new InvalidTokenException();
        }
    }

    public long getExpirationSeconds() {
        return expiration.toSeconds();
    }

    private Map<String, Object> readJson(byte[] bytes) throws Exception {
        return objectMapper.readValue(bytes, new TypeReference<>() {});
    }

    private String encode(byte[] bytes) {
        return ENCODER.encodeToString(bytes);
    }

    private byte[] sign(String value) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALGORITHM);
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
        return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
    }

    public record TokenClaims(long userId, String email, UserRole role) {}
}
