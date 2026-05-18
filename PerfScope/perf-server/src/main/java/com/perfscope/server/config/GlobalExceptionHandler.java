package com.perfscope.server.config;

import com.perfscope.server.model.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> handleException(Exception e) {
        String traceId = UUID.randomUUID().toString();
        log.error("[Perfscope] Unhandled exception, traceId={}", traceId, e);
        return ApiResponse.error(500, "Internal server error. TraceId: " + traceId);
    }
}
