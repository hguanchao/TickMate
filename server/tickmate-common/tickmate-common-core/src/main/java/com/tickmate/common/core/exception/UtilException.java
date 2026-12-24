package com.tickmate.common.core.exception;


import com.tickmate.common.core.utils.StrUtil;

/**
 * 工具异常类
 *
 * @author hguanchao
 */
public class UtilException extends RuntimeException {

    /**
     * 包装底层异常，提示中附带异常类名与原始消息
     *
     * @param e 底层异常
     */
    public UtilException(Throwable e) {
        super(StrUtil.format("{}: {}", e.getClass().getSimpleName(), e.getMessage()), e);
    }

    /**
     * 按指定提示构造工具异常
     *
     * @param message 异常提示
     */
    public UtilException(String message) {
        super(message);
    }

    /**
     * 按 {占位符} 模板格式化提示后构造工具异常
     *
     * @param messageTemplate 提示模板，例如 "HTTP请求失败: {}"
     * @param params          模板参数
     */
    public UtilException(String messageTemplate, Object... params) {
        super(StrUtil.format(messageTemplate, params));
    }

    /**
     * 按指定提示与底层异常构造工具异常
     *
     * @param message   异常提示
     * @param throwable 底层异常
     */
    public UtilException(String message, Throwable throwable) {
        super(message, throwable);
    }

    /**
     * 完整指定异常信息与抑制/堆栈开关构造工具异常
     *
     * @param message            异常提示
     * @param throwable          底层异常
     * @param enableSuppression  是否启用异常抑制
     * @param writableStackTrace 是否写入堆栈信息
     */
    public UtilException(String message, Throwable throwable, boolean enableSuppression, boolean writableStackTrace) {
        super(message, throwable, enableSuppression, writableStackTrace);
    }

    /**
     * 按模板格式化提示并包装底层异常
     *
     * @param throwable       底层异常
     * @param messageTemplate 提示模板
     * @param params          模板参数
     */
    public UtilException(Throwable throwable, String messageTemplate, Object... params) {
        super(StrUtil.format(messageTemplate, params), throwable);
    }
}
