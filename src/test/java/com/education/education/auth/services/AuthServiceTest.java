package com.education.education.auth.services;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.education.education.auth.deo.responses.SignUpDTOResponse;
import com.education.education.auth.utils.AuthUtils;
import com.education.education.user.role.entities.Role;
import com.education.education.user.user.dto.request.AddUserRequest;
import com.education.education.user.user.dto.response.AddUserResponse;
import com.education.education.user.user.entities.User;
import com.education.education.user.user.enums.EGender;
import com.education.education.user.user.enums.EStatus;
import com.education.education.user.user.repositories.UserRepository;
import com.education.education.user.user.services.UserService;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String TEST_SECRET = "test-secret-key-for-auth-service-testing-12345678";

    @Mock private UserRepository userRepository;
    @Mock private AuthUtils authUtils;
    @Mock private UserService userService;
    @InjectMocks private AuthService authService;

    @Test
    void signUp_shouldReturnValidTokensAndUserInfo() {
        AddUserRequest request = new AddUserRequest(
                "John", "Doe", EGender.MALE, "john.doe@example.com",
                "1234567890", "johndoe", "password123"
        );
        UUID userId = UUID.randomUUID();
        AddUserResponse addUserResponse = new AddUserResponse(
                userId, "John", "Doe", EGender.MALE, "john.doe@example.com",
                "1234567890", "johndoe", EStatus.ACTIVE, null
        );
        when(userService.createUser(request, "ROLE_GENERAL_USER")).thenReturn(addUserResponse);
        when(authUtils.getMySecret()).thenReturn(TEST_SECRET);

        SignUpDTOResponse result = authService.signUp(request);

        assertThat(result).isNotNull();
        assertThat(result.user()).isNotNull();
        assertThat(result.user().id()).isEqualTo(userId);
        assertThat(result.user().username()).isEqualTo("johndoe");
        assertThat(result.user().firstName()).isEqualTo("John");
        assertThat(result.user().lastName()).isEqualTo("Doe");
        assertThat(result.user().email()).isEqualTo("john.doe@example.com");
        assertThat(result.user().role()).isEqualTo("ROLE_GENERAL_USER");

        assertThat(result.tokens()).isNotNull();
        assertThat(result.tokens().accessToken()).isNotBlank();
        assertThat(result.tokens().refreshToken()).isNotBlank();

        Algorithm algorithm = Algorithm.HMAC256(TEST_SECRET);
        JWTVerifier verifier = JWT.require(algorithm).build();
        DecodedJWT decodedAccess = verifier.verify(result.tokens().accessToken());
        assertThat(decodedAccess.getSubject()).isEqualTo("johndoe");
        assertThat(decodedAccess.getClaim("roles").asList(String.class)).containsExactly("ROLE_GENERAL_USER");

        DecodedJWT decodedRefresh = verifier.verify(result.tokens().refreshToken());
        assertThat(decodedRefresh.getSubject()).isEqualTo("johndoe");
    }

    @Test
    void refreshToken_withValidRefreshToken_shouldReturnNewAccessToken() throws Exception {
        String username = "johndoe";
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername(username);
        user.setFirstName("John");
        user.setLastName("Doe");
        user.setEmail("john.doe@example.com");
        user.setPhone("1234567890");
        user.setPassword("encoded-password");
        user.setStatus(EStatus.ACTIVE);

        Role role = new Role();
        role.setRole("ROLE_GENERAL_USER");
        user.setRole(List.of(role));

        Algorithm algorithm = Algorithm.HMAC256(TEST_SECRET);
        String refreshToken = JWT.create().withSubject(username).sign(algorithm);

        String requestBody = "{\"refreshToken\":\"" + refreshToken + "\"}";

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getInputStream()).thenReturn(jsonInputStream(requestBody));
        when(request.getRequestURL()).thenReturn(new StringBuffer("http://localhost:8080/auth/refreshToken"));

        CapturingServletOutputStream outputStream = new CapturingServletOutputStream();
        when(response.getOutputStream()).thenReturn(outputStream);

        when(userRepository.findByUsername(username)).thenReturn(user);
        when(authUtils.getMySecret()).thenReturn(TEST_SECRET);

        authService.refreshToken(request, response);

        String responseBody = new String(outputStream.getBytes(), StandardCharsets.UTF_8);
        assertThat(responseBody).contains("accessToken");
        assertThat(responseBody).contains("refreshToken");

        JWTVerifier verifier = JWT.require(algorithm).build();
        String accessToken = extractJsonField(responseBody, "accessToken");
        DecodedJWT decoded = verifier.verify(accessToken);
        assertThat(decoded.getSubject()).isEqualTo(username);
        assertThat(decoded.getClaim("roles").asList(String.class)).containsExactly("ROLE_GENERAL_USER");
    }

    @Test
    void refreshToken_withMissingRefreshToken_shouldThrowIllegalArgumentException() throws Exception {
        String requestBody = "{\"refreshToken\":\"\"}";
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getInputStream()).thenReturn(jsonInputStream(requestBody));

        assertThatThrownBy(() -> authService.refreshToken(request, response))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Refresh token is missing from the request body");
    }

    @Test
    void refreshToken_withInvalidRefreshToken_shouldThrowAccessDeniedException() throws Exception {
        String requestBody = "{\"refreshToken\":\"invalid.token.string\"}";
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getInputStream()).thenReturn(jsonInputStream(requestBody));
        when(authUtils.getMySecret()).thenReturn(TEST_SECRET);

        assertThatThrownBy(() -> authService.refreshToken(request, response))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void refreshToken_withNullRefreshToken_shouldThrowIllegalArgumentException() throws Exception {
        String requestBody = "{}";
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getInputStream()).thenReturn(jsonInputStream(requestBody));

        assertThatThrownBy(() -> authService.refreshToken(request, response))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Refresh token is missing from the request body");
    }

    private ServletInputStream jsonInputStream(String json) {
        return new ServletInputStream() {
            private final ByteArrayInputStream bis = new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8));
            @Override public int read() { return bis.read(); }
            @Override public boolean isFinished() { return bis.available() == 0; }
            @Override public boolean isReady() { return true; }
            @Override public void setReadListener(ReadListener listener) { /* no-op */ }
        };
    }

    private static class CapturingServletOutputStream extends ServletOutputStream {
        private final ByteArrayOutputStream baos = new ByteArrayOutputStream();
        @Override public void write(int b) { baos.write(b); }
        @Override public boolean isReady() { return true; }
        @Override public void setWriteListener(WriteListener listener) { /* no-op */ }
        public byte[] getBytes() { return baos.toByteArray(); }
    }

    private String extractJsonField(String json, String field) {
        String key = "\"" + field + "\":\"";
        int start = json.indexOf(key);
        if (start == -1) return null;
        start += key.length();
        int end = json.indexOf('"', start);
        return end == -1 ? null : json.substring(start, end);
    }
}
