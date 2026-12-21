package com.hmdp.config;

import com.hmdp.dto.Result;
import com.hmdp.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.server.ResponseStatusException;

@Slf4j
@RestControllerAdvice
public class WebExceptionAdvice {

    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e) {
        return Result.fail(e.getMessage());
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Result<Void>> rejected(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(Result.fail(error.getReason()));
    }

    @ExceptionHandler({TypeMismatchException.class, HttpMessageNotReadableException.class,
            ServletRequestBindingException.class, HandlerMethodValidationException.class,
            MissingServletRequestPartException.class, MethodArgumentNotValidException.class})
    public ResponseEntity<Result<Void>> invalid() {
        return ResponseEntity.badRequest().body(Result.fail("请检查请求参数"));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Result<Void>> tooLarge() {
        return ResponseEntity.status(413).body(Result.fail("文件过大"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Void>> unexpected(Exception error) {
        if (error instanceof ErrorResponse mvc && mvc.getStatusCode().is4xxClientError()) {
            var response = ResponseEntity.status(mvc.getStatusCode()).headers(mvc.getHeaders());
            // 客户端拒绝所有可用的响应格式时，不能再强行序列化 JSON。
            if (mvc.getStatusCode().value() == 406) return response.build();
            String message = switch (mvc.getStatusCode().value()) {
                case 404 -> "资源不存在";
                case 405 -> "请求方法不支持";
                case 415 -> "请求内容类型不支持";
                default -> "请检查请求";
            };
            return response.body(Result.fail(message));
        }
        log.error("请求失败 type={} stack={}", error.getClass().getName(),
                java.util.Arrays.toString(error.getStackTrace()));
        return ResponseEntity.internalServerError().body(Result.fail("服务暂不可用"));
    }
}