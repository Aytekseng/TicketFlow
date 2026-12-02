package com.aytekaksu.ticketflow.exception;

import com.aytekaksu.ticketflow.dto.response.ApiError;
import lombok.extern.log4j.Log4j2;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;

@Log4j2
@ControllerAdvice
public class GlobalExceptionHandler {
    private ApiError buildApiError(String errorCode, String message){
        return ApiError.builder()
                .timestamp(LocalDateTime.now())
                .success(false)
                .errorCode(errorCode)
                .message(message)
                .build();
    }

    private ResponseEntity<Object> respond(ErrorCode errorCode, String message, HttpStatus status){
        return new ResponseEntity<>(buildApiError(errorCode.getCode(), message), status);
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Object> handleResourceNotFoundException(ResourceNotFoundException ex) {
        log.warn("Resource not found. Code: {}, Details: {}", ex.getErrorCode().getCode(), ex.getMessage());
        return respond(ex.getErrorCode(), ex.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(ResourceAlreadyExistsException.class)
    public ResponseEntity<Object> handleResourceAlreadyExistsException(ResourceAlreadyExistsException ex){
        log.warn("Resource already exists. Code: {}, Details: {}", ex.getErrorCode().getCode(), ex.getMessage());
        return respond(ex.getErrorCode(), ex.getMessage(), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<Object> handleValidationException(ValidationException ex){
        log.warn("Validation failed. Code: {}, Details: {}", ex.getErrorCode().getCode(), ex.getMessage());
        return respond(ex.getErrorCode(), ex.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(BusinessRuleViolationException.class)
    public ResponseEntity<Object> handleBusinessRuleViolationException(BusinessRuleViolationException ex){
        log.warn("Business rule violation. Code: {}, Details: {}", ex.getErrorCode().getCode(), ex.getMessage());
        return respond(ex.getErrorCode(), ex.getMessage(), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<Object> handleForbiddenException(ForbiddenException ex){
        log.warn("Forbidden action. Code: {}, Details: {}", ex.getErrorCode().getCode(), ex.getMessage());
        return respond(ex.getErrorCode(), ex.getMessage(), HttpStatus.FORBIDDEN);
    }

    // Thrown by @PreAuthorize when the user's role is not allowed for the endpoint
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleAccessDeniedException(AccessDeniedException ex){
        log.warn("Access denied by role check. Details: {}", ex.getMessage());
        return respond(ErrorCode.FORBIDDEN, ErrorCode.FORBIDDEN.getDefaultMessage(), HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Object> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex){
        String errorMessage = ex.getBindingResult().getAllErrors().get(0).getDefaultMessage();
        log.warn("Request validation failed. Details: {}", errorMessage);
        return respond(ErrorCode.VALIDATION_ERROR, errorMessage, HttpStatus.BAD_REQUEST);
    }

    // Malformed JSON or invalid enum value in the request body
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Object> handleHttpMessageNotReadableException(HttpMessageNotReadableException ex){
        log.warn("Unreadable request body. Details: {}", ex.getMessage());
        return respond(ErrorCode.VALIDATION_ERROR, "İstek gövdesi okunamadı veya geçersiz bir değer içeriyor.", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Object> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException ex){
        log.warn("Invalid path/query parameter: {}", ex.getName());
        return respond(ErrorCode.VALIDATION_ERROR, "Geçersiz parametre değeri: " + ex.getName(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex){
        log.warn("Upload size limit exceeded.");
        return respond(ErrorCode.VALIDATION_ERROR, "Dosya boyutu izin verilen sınırı (10MB) aşıyor.", HttpStatus.BAD_REQUEST);
    }

    // Database constraint violations (NOT NULL, UNIQUE, FK) - never expose raw SQL errors to the client
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleDataIntegrityViolationException(DataIntegrityViolationException ex){
        log.error("Data integrity violation.", ex);
        return respond(ErrorCode.DATA_INTEGRITY_VIOLATION, ErrorCode.DATA_INTEGRITY_VIOLATION.getDefaultMessage(), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Object> handleNoResourceFoundException(NoResourceFoundException ex){
        return respond(ErrorCode.RESOURCE_NOT_FOUND, ErrorCode.RESOURCE_NOT_FOUND.getDefaultMessage(), HttpStatus.NOT_FOUND);
    }

    // Fallback: any unexpected error returns a safe, generic message
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpectedException(Exception ex){
        log.error("Unexpected error.", ex);
        return respond(ErrorCode.INTERNAL_ERROR, ErrorCode.INTERNAL_ERROR.getDefaultMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
