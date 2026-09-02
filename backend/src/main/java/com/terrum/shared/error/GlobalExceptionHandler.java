package com.terrum.shared.error;

import com.terrum.auth.rate.LoginRateLimitExceededException;
import com.terrum.shared.rate.PublicRateLimitExceededException;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException exception) {
        List<String> messages = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .toList();

        return buildResponse(HttpStatus.BAD_REQUEST, "Validacion fallida", messages);
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ApiErrorResponse> handleAuthentication() {
        return buildResponse(HttpStatus.UNAUTHORIZED, "Credenciales invalidas", List.of("Correo o contrasena incorrectos"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiErrorResponse> handleAccessDenied() {
        return buildResponse(HttpStatus.FORBIDDEN, "Acceso denegado", List.of("No tienes permisos para realizar esta accion"));
    }

    @ExceptionHandler({LoginRateLimitExceededException.class, PublicRateLimitExceededException.class})
    ResponseEntity<ApiErrorResponse> handleRateLimit(RuntimeException exception) {
        java.time.Duration retryAfter = exception instanceof LoginRateLimitExceededException loginException
                ? loginException.getRetryAfter()
                : ((PublicRateLimitExceededException) exception).getRetryAfter();
        long retryAfterSeconds = Math.max(1, retryAfter.toSeconds());
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .headers(headers)
                .body(new ApiErrorResponse(
                        Instant.now(),
                        HttpStatus.TOO_MANY_REQUESTS.value(),
                        "Demasiados intentos",
                        List.of("Demasiados intentos. Intenta nuevamente mas tarde")
                ));
    }



    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiErrorResponse> handleUnreadableMessage() {
        return buildResponse(HttpStatus.BAD_REQUEST, "Solicitud invalida", List.of("El cuerpo de la solicitud no es valido"));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ApiErrorResponse> handleResponseStatus(ResponseStatusException exception) {
        HttpStatus status = HttpStatus.resolve(exception.getStatusCode().value());
        HttpStatus safeStatus = status == null ? HttpStatus.INTERNAL_SERVER_ERROR : status;
        String message = safeStatus.is5xxServerError() ? "Ocurrio un error inesperado" : exception.getReason();
        if (message == null || message.isBlank()) {
            message = safeStatus.getReasonPhrase();
        }
        return buildResponse(safeStatus, safeStatus.getReasonPhrase(), List.of(message));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ApiErrorResponse> handleBusinessError(IllegalArgumentException exception) {
        return buildResponse(HttpStatus.BAD_REQUEST, "Solicitud invalida", List.of(exception.getMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiErrorResponse> handleDataIntegrity() {
        return buildResponse(HttpStatus.CONFLICT, "Conflicto de datos", List.of("Ya existe un registro con esos datos"));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiErrorResponse> handleUnexpected(Exception exception) {
        log.error("Error inesperado procesando solicitud", exception);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno", List.of("Ocurrio un error inesperado"));
    }

    private ResponseEntity<ApiErrorResponse> buildResponse(HttpStatus status, String error, List<String> messages) {
        return ResponseEntity.status(status).body(new ApiErrorResponse(
                Instant.now(),
                status.value(),
                error,
                messages
        ));
    }
}
