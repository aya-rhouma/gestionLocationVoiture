package isims.gestionlocationvoiture.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {
    private JwtService jwtService;
    private UserDetails userDetails;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        String secret = Base64.getEncoder().encodeToString(
                "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));
        ReflectionTestUtils.setField(jwtService, "secret", secret);
        ReflectionTestUtils.setField(jwtService, "accessTokenExpirationMs", 900_000L);
        ReflectionTestUtils.setField(jwtService, "refreshTokenExpirationMs", 604_800_000L);
        userDetails = User.withUsername("client@example.com")
                .password("encoded")
                .roles("CLIENT")
                .build();
    }

    @Test
    void accessAndRefreshTokensCannotBeUsedInterchangeably() {
        String accessToken = jwtService.generateAccessToken(userDetails);
        String refreshToken = jwtService.generateRefreshToken(userDetails.getUsername());

        assertTrue(jwtService.isAccessTokenValid(accessToken, userDetails));
        assertFalse(jwtService.isRefreshTokenValid(accessToken, userDetails.getUsername()));
        assertTrue(jwtService.isRefreshTokenValid(refreshToken, userDetails.getUsername()));
        assertFalse(jwtService.isAccessTokenValid(refreshToken, userDetails));
    }
}
