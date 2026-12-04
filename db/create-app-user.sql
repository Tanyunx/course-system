-- =====================================================================
--  创建 Web 应用专用数据库账号
--
--  用途：让 Tomcat 里的应用只用一个「仅能读实验库」的账号连接数据库，
--        不要求用 root 这类管理员账号运行 Web 应用。
--
--  执行前提：已执行 db/init.sql 建好 course_system 库。
--  执行方式（root 身份）：
--      mysql -u root -p < db/create-app-user.sql
--
--  ★ 执行前必须把下面的 __COURSE_APP_PASSWORD__ 替换成你自己设置的强口令。
--    本文件入库时保留占位符，不提交真实口令。
--
--  重复执行说明：
--      CREATE USER IF NOT EXISTS 不会修改已存在账号的口令；
--      如需改口令，改用 ALTER USER 语句（见文件末尾注释）。
-- =====================================================================

CREATE USER IF NOT EXISTS 'course_app'@'localhost'
    IDENTIFIED BY '__COURSE_APP_PASSWORD__';

-- 应用只做查询：授予实验库的只读权限即可。
GRANT SELECT ON course_system.* TO 'course_app'@'localhost';

FLUSH PRIVILEGES;

-- 查看授权结果
SHOW GRANTS FOR 'course_app'@'localhost';

-- 如需修改已有账号的口令：
-- ALTER USER 'course_app'@'localhost' IDENTIFIED BY '新口令';
