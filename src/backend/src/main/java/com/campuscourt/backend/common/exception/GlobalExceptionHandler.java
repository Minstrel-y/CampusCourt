
package com.campuscourt.backend.common.exception;

import com.campuscourt.backend.common.result.Result;
import com.campuscourt.backend.court.exception.CourtNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {


    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> handleException(
            Exception e) {

        // 调试阶段：输出真实异常
        e.printStackTrace();

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Result.failure(500, "服务器内部错误"));
    }


    @ExceptionHandler(CourtNotFoundException.class)
    public ResponseEntity<Result<Void>> handleCourtNotFound(CourtNotFoundException e) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Result.failure(404, e.getMessage()));
    }

    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public ResponseEntity<Result<Void>> handleBusinessStatus(org.springframework.web.server.ResponseStatusException e) {

        int status = e.getStatusCode().value();

        return ResponseEntity
                .status(e.getStatusCode())
                .body(Result.failure(status,
                        e.getReason() == null
                                ? "请求处理失败"
                                : e.getReason()));
    }

    @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
    public ResponseEntity<Result<Void>> handleValidation(org.springframework.web.bind.MethodArgumentNotValidException e) {

        String message = e.getBindingResult()
                .getFieldErrors()
                .stream()
                .findFirst()
                .map(error -> error.getDefaultMessage())
                .orElse("请求参数不合法");

        return ResponseEntity
                .badRequest()
                .body(Result.failure(400, message));
    }

}
