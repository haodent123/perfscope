package com.perfscope.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.util.Map;
import java.util.UUID;

@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> handleRuntimeException(RuntimeException e) {
        String traceId = UUID.randomUUID().toString().substring(0, 8);
        log.error("[Perfscope] Unhandled exception, traceId={}", traceId, e);
        return ResponseEntity.status(500)
            .body(Map.of("error", "Internal server error", "traceId", traceId));
    }
}
