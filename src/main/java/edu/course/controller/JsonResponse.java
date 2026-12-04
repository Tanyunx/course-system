package edu.course.controller;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * 统一的 JSON 响应写出工具：固定 code / message / data 三个顶层字段，
 * 统一 Content-Type 与 Cache-Control。只负责 HTTP 表现，不含业务判断。
 */
final class JsonResponse {

    static final String CODE_SUCCESS = "SUCCESS";
    static final String CODE_INVALID_CREDENTIALS = "INVALID_CREDENTIALS";
    static final String CODE_INVALID_PARAMETER = "INVALID_PARAMETER";
    static final String CODE_UNAUTHORIZED = "UNAUTHORIZED";
    static final String CODE_INTERNAL_ERROR = "INTERNAL_ERROR";

    private JsonResponse() {
    }

    /**
     * @param dataJson 已序列化好的 data 片段，null 表示 JSON null
     */
    static void write(HttpServletResponse response, int status, String code,
                      String message, String dataJson) throws IOException {
        if (response.isCommitted()) {
            return;
        }
        response.setStatus(status);
        response.setContentType("application/json; charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");

        String body = "{\"code\":" + Json.quote(code)
                + ",\"message\":" + Json.quote(message)
                + ",\"data\":" + (dataJson == null ? "null" : dataJson) + "}";

        response.getWriter().write(body);
    }

    static void success(HttpServletResponse response, String message, String dataJson)
            throws IOException {
        write(response, HttpServletResponse.SC_OK, CODE_SUCCESS, message, dataJson);
    }

    static void error(HttpServletResponse response, int status, String code, String message)
            throws IOException {
        write(response, status, code, message, null);
    }
}
