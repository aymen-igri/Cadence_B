package com.education.education.auth.utils;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.education.education.auth.deo.responses.SignUpDTOResponse;
import com.education.education.user.user.entities.User;
import com.education.education.user.user.enums.EGender;
import com.education.education.user.user.enums.EStatus;
import com.education.education.user.user.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthUtilsTest {

    private static final String TEST_SECRET = "test-secret-key-for-auth-utils-testing-12345678";

    @Mock private UserRepository userRepository;
    @InjectMocks private AuthUtils authUtils;

    @Test
    void verifyDecodedJwtToken_withValidToken_shouldReturnDecodedJWT() {
        Algorithm algorithm = Algorithm.HMAC256(TEST_SECRET);
        String token = JWT.create()
                .withSubject("johndoe")
                .withClaim("roles", List.of("ROLE_GENERAL_USER"))
                .sign(algorithm);

        // Use reflection to set the private mySecret field
        var secretField = AuthUtils.class.getDeclaredField("mySecret");
        secretField.setAccessible(true);
        secretField.set(authUtils, TEST_SECRET);

        DecodedJWT decoded = authUtils.verifyDecodedJwtToken(token);

        assertThat(decoded).isNotNull();
        assertThat(decoded.getSubject()).isEqualTo("johndoe");
        assertThat(decoded.getClaim("roles").asList(String.class)).containsExactly("ROLE_GENERAL_USER");
    }

    @Test
    void verifyDecodedJwtToken_withInvalidToken_shouldThrowException() {
        var secretField = AuthUtils.class.getDeclaredField("mySecret");
        secretField.setAccessible(true);
        secretField.set(authUtils, TEST_SECRET);

        assertThatThrownBy(() -> authUtils.verifyDecodedJwtToken("invalid.token.string"))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void generateTokenResponse_shouldReturnSignedTokensAndUserInfo() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        user.setFirstName("John");
        user.setLastName("Doe");
        user.setUsername("johndoe");
        user.setEmail("john.doe@example.com");
        user.setPhone("1234567890");
        user.setGender(EGender.MALE);
        user.setStatus(EStatus.ACTIVE);
        user.setRole(List.of(new com.education.education.user.role.entities.Role(userId, "ROLE_GENERAL_USER", null)));

        UserDetails userDetails = new org.springframework.security.core.userdetails.User(
                "johndoe", "password", List.of()
        );

        when(userRepository.findByUsername("johndoe")).thenReturn(user);

        var secretField = AuthUtils.class.getDeclaredField("mySecret");
        secretField.setAccessible(true);
        secretField.set(authUtils, TEST_SECRET);

        SignUpDTOResponse result = authUtils.generateTokenResponse(userDetails);

        assertThat(result).isNotNull();
        assertThat(result.user().id()).isEqualTo(userId);
        assertThat(result.user().username()).isEqualTo("johndoe");
        assertThat(result.user().email()).isEqualTo("john.doe@example.com");
        assertThat(result.user().role()).isEqualTo("ROLE_GENERAL_USER");
        assertThat(result.tokens().accessToken()).isNotBlank();
        assertThat(result.tokens().refreshToken()).isNotBlank();

        // Verify tokens are valid JWTs
        Algorithm algorithm = Algorithm.HMAC256(TEST_SECRET);
        var verifier = JWT.require(algorithm).build();
        assertThat(verifier.verify(result.tokens().accessToken()).getSubject()).isEqualTo("johndoe");
        assertThat(verifier.verify(result.tokens().refreshToken()).getSubject()).isEqualTo("johndoe");
    }
}