package edu.course.controller;

import edu.course.dao.CourseDao;
import edu.course.model.Student;
import edu.course.service.CourseService;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * 登录控制层：解析表单参数、管理 Session、决定 HTTP 状态码并输出 JSON。
 * 不自行核对密码，也不直接访问 DAO，业务判断全部交给 CourseService。
 */
@WebServlet("/api/login")
public class LoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /** 会话最大不活动时间：30 分钟。 */
    private static final int SESSION_TIMEOUT_SECONDS = 1800;
    private static final String SESSION_ATTR_STUDENT_ID = "studentId";
    private static final String FORM_CONTENT_TYPE = "application/x-www-form-urlencoded";

    /** 按指南 8.1：字段初始化时完成 Service ← DAO 的装配。 */
    private final CourseService service = new CourseService(new CourseDao());

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        try {
            request.setCharacterEncoding("UTF-8");

            if (!isFormUrlEncoded(request) || request.getQueryString() != null) {
                rejectInvalidParameter(request, response);
                return;
            }

            String[] studentIds = request.getParameterValues("studentId");
            String[] passwords = request.getParameterValues("password");

            // 参数缺失、重复出现（数组长度不为 1）都视为请求内容无效。
            if (studentIds == null || studentIds.length != 1
                    || passwords == null || passwords.length != 1) {
                rejectInvalidParameter(request, response);
                return;
            }

            String studentId = studentIds[0];
            String password = passwords[0];

            if (isBlank(studentId) || isBlank(password)) {
                rejectInvalidParameter(request, response);
                return;
            }

            Student student = service.login(studentId, password);

            if (student == null) {
                // 学号不存在与密码错误统一返回同一结果，且不保留任何登录状态。
                invalidateExistingSession(request);
                JsonResponse.error(response, HttpServletResponse.SC_UNAUTHORIZED,
                        JsonResponse.CODE_INVALID_CREDENTIALS, "学号或密码错误");
                return;
            }

            // 登录成功：先使旧会话失效，再建立新会话。
            invalidateExistingSession(request);
            HttpSession session = request.getSession(true);
            session.setMaxInactiveInterval(SESSION_TIMEOUT_SECONDS);
            session.setAttribute(SESSION_ATTR_STUDENT_ID, student.studentId());

            String data = "{\"studentId\":" + Json.quote(student.studentId())
                    + ",\"studentName\":" + Json.quote(student.studentName()) + "}";
            JsonResponse.success(response, "登录成功", data);

        } catch (RuntimeException e) {
            // 未预期的内部异常（含数据库不可用）：不返回密码、堆栈或连接串。
            invalidateExistingSession(request);
            log("登录处理失败：" + Errors.describe(e));
            JsonResponse.error(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    JsonResponse.CODE_INTERNAL_ERROR, "服务器内部错误");
        }
    }

    /** 参数无效：400，并保证失败后没有有效登录状态。 */
    private void rejectInvalidParameter(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        invalidateExistingSession(request);
        JsonResponse.error(response, HttpServletResponse.SC_BAD_REQUEST,
                JsonResponse.CODE_INVALID_PARAMETER, "学号和密码参数无效");
    }

    /**
     * 只处理已存在的会话，绝不为检查身份而新建会话。
     */
    private void invalidateExistingSession(HttpServletRequest request) {
        HttpSession existing = request.getSession(false);
        if (existing != null) {
            try {
                existing.invalidate();
            } catch (IllegalStateException ignored) {
                // 会话已被容器回收，等同于已失效。
            }
        }
    }

    private boolean isFormUrlEncoded(HttpServletRequest request) {
        String contentType = request.getContentType();
        if (contentType == null) {
            return false;
        }
        int semicolon = contentType.indexOf(';');
        String mediaType = (semicolon >= 0 ? contentType.substring(0, semicolon) : contentType).trim();
        return FORM_CONTENT_TYPE.equalsIgnoreCase(mediaType);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
