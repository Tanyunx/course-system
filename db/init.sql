-- =====================================================================
--  高校选课系统 —— 数据库初始化脚本
--  数据库产品：MySQL 8.0（InnoDB / utf8mb4）
--
--  执行方式（用有建库权限的账号，例如 root）：
--      mysql -u root -p < db/init.sql
--
--  执行顺序：先执行本文件，再执行 create-app-user.sql 创建应用专用账号。
--
--  重复执行说明：
--      本脚本可重复执行。建库建表使用 IF NOT EXISTS；
--      数据使用 INSERT ... ON DUPLICATE KEY UPDATE，重跑会把实验数据
--      恢复成统一值（课程剩余名额等会被重置），但不会删除其他表或其他数据。
--      脚本只在 course_system 库内操作，不影响服务器上的其他数据库。
--
--  注意：本文件不含任何真实连接口令。
-- =====================================================================

CREATE DATABASE IF NOT EXISTS course_system
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE course_system;

-- ---------------------------------------------------------------------
-- 学生账号表
-- student_id 使用 utf8mb4_0900_bin：
--   区分大小写、不忽略尾部空格，保证学号按原始字符串精确匹配。
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS student (
    student_id   VARCHAR(32)  COLLATE utf8mb4_0900_bin NOT NULL COMMENT '学号',
    student_name VARCHAR(64)  NOT NULL COMMENT '姓名',
    password     VARCHAR(128) NOT NULL COMMENT '实验用明文口令（仅教学）',
    PRIMARY KEY (student_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '实验学生账号';

-- ---------------------------------------------------------------------
-- 课程表
-- course_id 同样使用二进制排序规则，保证编号顺序稳定。
-- remaining 由 CHECK 约束限制在 0 ~ capacity 之间。
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS course (
    course_id    VARCHAR(16)  COLLATE utf8mb4_0900_bin NOT NULL COMMENT '课程编号',
    course_name  VARCHAR(128) NOT NULL COMMENT '课程名称',
    teacher_name VARCHAR(64)  NOT NULL COMMENT '教师姓名',
    credits      INT          NOT NULL COMMENT '学分',
    capacity     INT          NOT NULL COMMENT '课程容量',
    remaining    INT          NOT NULL COMMENT '剩余名额',
    PRIMARY KEY (course_id),
    CONSTRAINT chk_course_remaining CHECK (remaining >= 0 AND remaining <= capacity)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '实验课程';

-- ---------------------------------------------------------------------
-- 统一实验数据（所有学生完全一致）
-- ---------------------------------------------------------------------
INSERT INTO student (student_id, student_name, password) VALUES
    ('20260001', '张三', 'demo123'),
    ('20260002', '李四', 'demo456')
ON DUPLICATE KEY UPDATE
    student_name = VALUES(student_name),
    password     = VALUES(password);

INSERT INTO course (course_id, course_name, teacher_name, credits, capacity, remaining) VALUES
    ('CS001', 'Web应用开发', '王老师', 3, 40, 15),
    ('CS002', '计算机网络',  '李老师', 4, 50,  8),
    ('CS003', '数据库原理',  '张老师', 3, 40,  0),
    ('CS004', '操作系统',    '刘老师', 4, 60, 20)
ON DUPLICATE KEY UPDATE
    course_name  = VALUES(course_name),
    teacher_name = VALUES(teacher_name),
    credits      = VALUES(credits),
    capacity     = VALUES(capacity),
    remaining    = VALUES(remaining);

-- ---------------------------------------------------------------------
-- 自检：应返回 2 条账号、4 门课程（含满员的 CS003）
-- ---------------------------------------------------------------------
SELECT '学生账号' AS 数据项, COUNT(*) AS 行数 FROM student
UNION ALL
SELECT '课程', COUNT(*) FROM course;
