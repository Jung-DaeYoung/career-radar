package com.careerradar.common;

import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ApiResponse<Void>> handle(ApiException e) {
        return ResponseEntity.status(e.status()).body(ApiResponse.fail(e.code(), e.getMessage(), e.details()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiResponse<Void>> handle(MethodArgumentNotValidException e) {
        Map<String, String> fields = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> fields.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return ResponseEntity.badRequest().body(ApiResponse.fail("VALIDATION_ERROR", "입력값을 확인해 주세요.", fields));
    }

    @ExceptionHandler({DataIntegrityViolationException.class, org.hibernate.exception.ConstraintViolationException.class})
    ResponseEntity<ApiResponse<Void>> handleConflict(Exception e) {
        if (isUniqueKeyViolation(e)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.fail("DUPLICATE", "이미 등록된 항목입니다.", null));
        }
        return handle(e); // FK / NOT NULL / PK races are server-side problems: log + 500
    }

    /** MySQL 1062 on a named unique key (uk_*), not on PRIMARY. */
    private static boolean isUniqueKeyViolation(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof java.sql.SQLException sql && sql.getErrorCode() == 1062) {
                return sql.getMessage() != null && sql.getMessage().contains("uk_");
            }
        }
        return false;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiResponse<Void>> handle(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(ApiResponse.fail("BAD_REQUEST", "요청 본문을 읽을 수 없습니다.", null));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ApiResponse<Void>> handle(NoResourceFoundException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.fail("NOT_FOUND", "요청한 경로가 없습니다.", null));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiResponse<Void>> handle(Exception e) {
        // Spring MVC client errors (405, 415, missing/mismatched params...) keep their own 4xx status
        if (e instanceof ErrorResponse er && er.getStatusCode().is4xxClientError()) {
            return ResponseEntity.status(er.getStatusCode()).body(ApiResponse.fail("BAD_REQUEST", "잘못된 요청입니다.", null));
        }
        // log type + message only; request bodies may hold personal data
        log.error("Unhandled {}: {}", e.getClass().getName(), e.getMessage());
        return ResponseEntity.internalServerError().body(ApiResponse.fail("INTERNAL_ERROR", "서버 오류가 발생했습니다.", null));
    }
}
