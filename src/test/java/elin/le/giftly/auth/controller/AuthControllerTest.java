package elin.le.giftly.auth.controller;

import elin.le.giftly.auth.dto.AuthResponse;
import elin.le.giftly.auth.service.AuthenticationService;
import elin.le.giftly.common.dto.ApiResponse;
import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthenticationService authenticationService;

    @InjectMocks
    private AuthController authController;

    @Test
    void expiredRefreshTokenReturnsUnauthorizedAndClearsCookie() {
        when(authenticationService.refreshToken("expired-token"))
                .thenThrow(new ExpiredJwtException(null, null, "JWT expired"));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("refreshToken", "expired-token"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        ResponseEntity<ApiResponse<AuthResponse>> result = authController.refresh(request, response);

        assertEquals(HttpStatus.UNAUTHORIZED, result.getStatusCode());
        assertNotNull(result.getBody());
        assertFalse(result.getBody().isSuccess());
        assertEquals("Refresh token is invalid or expired. Please log in again.", result.getBody().getMessage());
        assertNotNull(response.getCookie("refreshToken"));
        assertEquals(0, response.getCookie("refreshToken").getMaxAge());
    }
}