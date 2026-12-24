package com.tickmate.common.web.handler;

import com.tickmate.common.core.exception.AuthException;
import com.tickmate.common.core.exception.ServiceException;
import com.tickmate.common.core.exception.UtilException;
import com.tickmate.common.core.http.R;
import com.tickmate.common.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 全局异常处理
 *
 * @author hguanchao
 */
@Slf4j
@RestControllerAdvice
public class ExceptionAdviceHandler {

    /**
     * 处理缺少必填请求参数异常
     *
     * @param e 异常
     * @return 400 统一失败响应
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<String> handleError(MissingServletRequestParameterException e) {
        log.warn("缺少必要的请求参数：{}", e.getMessage());
        String message = String.format("缺少参数: %s", e.getParameterName());
        return R.fail(HttpStatus.BAD_REQUEST.value(), message);
    }

    /**
     * 处理请求参数类型不匹配异常
     *
     * @param e 异常
     * @return 400 统一失败响应
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<String> handleError(MethodArgumentTypeMismatchException e) {
        log.warn("请求参数格式错误：{}", e.getMessage());
        String message = String.format("参数格式错误: %s", e.getName());
        return R.fail(HttpStatus.BAD_REQUEST.value(), message);
    }

    /**
     * 处理 @RequestBody 参数校验失败异常
     *
     * @param e 异常
     * @return 400 统一失败响应，提示取字段校验信息
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<String> handleError(MethodArgumentNotValidException e) {
        log.warn("请求参数验证失败：{}", e.getMessage());
        return handleError(e.getBindingResult());
    }

    /**
     * 处理表单/查询参数绑定失败异常
     *
     * @param e 异常
     * @return 400 统一失败响应，提示取字段校验信息
     */
    @ExceptionHandler(BindException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<String> handleError(BindException e) {
        log.warn("请求去参数绑定失败：{}", e.getMessage());
        return handleError(e.getBindingResult());
    }

    /**
     * 处理方法参数上的约束校验失败异常
     *
     * @param e 异常
     * @return 400 统一失败响应，多条校验提示用斜杠拼接
     */
    @ExceptionHandler(ConstraintViolationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<String> handleError(ConstraintViolationException e) {
        log.warn("请求参数验证失败：{}", e.getMessage());
        Set<ConstraintViolation<?>> violations = e.getConstraintViolations();
        String message = violations.stream().map(ConstraintViolation::getMessage).collect(Collectors.joining("/"));
        return R.fail(HttpStatus.BAD_REQUEST.value(), message);
    }

    /**
     * 处理请求体无法读取（如 JSON 格式错误）异常
     *
     * @param e 异常
     * @return 400 统一失败响应
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public R<String> handleError(HttpMessageNotReadableException e) {
        String message = e.getMessage();
        if (StrUtil.isNotBlank(message)) {
            log.error("消息不能读取：{}", message);
            message = message.split(":")[0];
        }
        return R.fail(HttpStatus.BAD_REQUEST.value(), message);
    }

    /**
     * 处理请求方法不支持异常
     *
     * @param e 异常
     * @return 405 统一失败响应
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseStatus(HttpStatus.METHOD_NOT_ALLOWED)
    public R<String> handleError(HttpRequestMethodNotSupportedException e) {
        log.error("不支持当前请求方法：{}", e.getMessage());
        return R.fail(HttpStatus.METHOD_NOT_ALLOWED.value(), e.getMessage());
    }

    /**
     * 处理请求媒体类型不支持异常
     *
     * @param e 异常
     * @return 415 统一失败响应
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    @ResponseStatus(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
    public R<String> handleError(HttpMediaTypeNotSupportedException e) {
        log.error("不支持当前请求方式：{}", e.getMessage());
        return R.fail(HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(), e.getMessage());
    }

    /**
     * 处理未找到接口的 404 异常
     *
     * @param e 异常
     * @return 404 统一失败响应
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public R handleError(NoHandlerFoundException e) {
        log.error("404 API请求未找到：{} {}", e.getRequestURL(), e.getMessage());
        return R.fail(HttpStatus.NOT_FOUND.value(), "404 请求未找到");
    }

    /**
     * 处理业务异常，响应状态码取异常自带的状态码
     *
     * @param e        业务异常
     * @param response Servlet 响应，用于设置 HTTP 状态码
     * @return 统一失败响应
     */
    @ExceptionHandler(ServiceException.class)
    public R<String> handleError(ServiceException e, HttpServletResponse response) {
        response.setStatus(e.getHttpStatus().getCode());
        log.warn("===> 业务异常：{}", e.getMessage());
        return R.fail(e.getHttpStatus(), e.getMessage());
    }

    /**
     * 处理工具类异常
     *
     * @param e 异常
     * @return 500 统一失败响应
     */
    @ExceptionHandler(UtilException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public R<String> handleError(UtilException e) {
        log.error("===> 处理异常：{}", e.getMessage(), e);
        return R.fail(e.getMessage());
    }

    /**
     * 处理认证异常，响应状态码取异常自带的状态码（401 未登录 / 403 无权限）
     *
     * @param e        认证异常
     * @param response Servlet 响应，用于设置 HTTP 状态码
     * @return 统一失败响应
     */
    @ExceptionHandler(AuthException.class)
    public R<String> handleError(AuthException e, HttpServletResponse response) {
        // 登录失效是 401、权限不足是 403，不能统一压成 401 让前端误判成掉线
        response.setStatus(e.getHttpStatus().getCode());
        log.warn("===> 认证异常：{}", e.getMessage());
        return R.fail(e.getHttpStatus(), e.getMessage());
    }

    /**
     * 兜底处理未被前面分支捕获的所有异常
     *
     * @param e 异常
     * @return 500 统一失败响应，不向前端暴露内部异常细节
     */
    @ExceptionHandler(Throwable.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public R<String> handleError(Throwable e) {
        log.error("===> 服务器异常：{}", e.getMessage(), e);
        return R.fail(HttpStatus.INTERNAL_SERVER_ERROR.value(), "服务器内部错误");
    }

    private R<String> handleError(BindingResult result) {
        FieldError fieldError = result.getFieldError();
        if (fieldError != null) {
            String message = String.format("%s：%s", fieldError.getField(), fieldError.getDefaultMessage());
            return R.fail(HttpStatus.BAD_REQUEST.value(), message);
        }
        ObjectError globalError = result.getGlobalError();
        String message = globalError == null ? "参数校验失败" : globalError.getDefaultMessage();
        return R.fail(HttpStatus.BAD_REQUEST.value(), message);
    }
}
