package com.familymenu.web.advice;

import com.familymenu.common.api.Result;
import com.familymenu.common.exception.BusinessException;
import com.familymenu.common.exception.ErrorCode;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理器，将各类异常统一转换为 {@link Result} 响应。
 * <p>
 * 统一使用 HTTP 200 返回，由响应体中的 code 表示业务结果，便于前端统一拦截处理。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 业务异常
     */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException ex) {
        log.warn("业务异常: code={}, message={}", ex.getCode(), ex.getMessage());
        return Result.fail(ex.getCode(), ex.getMessage());
    }

    /**
     * 请求体参数校验异常（@RequestBody + @Valid）
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleMethodArgumentNotValidException(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.warn("请求体参数校验失败: {}", message);
        return Result.fail(ErrorCode.PARAM_VALIDATION_ERROR, buildValidationMessage(message));
    }

    /**
     * 表单 / 查询参数绑定校验异常
     */
    @ExceptionHandler(BindException.class)
    public Result<Void> handleBindException(BindException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .collect(Collectors.joining("; "));
        log.warn("请求参数绑定校验失败: {}", message);
        return Result.fail(ErrorCode.PARAM_VALIDATION_ERROR, buildValidationMessage(message));
    }

    /**
     * 方法参数约束校验异常（@RequestParam / @PathVariable 上的约束注解）
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public Result<Void> handleConstraintViolationException(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.joining("; "));
        log.warn("参数约束校验失败: {}", message);
        return Result.fail(ErrorCode.PARAM_VALIDATION_ERROR, buildValidationMessage(message));
    }

    /**
     * 请求参数类型转换异常
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<Void> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException ex) {
        log.warn("请求参数类型转换失败: name={}, value={}", ex.getName(), ex.getValue());
        return Result.fail(ErrorCode.BAD_REQUEST, "参数类型错误: " + ex.getName());
    }

    /**
     * 缺少必填请求参数
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public Result<Void> handleMissingServletRequestParameterException(MissingServletRequestParameterException ex) {
        log.warn("缺少必填请求参数: {}", ex.getParameterName());
        return Result.fail(ErrorCode.BAD_REQUEST, "缺少必填参数: " + ex.getParameterName());
    }

    /**
     * 请求体格式错误（如 JSON 解析失败）
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<Void> handleHttpMessageNotReadableException(HttpMessageNotReadableException ex) {
        log.warn("请求体解析失败: {}", ex.getMessage());
        return Result.fail(ErrorCode.BAD_REQUEST, "请求体格式错误");
    }

    /**
     * 请求方法不支持
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result<Void> handleHttpRequestMethodNotSupportedException(HttpRequestMethodNotSupportedException ex) {
        log.warn("请求方法不支持: {}", ex.getMethod());
        return Result.fail(ErrorCode.METHOD_NOT_ALLOWED, "不支持的请求方法: " + ex.getMethod());
    }

    /**
     * 请求资源不存在
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public Result<Void> handleNoResourceFoundException(NoResourceFoundException ex) {
        log.warn("请求资源不存在: {}", ex.getResourcePath());
        return Result.fail(ErrorCode.NOT_FOUND);
    }

    /**
     * 上传文件超过大小限制
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex) {
        log.warn("上传文件超过大小限制: {}", ex.getMessage());
        return Result.fail(ErrorCode.FILE_TOO_LARGE);
    }

    /**
     * 未知系统异常兜底处理
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception ex) {
        log.error("系统未知异常", ex);
        return Result.fail(ErrorCode.SYSTEM_ERROR);
    }

    private String buildValidationMessage(String message) {
        return message == null || message.isBlank()
                ? ErrorCode.PARAM_VALIDATION_ERROR.getMessage()
                : message;
    }
}
