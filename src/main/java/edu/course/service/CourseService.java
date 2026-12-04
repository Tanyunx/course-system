package edu.course.service;

import edu.course.dao.CourseDao;
import edu.course.model.Course;
import edu.course.model.Student;
import edu.course.model.StudentAccount;

import java.util.ArrayList;
import java.util.List;

/**
 * 业务逻辑层：验证学生身份、筛选可选课程。
 * 不引用任何 Servlet/HTTP/Session 对象，也不维护用户会话。
 */
public class CourseService {

    private final CourseDao dao;

    /**
     * 默认装配：由业务层自行创建 DAO。
     * 这样控制层只需要认识 Service，不必引用 DAO 包，
     * 保证依赖方向严格是 Controller → Service → DAO。
     */
    public CourseService() {
        this(new CourseDao());
    }

    /**
     * 接受非 null 的 DAO 实例作为依赖，便于替换实现或测试。
     */
    public CourseService(CourseDao dao) {
        if (dao == null) {
            throw new IllegalArgumentException("CourseDao 实例不能为 null");
        }
        this.dao = dao;
    }

    /**
     * 校验学号与密码。
     *
     * @return 校验通过时返回不含密码的 Student，失败返回 null
     */
    public Student login(String studentId, String password) {
        if (isBlank(studentId) || isBlank(password)) {
            return null;
        }

        StudentAccount account = dao.findStudentById(studentId);
        if (account == null) {
            return null;
        }
        // 原始字符串精确比较，不转大小写、不裁剪空格。
        if (!account.password().equals(password)) {
            return null;
        }
        return new Student(account.studentId(), account.studentName());
    }

    /**
     * 只保留剩余名额大于 0 的课程，顺序沿用 DAO 给出的课程编号升序。
     */
    public List<Course> getAvailableCourses() {
        List<Course> all = dao.findAllCourses();
        List<Course> available = new ArrayList<>(all.size());
        for (Course course : all) {
            if (course.remaining() > 0) {
                available.add(course);
            }
        }
        return List.copyOf(available);
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
