package com.btg.pactual.fondos.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.core.MethodParameter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void shouldHandleResourceNotFound() {
        var response = handler.handleResourceNotFound(
                new ResourceNotFoundException("Cliente no encontrado"),
                request("/api/clients/1")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().message()).isEqualTo("Cliente no encontrado");
    }

    @Test
    void shouldHandleBusinessException() {
        var response = handler.handleBusinessException(
                new BusinessException("Operacion invalida"),
                request("/api/subscriptions")
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().message()).isEqualTo("Operacion invalida");
    }

    @Test
    void shouldHandleValidationException() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
        bindingResult.addError(new FieldError("request", "email", "Correo invalido"));
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException(mock(MethodParameter.class), bindingResult);

        var response = handler.handleValidationException(exception, request("/api/auth/register"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().validationErrors()).containsEntry("email", "Correo invalido");
    }

    @Test
    void shouldHandleAuthenticationAndDisabledExceptions() {
        var authResponse = handler.handleAuthenticationException(
                new BadCredentialsException("bad credentials"),
                request("/api/auth/login")
        );
        var disabledResponse = handler.handleDisabledException(
                new DisabledException("disabled"),
                request("/api/auth/login")
        );

        assertThat(authResponse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(authResponse.getBody().message()).isEqualTo("Credenciales invalidas");
        assertThat(disabledResponse.getBody().message()).isEqualTo("El usuario se encuentra desactivado");
    }

    @Test
    void shouldHandleAccessDeniedAndUnexpectedExceptions() {
        var deniedResponse = handler.handleAccessDeniedException(
                new AccessDeniedException("denied"),
                request("/api/admin")
        );
        var unexpectedResponse = handler.handleUnexpectedException(
                new IllegalStateException("boom"),
                request("/api/admin")
        );

        assertThat(deniedResponse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(deniedResponse.getBody().message()).isEqualTo("No tiene permisos para realizar esta operacion");
        assertThat(unexpectedResponse.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(unexpectedResponse.getBody().message()).isEqualTo("Ocurrio un error interno inesperado");
    }

    private HttpServletRequest request(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(path);
        return request;
    }
}
