package edu.course.controller;

import edu.course.dao.CourseDao;
import edu.course.model.Course;
import edu.course.service.CourseService;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

/**
 * 课程查询控制层：只做会话校验、调用 Service、输出 JSON。
 * 过滤满员课程的规则在 Service 中，这里不做任何业务筛选。
 */
@WebServlet("/api/courses")
public class CourseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String SESSION_ATTR_STUDENT_ID = "studentId";

    /** 按指南 8.1：字段初始化时完成 Service ← DAO 的装配。 */
    private final CourseService service = new CourseService(new CourseDao());

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        try {
            if (!hasValidSession(request)) {
                JsonResponse.error(response, HttpServletResponse.SC_UNAUTHORIZED,
                        JsonResponse.CODE_UNAUTHORIZED, "请先登录");
                return;
            }

            List<Course> courses = service.getAvailableCourses();
            JsonResponse.success(response, "查询成功", toJsonArray(courses));

        } catch (RuntimeException e) {
            log("课程查询失败：" + Errors.describe(e));
            JsonResponse.error(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    JsonResponse.CODE_INTERNAL_ERROR, "服务器内部错误");
        }
    }

    /**
     * 只有会话存在且 studentId 是非空 String 才算已登录，
     * 这里使用 getSession(false)，不会为了检查身份创建新会话。
     */
    private boolean hasValidSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        Object value = session.getAttribute(SESSION_ATTR_STUDENT_ID);
        return value instanceof String && !((String) value).trim().isEmpty();
    }

    private String toJsonArray(List<Course> courses) {
        StringBuilder out = new StringBuilder();
        out.append('[');
        for (int i = 0; i < courses.size(); i++) {
            if (i > 0) {
                out.append(',');
            }
            Course course = courses.get(i);
            out.append('{')
                    .append("\"courseId\":").append(Json.quote(course.courseId())).append(',')
                    .append("\"courseName\":").append(Json.quote(course.courseName())).append(',')
                    .append("\"teacherName\":").append(Json.quote(course.teacherName())).append(',')
                    .append("\"credits\":").append(course.credits()).append(',')
                    .append("\"capacity\":").append(course.capacity()).append(',')
                    .append("\"remaining\":").append(course.remaining())
                    .append('}');
        }
        out.append(']');
        return out.toString();
    }
}
