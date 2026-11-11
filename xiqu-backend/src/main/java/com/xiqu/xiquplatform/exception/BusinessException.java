package com.xiqu.xiquplatform.exception;

/**
 * 业务异常
 * message 面向最终用户展示，禁止携带内部实现细节
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
