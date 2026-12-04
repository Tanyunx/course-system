package edu.course.controller;

/**
 * 控制层内部的异常描述工具，用于服务端日志。
 * 只输出异常类型与消息，不输出堆栈、请求参数或连接凭证。
 */
final class Errors {

    private static final int MAX_DEPTH = 6;

    private Errors() {
    }

    static String describe(Throwable error) {
        StringBuilder out = new StringBuilder();
        Throwable current = error;
        int depth = 0;
        while (current != null && depth < MAX_DEPTH) {
            if (depth > 0) {
                out.append(" <- ");
            }
            out.append(current.getClass().getSimpleName());
            String message = current.getMessage();
            if (message != null && !message.isEmpty()) {
                out.append(": ").append(message);
            }
            current = current.getCause();
            depth++;
        }
        return out.toString();
    }
}
