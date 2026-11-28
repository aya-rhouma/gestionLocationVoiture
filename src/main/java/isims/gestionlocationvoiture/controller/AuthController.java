package isims.gestionlocationvoiture.controller;

import isims.gestionlocationvoiture.dto.request.LoginRequest;
import isims.gestionlocationvoiture.dto.request.RegisterRequest;
import isims.gestionlocationvoiture.dto.request.UpdateAccountRequest;
import isims.gestionlocationvoiture.dto.response.LoginResponse;
import isims.gestionlocationvoiture.dto.response.AuthProfileResponse;
import isims.gestionlocationvoiture.dto.response.AccessTokenResponse;
import isims.gestionlocationvoiture.security.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.server.ResponseStatusException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private static final String REFRESH_COOKIE = "refreshToken";
    private static final String REFRESH_COOKIE_PATH = "/api/auth/refresh";
    private final AuthService authService;
    @Value("${security.jwt.refresh-token-expiration-ms:604800000}")
    private long refreshTokenExpirationMs;

    @PostMapping("/register")
    public ResponseEntity<AccessTokenResponse> register(@Valid @RequestBody RegisterRequest request,
                                                        HttpServletRequest servletRequest,
                                                        HttpServletResponse servletResponse) {
        return tokenResponse(authService.register(request), HttpStatus.CREATED, servletRequest, servletResponse);
    }

    @PostMapping("/login")
    public ResponseEntity<AccessTokenResponse> login(@Valid @RequestBody LoginRequest request,
                                                     HttpServletRequest servletRequest,
                                                     HttpServletResponse servletResponse) {
        return tokenResponse(authService.login(request), HttpStatus.OK, servletRequest, servletResponse);
    }

    @PostMapping("/refresh")
    public ResponseEntity<AccessTokenResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken,
            HttpServletRequest servletRequest, HttpServletResponse servletResponse) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Jeton de rafraîchissement manquant");
        }
        return tokenResponse(authService.refresh(refreshToken), HttpStatus.OK, servletRequest, servletResponse);
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public AuthProfileResponse profil(@AuthenticationPrincipal UserDetails userDetails) {
        return authService.profil(userDetails);
    }

    @PutMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AccessTokenResponse> modifierCompte(@AuthenticationPrincipal UserDetails userDetails,
                                                               @Valid @RequestBody UpdateAccountRequest request,
                                                               HttpServletRequest servletRequest,
                                                               HttpServletResponse servletResponse) {
        return tokenResponse(authService.modifierCompte(userDetails, request), HttpStatus.OK,
                servletRequest, servletResponse);
    }

    @GetMapping("/role-requests")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AuthService.RoleRequestView> roleRequests() {
        return authService.roleRequests();
    }

    @PostMapping("/role-requests/{userId}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> approveRoleRequest(
            @PathVariable Long userId,
            @RequestParam(required = false) Long agencyId) {
        authService.approveRoleRequest(userId, agencyId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie("", request).maxAge(Duration.ZERO).build().toString());
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<AccessTokenResponse> tokenResponse(LoginResponse tokens, HttpStatus status,
                                                               HttpServletRequest request,
                                                               HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE,
                refreshCookie(tokens.refreshToken(), request)
                        .maxAge(Duration.ofMillis(refreshTokenExpirationMs))
                        .build().toString());
        return ResponseEntity.status(status)
                .body(new AccessTokenResponse(tokens.accessToken(), tokens.tokenType(), tokens.expiresIn()));
    }

    private ResponseCookie.ResponseCookieBuilder refreshCookie(String value, HttpServletRequest request) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(request.isSecure())
                .sameSite("Lax")
                .path(REFRESH_COOKIE_PATH);
    }
}
