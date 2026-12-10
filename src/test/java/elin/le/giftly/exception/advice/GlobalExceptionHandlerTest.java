package elin.le.giftly.exception.advice;

import elin.le.giftly.exception.model.BadRequestException;
import elin.le.giftly.exception.model.ConflictException;
import elin.le.giftly.exception.model.InternalServerErrorException;
import elin.le.giftly.exception.model.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/test");

    @Test
    void mapsBadRequestValidationMissingParameterAndTypeMismatch() {
        var badRequest = handler.handleBadRequestException(new BadRequestException("Invalid input"), request);
        assertResponse(badRequest.getStatusCode(), badRequest.getBody(), HttpStatus.BAD_REQUEST,
                "Invalid input");

        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "email", "must be valid"));
        var validationException = new MethodArgumentNotValidException(null, bindingResult);
        var validation = handler.handleValidationExceptions(validationException, request);
        assertResponse(validation.getStatusCode(), validation.getBody(), HttpStatus.BAD_REQUEST,
                "One or more fields failed validation");
        assertEquals(Map.of("email", "must be valid"), validation.getBody().get("fieldErrors"));

        var missing = handler.handleMissingParameter(
                new MissingServletRequestParameterException("from", "LocalDate"), request);
        assertResponse(missing.getStatusCode(), missing.getBody(), HttpStatus.BAD_REQUEST,
                "Missing required parameter: from");

        var typeMismatchException = mock(MethodArgumentTypeMismatchException.class);
        when(typeMismatchException.getName()).thenReturn("productId");
        var mismatch = handler.handleTypeMismatch(typeMismatchException, request);
        assertResponse(mismatch.getStatusCode(), mismatch.getBody(), HttpStatus.BAD_REQUEST,
                "Invalid value for parameter: productId");
    }

    @Test
    void mapsAuthenticationAuthorizationAndNotFoundErrors() {
        var authentication = handler.handleSpringAuthenticationException(
                new AuthenticationCredentialsNotFoundException("Missing token"), request);
        assertResponse(authentication.getStatusCode(), authentication.getBody(), HttpStatus.UNAUTHORIZED,
                "Authentication failed: Missing token");

        var badCredentials = handler.handleBadCredentials(new BadCredentialsException("details hidden"), request);
        assertResponse(badCredentials.getStatusCode(), badCredentials.getBody(), HttpStatus.UNAUTHORIZED,
                "Invalid email or password");

        var accessDenied = handler.handleSpringAccessDenied(new AccessDeniedException("denied"), request);
        assertResponse(accessDenied.getStatusCode(), accessDenied.getBody(), HttpStatus.FORBIDDEN,
                "You do not have permission to access this resource");

        var notFound = handler.handleResourceNotFoundException(
                new ResourceNotFoundException("Product", "id", UUID.fromString("00000000-0000-0000-0000-000000000001")), request);
        assertResponse(notFound.getStatusCode(), notFound.getBody(), HttpStatus.NOT_FOUND,
                "Product not found with id: '00000000-0000-0000-0000-000000000001'");
        assertEquals("Product", notFound.getBody().get("resource"));
        assertEquals("id", notFound.getBody().get("field"));

        var noHandler = handler.handleNoHandlerFound(mock(NoHandlerFoundException.class), request);
        assertResponse(noHandler.getStatusCode(), noHandler.getBody(), HttpStatus.NOT_FOUND,
                "The requested resource was not found");
    }

    @Test
    void mapsMethodNotAllowedConflictAndServerErrors() {
        var methodException = mock(HttpRequestMethodNotSupportedException.class);
        when(methodException.getMethod()).thenReturn("PATCH");
        var methodNotAllowed = handler.handleMethodNotAllowed(methodException, request);
        assertResponse(methodNotAllowed.getStatusCode(), methodNotAllowed.getBody(), HttpStatus.METHOD_NOT_ALLOWED,
                "The HTTP method PATCH is not supported for this endpoint");

        var conflict = handler.handleConflictException(new ConflictException("Already exists"), request);
        assertResponse(conflict.getStatusCode(), conflict.getBody(), HttpStatus.CONFLICT, "Already exists");

        var customServerError = handler.handleInternalServerError(
                new InternalServerErrorException("Storage failed"), request);
        assertResponse(customServerError.getStatusCode(), customServerError.getBody(),
                HttpStatus.INTERNAL_SERVER_ERROR, "Storage failed");

        var generic = handler.handleGenericException(new IllegalStateException("private details"), request);
        assertResponse(generic.getStatusCode(), generic.getBody(), HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred");
    }

    private void assertResponse(HttpStatusCode status, java.util.Map<String, Object> body,
                                HttpStatus expectedStatus, String expectedMessage) {
        assertEquals(expectedStatus, status);
        assertNotNull(body.get("timestamp"));
        assertEquals(expectedStatus.value(), body.get("status"));
        assertEquals(expectedMessage, body.get("message"));
        assertEquals("/api/test", body.get("path"));
    }
}