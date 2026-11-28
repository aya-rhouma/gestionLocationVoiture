package isims.gestionlocationvoiture.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {
    private static final String TOKEN_TYPE_CLAIM = "token_type";
    private static final String ACCESS_TOKEN = "access";
    private static final String REFRESH_TOKEN = "refresh";

    @Value("${security.jwt.secret:}")
    private String secret;

    @Value("${security.jwt.access-token-expiration-ms:900000}")
    private long accessTokenExpirationMs;

    @Value("${security.jwt.refresh-token-expiration-ms:604800000}")
    private long refreshTokenExpirationMs;

    public String generateAccessToken(UserDetails userDetails) {
        return generateToken(userDetails.getUsername(), ACCESS_TOKEN, accessTokenExpirationMs);
    }

    public String generateRefreshToken(String username) {
        return generateToken(username, REFRESH_TOKEN, refreshTokenExpirationMs);
    }

    public String extractUsername(String token) {
        return parseClaims(token).getSubject();
    }

    public boolean isAccessTokenValid(String token, UserDetails userDetails) {
        Claims claims = parseClaims(token);
        return ACCESS_TOKEN.equals(claims.get(TOKEN_TYPE_CLAIM, String.class))
                && userDetails.getUsername().equalsIgnoreCase(claims.getSubject())
                && userDetails.isEnabled();
    }

    public boolean isRefreshTokenValid(String token, String username) {
        Claims claims = parseClaims(token);
        return REFRESH_TOKEN.equals(claims.get(TOKEN_TYPE_CLAIM, String.class))
                && username.equalsIgnoreCase(claims.getSubject());
    }

    public long getAccessTokenExpirationSeconds() {
        return accessTokenExpirationMs / 1000;
    }

    private String generateToken(String username, String tokenType, long expirationMs) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(username)
                .claim(TOKEN_TYPE_CLAIM, tokenType)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMs)))
                .signWith(signingKey())
                .compact();
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey signingKey() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("La variable JWT_SECRET doit contenir une clé Base64 d'au moins 256 bits");
        }
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }
}
