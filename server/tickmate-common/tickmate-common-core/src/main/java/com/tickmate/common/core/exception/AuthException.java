package com.tickmate.common.core.exception;

import com.tickmate.common.core.http.HttpStatus;
import lombok.Getter;

/**
 * 认证异常类
 *
 * @author hguanchao
 */
public class AuthException extends RuntimeException {
    /** 对应的 HTTP 状态码，由全局异常处理器写入响应状态 */
    @Getter
    private final HttpStatus httpStatus;

    /**
     * 使用默认未授权状态构造认证异常
     *
     * @param message 异常提示
     */
    public AuthException(String message) {
        super(message);
        this.httpStatus = HttpStatus.UN_AUTHORIZED;
    }

    /**
     * 按指定状态码构造认证异常，提示取状态码的默认描述
     *
     * @param httpStatus HTTP 状态码
     */
    public AuthException(HttpStatus httpStatus) {
        super(httpStatus.getMessage());
        this.httpStatus = httpStatus;
    }

    /**
     * 按指定状态码与提示构造认证异常
     *
     * @param httpStatus HTTP 状态码
     * @param message    异常提示
     */
    public AuthException(HttpStatus httpStatus, String message) {
        super(message);
        this.httpStatus = httpStatus;
    }

    /**
     * 按指定状态码包装底层异常
     *
     * @param httpStatus HTTP 状态码
     * @param cause      引发该异常的底层异常
     */
    public AuthException(HttpStatus httpStatus, Throwable cause) {
        super(cause);
        this.httpStatus = httpStatus;
    }

    /**
     * 使用默认未授权状态包装底层异常
     *
     * @param cause 引发该异常的底层异常
     */
    public AuthException(Throwable cause) {
        super(cause);
        this.httpStatus = HttpStatus.UN_AUTHORIZED;
    }

    /**
     * 认证异常属于可预期的业务分支，不采集堆栈以降低性能开销
     *
     * @return 当前异常对象本身
     */
    @Override
    public Throwable fillInStackTrace() {
        return this;
    }
}
