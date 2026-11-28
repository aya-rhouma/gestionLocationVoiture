package isims.gestionlocationvoiture.dto.response;

public record AccessTokenResponse(String accessToken, String tokenType, long expiresIn) {
}
