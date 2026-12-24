package com.tickmate.common.core.exception;

import com.tickmate.common.core.http.HttpStatus;
import lombok.Getter;

/**
 * 业务异常类
 *
 * @author hguanchao
 */
public class ServiceException extends RuntimeException {
    /** 对应的 HTTP 状态码，由全局异常处理器写入响应状态 */
    @Getter
    private final HttpStatus httpStatus;

    /**
     * 使用默认业务异常状态构造业务异常
     *
     * @param message 业务提示
     */
    public ServiceException(String message) {
        super(message);
        this.httpStatus = HttpStatus.BAD_REQUEST;
    }

    /**
     * 按指定状态码构造业务异常，提示取状态码的默认描述
     *
     * @param httpStatus HTTP 状态码
     */
    public ServiceException(HttpStatus httpStatus) {
        super(httpStatus.getMessage());
        this.httpStatus = httpStatus;
    }

    /**
     * 按指定状态码与提示构造业务异常
     *
     * @param httpStatus HTTP 状态码
     * @param message    业务提示
     */
    public ServiceException(HttpStatus httpStatus, String message) {
        super(message);
        this.httpStatus = httpStatus;
    }

    /**
     * 按指定状态码包装底层异常
     *
     * @param httpStatus HTTP 状态码
     * @param cause      引发该异常的底层异常
     */
    public ServiceException(HttpStatus httpStatus, Throwable cause) {
        super(cause);
        this.httpStatus = httpStatus;
    }

    /**
     * 使用默认业务异常状态包装底层异常
     *
     * @param cause 引发该异常的底层异常
     */
    public ServiceException(Throwable cause) {
        super(cause);
        this.httpStatus = HttpStatus.BAD_REQUEST;
    }

    /**
     * 业务异常属于可预期的业务分支，不采集堆栈以降低性能开销
     *
     * @return 当前异常对象本身
     */
    @Override
    public Throwable fillInStackTrace() {
        return this;
    }
}
