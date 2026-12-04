# 数据库说明

## 产品与版本

- 数据库：MySQL 8.0（InnoDB 存储引擎）
- 字符集：`utf8mb4`，排序规则 `utf8mb4_0900_ai_ci`
- 学号、课程编号列使用 `utf8mb4_0900_bin`（二进制、NO PAD），保证按原始字符串精确匹配，
  不忽略大小写和尾部空格
- 访问方式：标准 JDBC（`java.sql`），驱动 `com.mysql:mysql-connector-j:8.4.0`
- 端口：3306（本机）

## 安装与启动

- 安装：MySQL 8.0 Community Server（Windows 用 MSI 安装包，默认端口 3306，字符集选 `utf8mb4`）。
- 启动：以管理员身份执行 `net start MySQL80`，或在「服务」中启动 `MySQL80`。
- 停止：`net stop MySQL80`。
- 验证已启动：`mysql -u root -p -e "SELECT VERSION();"`，应输出 `8.0.x`。
- 账号要求：执行建库脚本的账号需要 `CREATE DATABASE` 与 `CREATE USER` 权限（通常用 root）；
  应用运行只使用只读账号 `course_app`，不使用 root。

## 文件说明

| 文件 | 作用 | 执行身份 |
| --- | --- | --- |
| `init.sql` | 建库 `course_system`、建 `student` / `course` 表、导入统一实验数据 | 有建库权限的账号（如 root） |
| `create-app-user.sql` | 创建只读账号 `course_app` 并授权 | root |

## 执行顺序

```bash
mysql -u root -p < init.sql
mysql -u root -p < create-app-user.sql   # 先把 __COURSE_APP_PASSWORD__ 换成自己的口令
```

## 重复执行

- `init.sql` 可重复执行：建库建表用 `IF NOT EXISTS`，数据用 `INSERT ... ON DUPLICATE KEY UPDATE`。
  重跑会把实验数据恢复为统一值（测试时改过的 `remaining` 会被重置回来）。
- 脚本只操作 `course_system` 库，不会删除其他表或其他数据库。
- `create-app-user.sql` 使用 `CREATE USER IF NOT EXISTS`，重跑不会覆盖已存在账号的口令；
  需要改口令时手动执行文件末尾注释里的 `ALTER USER`。

## 表结构

```
student
  student_id    VARCHAR(32)  PK, utf8mb4_0900_bin
  student_name  VARCHAR(64)
  password      VARCHAR(128)    -- 明文，仅教学用

course
  course_id     VARCHAR(16)  PK, utf8mb4_0900_bin
  course_name   VARCHAR(128)
  teacher_name  VARCHAR(64)
  credits       INT
  capacity      INT
  remaining     INT             -- CHECK (remaining >= 0 AND remaining <= capacity)
```

## 连接信息

由环境变量提供，不在库文件或代码中保存真实口令：

```
COURSE_DB_URL=jdbc:mysql://localhost:3306/course_system?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8
COURSE_DB_USER=course_app
COURSE_DB_PASSWORD=<你的口令>
```

## 连接测试

```bash
mysql -u course_app -p -e "USE course_system; SELECT course_id, remaining FROM course ORDER BY course_id;"
```

应返回 4 行（CS003 的 `remaining` 为 0）。应用侧查询只要不返回 500，即说明连接与授权正常。

## 权限说明

`course_app` 只被授予 `course_system.*` 的 `SELECT`。本实验应用只查询、不写库，
因此不需要 `INSERT` / `UPDATE` / `DELETE` 权限，也不使用 root 运行 Web 应用。
