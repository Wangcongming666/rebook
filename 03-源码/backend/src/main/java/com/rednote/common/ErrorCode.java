package com.rednote.common;

/**
 * 全局业务错误码枚举
 */
public enum ErrorCode {
    BAD_REQUEST(40000, 400, "请求参数不合法"),
    SENSITIVE_WORD_HIT(40001, 400, "内容包含违规敏感词"),
    UNAUTHORIZED(40100, 401, "未登录或令牌已失效"),
    AUTH_FAILED(40101, 401, "用户名或密码错误"),
    FORBIDDEN(40300, 403, "无权执行该操作"),
    DATA_SCOPE_DENIED(40301, 403, "无权查看该范围数据"),
    NOT_FOUND(40400, 404, "资源不存在"),
    NOTE_NOT_FOUND(40401, 404, "笔记不存在"),
    CONFLICT(40900, 409, "资源状态冲突"),
    INVALID_STATE_TRANSITION(40901, 409, "当前状态不允许执行此流转"),
    CONCURRENT_MODIFICATION(40902, 409, "数据已被并发修改，请刷新后重试"),
    USERNAME_EXISTS(40903, 409, "用户名已被占用"),
    RATE_LIMITED(42900, 429, "操作过于频繁，请稍后再试"),
    INTERNAL_ERROR(50000, 500, "系统内部异常");

    private final int code;
    private final int httpStatus;
    private final String defaultMessage;

    ErrorCode(int code, int httpStatus, String defaultMessage) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }

    public int getCode() { return code; }
    public int getHttpStatus() { return httpStatus; }
    public String getDefaultMessage() { return defaultMessage; }
}
