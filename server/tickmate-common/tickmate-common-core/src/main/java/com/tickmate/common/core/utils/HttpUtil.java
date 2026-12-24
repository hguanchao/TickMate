package com.tickmate.common.core.utils;

import com.tickmate.common.core.exception.UtilException;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Http工具类
 *
 * @author hguanchao
 */
public final class HttpUtil {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);
    private static final String CONTENT_TYPE = "Content-Type";
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private HttpUtil() {
    }

    /**
     * GET 请求
     *
     * @param url 请求地址
     * @return 响应内容
     */
    public static String get(String url) {
        return get(url, null);
    }

    /**
     * GET 请求
     *
     * @param url     请求地址
     * @param headers 请求头
     * @return 响应内容
     */
    public static String get(String url, Map<String, String> headers) {
        return execute("GET", url, null, headers);
    }

    /**
     * POST 请求
     *
     * @param url  请求地址
     * @param body 请求体
     * @return 响应内容
     */
    public static String post(String url, String body) {
        return post(url, body, null);
    }

    /**
     * POST 请求
     *
     * @param url     请求地址
     * @param body    请求体
     * @param headers 请求头
     * @return 响应内容
     */
    public static String post(String url, String body, Map<String, String> headers) {
        return execute("POST", url, body, headers);
    }

    /**
     * POST JSON 请求
     *
     * @param url  请求地址
     * @param body 请求对象
     * @return 响应内容
     */
    public static String postJson(String url, Object body) {
        return postJson(url, body, null);
    }

    /**
     * POST JSON 请求
     *
     * @param url     请求地址
     * @param body    请求对象
     * @param headers 请求头
     * @return 响应内容
     */
    public static String postJson(String url, Object body, Map<String, String> headers) {
        Map<String, String> requestHeaders = new LinkedHashMap<>();
        requestHeaders.put(CONTENT_TYPE, "application/json;charset=UTF-8");
        if (headers != null) {
            requestHeaders.putAll(headers);
        }
        return execute("POST", url, body == null ? null : JsonUtil.toJson(body), requestHeaders);
    }

    /**
     * POST 表单请求
     *
     * @param url    请求地址
     * @param params 表单参数
     * @return 响应内容
     */
    public static String postForm(String url, Map<String, String> params) {
        String body = params == null ? "" : params.entrySet().stream()
                .map(item -> URLEncoder.encode(StrUtil.toStr(item.getKey()), StandardCharsets.UTF_8)
                        + "=" + URLEncoder.encode(StrUtil.toStr(item.getValue()), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        return post(url, body, Map.of(CONTENT_TYPE, "application/x-www-form-urlencoded;charset=UTF-8"));
    }

    /**
     * 发送 HTTP 请求
     *
     * @param method  请求方法
     * @param url     请求地址
     * @param body    请求体，可为空
     * @param headers 请求头，可为空
     * @return 响应对象
     */
    public static HttpResponse<String> request(String method, String url, String body, Map<String, String> headers) {
        String requestMethod = StrUtil.isBlank(method) ? "GET" : method.toUpperCase();
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .method(requestMethod, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        if (headers != null) {
            headers.forEach((name, value) -> {
                if (StrUtil.isNotBlank(name) && value != null) {
                    builder.header(name, value);
                }
            });
        }
        try {
            return CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new UtilException("HTTP请求被中断", e);
        } catch (IOException | IllegalArgumentException e) {
            throw new UtilException("HTTP请求失败: " + url, e);
        }
    }

    /**
     * 执行 HTTP 请求并校验状态码：非 2xx 一律抛出 UtilException（带上状态码与响应体便于排查）
     *
     * @param method  请求方法（GET/POST 等）
     * @param url     请求地址
     * @param body    请求体，可为空
     * @param headers 自定义请求头，可为空
     * @return 2xx 响应的响应体字符串
     */
    private static String execute(String method, String url, String body, Map<String, String> headers) {
        HttpResponse<String> response = request(method, url, body, headers);
        // 非 2xx 统一视为失败，把状态码与响应体带进异常便于排查
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new UtilException("HTTP请求失败, status={}, body={}", response.statusCode(), response.body());
        }
        return response.body();
    }
}
