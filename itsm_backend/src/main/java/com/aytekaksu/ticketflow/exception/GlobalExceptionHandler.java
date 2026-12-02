package com.aytekaksu.ticketflow.exception;

import com.aytekaksu.ticketflow.dto.response.ApiError;
import lombok.extern.log4j.Log4j2;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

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

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Object> handleResourceNotFoundException(ResourceNotFoundException ex) {
        log.error("ERROR: Resource not found exception triggered. Code: {}, Details: {}", ex.getErrorCode().getCode(), ex.getMessage());
        return new ResponseEntity<>(buildApiError(ex.getErrorCode().getCode(), ex.getMessage()), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(ResourceAlreadyExistsException.class)
    public ResponseEntity<Object> handleResourceAlreadyExistsException(ResourceAlreadyExistsException ex){
        log.warn("WARN: Resoure already exists exception triggered. Code: {}, Details: {}", ex.getErrorCode().getCode(), ex.getMessage());
        return new ResponseEntity<>(buildApiError(ex.getErrorCode().getCode(), ex.getMessage()),HttpStatus.CONFLICT);
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<Object> handleValidationException(ValidationException ex){
        log.error("ERROR: Validation exception triggered. Code: {}, Details: {}", ex.getErrorCode().getCode(), ex.getMessage());
        return new ResponseEntity<>(buildApiError(ex.getErrorCode().getCode(), ex.getMessage()),HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(BusinessRuleViolationException.class)
    public ResponseEntity<Object> handleBusinessRuleViolationException(BusinessRuleViolationException ex){
        log.error("ERROR: Business rule violation exception triggered. Code: {}, Details: {}", ex.getErrorCode().getCode(), ex.getMessage());
        return new ResponseEntity<>(buildApiError(ex.getErrorCode().getCode(), ex.getMessage()),HttpStatus.CONFLICT);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Object> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex){
        String errorMessage = ex.getBindingResult().getAllErrors().get(0).getDefaultMessage();
        log.error("ERROR: Method argument not valid exception triggered. Details: {}", errorMessage);
        return new ResponseEntity<>(buildApiError(ErrorCode.VALIDATION_ERROR.getCode(), errorMessage), HttpStatus.BAD_REQUEST);
    }

}
