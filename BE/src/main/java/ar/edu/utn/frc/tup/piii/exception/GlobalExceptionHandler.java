package ar.edu.utn.frc.tup.piii.exception;

import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import ar.edu.utn.frc.tup.piii.dtos.deck.DeckValidationErrorResponse;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.stream.Collectors;

/**
 * Global exception handler that maps exceptions to structured HTTP error responses.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles UsernameNotFoundException as a 404 Not Found response.
     *
     * @param ex the exception
     * @return a 404 error response
     */
    @ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<ErrorApi> handleUsernameNotFound(UsernameNotFoundException ex) {
        log.warn("Usuario no encontrado: {}", ex.getMessage());
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Handles BadCredentialsException as a 401 Unauthorized response.
     *
     * @param ex the exception
     * @return a 401 error response
     */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorApi> handleBadCredentials(BadCredentialsException ex) {
        log.warn("Intento de login con credenciales inválidas");
        return buildResponse(HttpStatus.UNAUTHORIZED, "Invalid credentials");
    }

    /**
     * Handles IllegalArgumentException as a 400 Bad Request response.
     *
     * @param ex the exception
     * @return a 400 error response
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorApi> handleIllegalArgument(IllegalArgumentException ex) {
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * Handles DeckNotFoundException as a 404 Not Found response.
     *
     * @param ex the exception
     * @return a 404 error response
     */
    @ExceptionHandler(DeckNotFoundException.class)
    public ResponseEntity<ErrorApi> handleDeckNotFound(DeckNotFoundException ex) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Handles MaxDecksReachedException as a 422 Unprocessable Entity response.
     *
     * @param ex the exception
     * @return a 422 error response
     */
    @ExceptionHandler(MaxDecksReachedException.class)
    public ResponseEntity<ErrorApi> handleMaxDecksReached(MaxDecksReachedException ex) {
        return buildResponse(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    /**
     * Handles DeckNameAlreadyExistsException as a 409 Conflict response.
     *
     * @param ex the exception
     * @return a 409 error response
     */
    @ExceptionHandler(DeckNameAlreadyExistsException.class)
    public ResponseEntity<ErrorApi> handleDeckNameConflict(DeckNameAlreadyExistsException ex) {
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    /**
     * Handles CardNotFoundException as a 404 Not Found response.
     *
     * @param ex the exception
     * @return a 404 error response
     */
    @ExceptionHandler(CardNotFoundException.class)
    public ResponseEntity<ErrorApi> handleCardNotFound(CardNotFoundException ex) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Handles NotYourTurnException as a 409 Conflict response.
     *
     * @param ex the exception
     * @return a 409 error response
     */
    @ExceptionHandler(NotYourTurnException.class)
    public ResponseEntity<ErrorApi> handleNotYourTurn(NotYourTurnException ex) {
        log.warn("Acción fuera de turno detectada: {}", ex.getMessage());
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InsufficientCreditsException.class)
    public ResponseEntity<ErrorApi> handleInsufficientCredits(InsufficientCreditsException ex) {
        return buildResponse(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(PackNotFoundException.class)
    public ResponseEntity<ErrorApi> handlePackNotFound(PackNotFoundException ex) {
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(FreePackNotAvailableException.class)
    public ResponseEntity<ErrorApi> handleFreePackNotAvailable(FreePackNotAvailableException ex) {
        return buildResponse(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    /**
     * Handles InvalidDeckException as a 422 Unprocessable Entity response
     * with the full list of rule violations so the client can display them.
     *
     * @param ex the exception carrying the validation issues
     * @return a 422 error response including the issues list
     */
    @ExceptionHandler(InvalidDeckException.class)
    public ResponseEntity<DeckValidationErrorResponse> handleInvalidDeck(InvalidDeckException ex) {
        DeckValidationErrorResponse body = DeckValidationErrorResponse.builder()
                .timestamp(Instant.now().toString())
                .status(HttpStatus.UNPROCESSABLE_ENTITY.value())
                .error(HttpStatus.UNPROCESSABLE_ENTITY.getReasonPhrase())
                .message("The deck does not meet the required rules")
                .issues(ex.getIssues())
                .build();
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(body);
    }

    /**
     * Handles bean validation failures as a 400 Bad Request response with field-level detail.
     *
     * @param ex the validation exception
     * @return a 400 error response listing all validation failures
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorApi> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        return buildResponse(HttpStatus.BAD_REQUEST, message);
    }

    /**
     * Handles ConstraintViolationException (e.g. @Min/@Max on request params) as a 400 Bad Request.
     *
     * @param ex the exception
     * @return a 400 error response listing the violated constraints
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorApi> handleConstraintViolation(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining(", "));
        return buildResponse(HttpStatus.BAD_REQUEST, message);
    }

    /**
     * Catch-all handler for unexpected exceptions, returning 500 Internal Server Error.
     *
     * @param ex the exception
     * @return a 500 error response
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorApi> handleGeneral(Exception ex) {
        log.error("Unhandled exception: {}", ex.getMessage(), ex);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");
    }

    private ResponseEntity<ErrorApi> buildResponse(HttpStatus status, String message) {
        ErrorApi error = ErrorApi.builder()
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .timestamp(Instant.now().toString())
                .build();
        return ResponseEntity.status(status).body(error);
    }
}
