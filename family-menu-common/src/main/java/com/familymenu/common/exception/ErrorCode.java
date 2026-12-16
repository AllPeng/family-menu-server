package com.familymenu.common.exception;

import lombok.Getter;

/**
 * 统一错误码。
 * <p>
 * 200 表示成功；4xx/5xx 用于通用 HTTP 语义错误；1000 以上预留给业务错误码。
 */
@Getter
public enum ErrorCode {

    /**
     * 成功
     */
    SUCCESS(200, "success"),

    /**
     * 请求参数错误
     */
    BAD_REQUEST(400, "请求参数错误"),

    /**
     * 未认证或登录已过期
     */
    UNAUTHORIZED(401, "未认证或登录已过期"),

    /**
     * 无访问权限
     */
    FORBIDDEN(403, "无访问权限"),

    /**
     * 请求资源不存在
     */
    NOT_FOUND(404, "请求资源不存在"),

    /**
     * 请求方法不支持
     */
    METHOD_NOT_ALLOWED(405, "请求方法不支持"),

    /**
     * 参数校验失败
     */
    PARAM_VALIDATION_ERROR(422, "参数校验失败"),

    /**
     * 系统内部错误
     */
    SYSTEM_ERROR(500, "系统内部错误"),

    /**
     * 业务处理失败（业务错误码起点，具体业务错误码从 1000 起递增）
     */
    BUSINESS_ERROR(1000, "业务处理失败");

    private final int code;

    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
