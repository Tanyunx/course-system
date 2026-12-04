package edu.course.dao;

import edu.course.model.Course;
import edu.course.model.StudentAccount;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 数据访问层：只负责连接数据库、执行 SQL、映射结果集和释放资源。
 * 不含任何登录校验或“可选课程”筛选规则，这些属于 Service 的职责。
 */
public class CourseDao {

    /** 统一连接配置，由启动 Tomcat 的进程环境变量提供。 */
    private static final String ENV_DB_URL = "COURSE_DB_URL";
    private static final String ENV_DB_USER = "COURSE_DB_USER";
    private static final String ENV_DB_PASSWORD = "COURSE_DB_PASSWORD";

    private static final String SQL_FIND_STUDENT_BY_ID =
            "SELECT student_id, student_name, password FROM student WHERE student_id = ?";

    private static final String SQL_FIND_ALL_COURSES =
            "SELECT course_id, course_name, teacher_name, credits, capacity, remaining "
                    + "FROM course ORDER BY course_id ASC";

    /**
     * 显式加载数据库驱动。
     * 容器可能在 Web 应用启动前就初始化了 DriverManager（例如为防类加载器泄漏），
     * 此时放在 WEB-INF/lib 中的驱动不会通过 SPI 自动注册，必须在这里主动加载一次。
     */
    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(
                    "未找到 MySQL JDBC 驱动，请确认 mysql-connector-j 已打入 WEB-INF/lib");
        }
    }

    /**
     * 保持 public 无参构造。连接推迟到真正查询时才建立，
     * 构造过程不访问、不清空、不重建数据库。
     */
    public CourseDao() {
    }

    /**
     * 按完整学号精确匹配查询实验账号。
     *
     * @param studentId 学号，null 或空字符串直接返回 null
     * @return 包含密码字段的实验账号，找不到返回 null
     */
    public StudentAccount findStudentById(String studentId) {
        if (studentId == null || studentId.isEmpty()) {
            return null;
        }

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_STUDENT_BY_ID)) {

            statement.setString(1, studentId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }
                StudentAccount account = new StudentAccount(
                        resultSet.getString("student_id"),
                        resultSet.getString("student_name"),
                        resultSet.getString("password"));

                // 数据库排序规则可能忽略大小写或尾部空格，这里再做一次原始字符串的精确校验。
                if (!account.studentId().equals(studentId)) {
                    return null;
                }
                return account;
            }
        } catch (SQLException e) {
            throw new DatabaseAccessException("查询学生账号失败", e);
        }
    }

    /**
     * 查询全部课程（包含已满员的课程），按课程编号升序。
     *
     * @return 课程列表，无数据时返回空列表，不返回 null
     */
    public List<Course> findAllCourses() {
        List<Course> courses = new ArrayList<>();

        try (Connection connection = openConnection();
             PreparedStatement statement = connection.prepareStatement(SQL_FIND_ALL_COURSES);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                courses.add(new Course(
                        resultSet.getString("course_id"),
                        resultSet.getString("course_name"),
                        resultSet.getString("teacher_name"),
                        resultSet.getInt("credits"),
                        resultSet.getInt("capacity"),
                        resultSet.getInt("remaining")));
            }
        } catch (SQLException e) {
            throw new DatabaseAccessException("查询课程列表失败", e);
        }

        // 返回不可修改的副本，避免调用方改动内部数据。
        return List.copyOf(courses);
    }

    /**
     * 每次业务查询建立一条新的物理连接，请求之间不共享 Connection/Statement/ResultSet。
     */
    private Connection openConnection() throws SQLException {
        String url = readEnv(ENV_DB_URL);
        if (url == null) {
            throw new DatabaseAccessException("缺少数据库连接配置：环境变量 " + ENV_DB_URL + " 未设置");
        }

        String user = readEnv(ENV_DB_USER);
        String password = readEnv(ENV_DB_PASSWORD);

        if (user == null) {
            // 数据库不需要单独用户名时，按 URL 中的配置连接。
            return DriverManager.getConnection(url);
        }
        try {
            return DriverManager.getConnection(url, user, password == null ? "" : password);
        } catch (SQLException e) {
            // 只报告连接失败这一事实，不带出连接串或口令。
            throw new DatabaseAccessException("数据库连接失败，请检查 " + ENV_DB_URL + " 及相关配置", e);
        }
    }

    private String readEnv(String name) {
        String value = System.getenv(name);
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
