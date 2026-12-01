package honzacode.semester_assignment.auth;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final String SECRET = Base64.getEncoder().encodeToString(new byte[32]);

    @Test
    void createsAndParsesSignedTokenWithConfiguredLifetime() {
        JwtService jwtService = new JwtService(SECRET, 90_000);

        String token = jwtService.createToken("ada@example.com");

        assertEquals("ada@example.com", jwtService.parseToken(token).getSubject());
        assertEquals(90, jwtService.getExpirationSeconds());
    }

    @Test
    void rejectsTamperedMalformedAndExpiredTokens() {
        JwtService jwtService = new JwtService(SECRET, 1);
        String token = jwtService.createToken("ada@example.com");
        int signatureStart = token.lastIndexOf('.') + 1;
        char replacement = token.charAt(signatureStart) == 'a' ? 'b' : 'a';
        String tamperedToken = token.substring(0, signatureStart)
                + replacement + token.substring(signatureStart + 1);

        assertThrows(JwtException.class, () -> new JwtService(SECRET, 60_000)
                .parseToken(tamperedToken));
        assertThrows(JwtException.class, () -> new JwtService(SECRET, 60_000)
                .parseToken("not-a-jwt"));
        assertThrows(JwtException.class, () -> jwtService.parseToken(token));
    }

    @Test
    void rejectsInvalidJwtConfiguration() {
        assertThrows(IllegalStateException.class, () -> new JwtService("", 60_000));
        assertThrows(IllegalStateException.class, () -> new JwtService("not-base64", 60_000));
        assertThrows(IllegalStateException.class, () -> new JwtService(
                Base64.getEncoder().encodeToString(new byte[31]), 60_000));
        assertThrows(IllegalStateException.class, () -> new JwtService(SECRET, 0));
    }
}
