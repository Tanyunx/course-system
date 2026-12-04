# 高校选课系统（WEB 应用开发 实验一）

原生 HTML/CSS/JavaScript + Jakarta Servlet + 自编 DAO + 外部 MySQL 数据库。
严格按《WEB 应用开发 实验指南（一）》接口契约 v1.1 实现，四层结构：View → Controller → Service → DAO。

---

## 1. 环境版本

| 项目 | 本机实际使用版本 | 指南要求 |
| --- | --- | --- |
| JDK | OpenJDK 17（Temurin 17.0.21+2） | JDK 17，编译目标 17 |
| Web 容器 | Apache Tomcat 10.1.62 | 10.1.62 |
| Servlet 规范 | Jakarta Servlet 6.0（`jakarta.servlet.*`） | 6.0 |
| 构建工具 | Apache Maven 3.9.16 | 3.9.x |
| 数据库 | MySQL 8.0（InnoDB，utf8mb4） | 独立运行的真实数据库服务 |
| JDBC 驱动 | `com.mysql:mysql-connector-j:8.4.0` | 数据库官方驱动，版本明确 |

未引入 Spring / MyBatis / Jackson / Gson / Vue / React / jQuery / Bootstrap 等任何第三方框架或通用运行库；
JSON 由 Controller 自行序列化。

---

## 2. 工程结构

```
course-system/
├── pom.xml
├── README.md
├── view.zip                  # 四个独立源码包（对应四层，见 12.2）
├── controller.zip
├── service.zip
├── dao.zip
├── db/
│   ├── init.sql              # 建库、建表、导入统一实验数据
│   ├── create-app-user.sql   # 创建只读专用账号 course_app
│   └── README.md             # 数据库说明
└── src/main/
    ├── java/edu/course/
    │   ├── controller/       # LoginServlet、CourseServlet + 本层 JSON/日志辅助类
    │   ├── service/          # CourseService
    │   ├── dao/              # CourseDao + DatabaseAccessException
    │   └── model/            # Student、StudentAccount、Course（教师给定的公共 Model）
    └── webapp/
        ├── index.html
        ├── courses.html
        ├── css/style.css
        └── js/login.js、js/courses.js

screenshots/                  # 运行截图（登录页、课程页、空状态）
```

`view.zip`、`controller.zip`、`dao.zip` 各含唯一顶层目录（`webapp/`、`controller/`、`dao/`）；`service.zip` 含
`service/` 与 `model/` 两个顶层目录，将业务逻辑层与其依赖的公共 Model 一并提供。各包内容与上述目录逐文件一致。

---

## 3. 数据库准备

### 3.1 安装与启动 MySQL 8.0

1. 安装 MySQL 8.0（本机为 Windows 版，默认端口 3306）。
2. 确认服务在运行：`net start | findstr MySQL`，或直接测试连接：

```bash
mysql -u root -p -e "SELECT VERSION();"
```

3. 数据库字符集要求为 `utf8mb4`，以便正确存储中文。脚本在建库时已显式指定。

### 3.2 初始化（按顺序执行）

```bash
# 第 1 步：建库、建表、导入统一实验数据
mysql -u root -p < db/init.sql

# 第 2 步：创建应用专用账号（先改文件里的口令占位符）
mysql -u root -p < db/create-app-user.sql
```

`db/create-app-user.sql` 中的 `__COURSE_APP_PASSWORD__` 必须替换成自己设置的口令后再执行。
本仓库不保存任何真实口令。

**重复执行说明**：`init.sql` 可重复执行，建库建表使用 `IF NOT EXISTS`，数据使用
`INSERT ... ON DUPLICATE KEY UPDATE`。重跑会把实验数据恢复为统一值（例如被测试改过的
`remaining` 会被重置），但不会删除其他表，也不会影响其他数据库。

初始化后可用下面的语句自检，应得到 2 个账号、4 门课程：

```sql
USE course_system;
SELECT * FROM student;
SELECT * FROM course ORDER BY course_id;
```

### 3.3 连接配置（环境变量）

连接信息只通过**启动 Tomcat 的进程环境变量**传入，不在代码里硬编码：

| 变量名 | 说明 | 示例 |
| --- | --- | --- |
| `COURSE_DB_URL` | JDBC 连接地址 | `jdbc:mysql://localhost:3306/course_system?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8` |
| `COURSE_DB_USER` | 专用账号 | `course_app` |
| `COURSE_DB_PASSWORD` | 该账号口令（占位，勿提交真实值） | `your_password_here` |

Windows 下推荐在 Tomcat 的 `bin/setenv.bat` 中设置（Tomcat 启动时会自动执行该文件）：

```bat
@echo off
set "COURSE_DB_URL=jdbc:mysql://localhost:3306/course_system?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8"
set "COURSE_DB_USER=course_app"
set "COURSE_DB_PASSWORD=your_password_here"
```

> `bin/setenv.bat` 含真实口令，已列入 `.gitignore`，不要提交。
> 修改环境变量后必须重启 Tomcat 进程才会生效。

在 IDEA 中调试时，可在 Run/Debug Configuration 的 *Environment variables* 里填同样的三项。

**连接测试方法**：用该账号直接连库，能查到 4 门课程即配置正确：

```bash
mysql -u course_app -p -e "USE course_system; SELECT COUNT(*) FROM course;"
```

---

## 4. 构建与部署

**先确认 Maven 用的是 JDK 17**（指南第 10 节第 1 步）。若 `mvn -v` 显示的 `Java version` 不是 17，
先在当前命令行切换（只对本窗口生效，改成自己的 JDK 17 路径）：

```bat
set "JAVA_HOME=C:\path\to\jdk-17"
set "PATH=%JAVA_HOME%\bin;%PATH%"
mvn -v
```

`mvn -v` 的输出应包含 `Java version: 17.x`，再执行打包：

```bat
mvn clean package
```

产物：`target/course-system.war`（`finalName` 为 `course-system`，驱动已打包进 `WEB-INF/lib`）。

部署步骤：

1. **先停止 Tomcat**。
2. 删除 `webapps/course-system/` 旧目录与 `webapps/course-system.war` 旧包（避免残留旧版本类）。
3. 把 `target/course-system.war` 复制到 `<TOMCAT_HOME>/webapps/`。
4. 启动 Tomcat，访问 <http://localhost:8080/course-system/index.html>。

部署上下文固定为 `/course-system`。

---

## 5. 测试账号与统一数据

| 学号 | 姓名 | 密码 |
| --- | --- | --- |
| 20260001 | 张三 | demo123 |
| 20260002 | 李四 | demo456 |

| 课程编号 | 课程名称 | 教师 | 学分 | 容量 | 剩余 |
| --- | --- | --- | --- | --- | --- |
| CS001 | Web应用开发 | 王老师 | 3 | 40 | 15 |
| CS002 | 计算机网络 | 李老师 | 4 | 50 | 8 |
| CS003 | 数据库原理 | 张老师 | 3 | 40 | **0** |
| CS004 | 操作系统 | 刘老师 | 4 | 60 | 20 |

DAO 返回全部 4 门；Service 过滤 `remaining > 0` 后返回 CS001、CS002、CS004 共 3 门。

---

## 6. API 简介

所有响应为 `Content-Type: application/json; charset=UTF-8`，`Cache-Control: no-store`，
顶层固定 `code` / `message` / `data` 三个字段。

### 6.1 登录

```
POST ./api/login
Content-Type: application/x-www-form-urlencoded; charset=UTF-8

studentId=20260001&password=demo123
```

| 场景 | HTTP | code |
| --- | --- | --- |
| 成功 | 200 | `SUCCESS`，`data` 为 `{studentId, studentName}` |
| 学号不存在 / 密码错误 | 401 | `INVALID_CREDENTIALS` |
| 缺参、空白、重复参数、非表单内容类型、带查询字符串 | 400 | `INVALID_PARAMETER` |
| 内部异常（含数据库不可用） | 500 | `INTERNAL_ERROR` |

登录成功时使旧会话失效、新建会话，`studentId` 存入 Session，最大不活动时间 1800 秒。
登录失败（400 / 401）时若存在旧会话一并使其失效。

### 6.2 查询可选课程

```
GET ./api/courses
Cookie: JSESSIONID=<容器生成>
```

| 场景 | HTTP | code |
| --- | --- | --- |
| 已登录 | 200 | `SUCCESS`，`data` 为课程数组（CS001、CS002、CS004） |
| 未登录 / 会话失效 | 401 | `UNAUTHORIZED` |
| 已登录但无可选课程 | 200 | `SUCCESS`，`data` 为 `[]` |
| 内部异常 | 500 | `INTERNAL_ERROR` |

该接口不接收学号参数，只认 Session。

---

## 7. 四层职责

| 层 | 本项目中承担的事 | 明确不做的事 |
| --- | --- | --- |
| View（`webapp/`） | 表单、交互、`fetch` 调用 API、DOM 渲染与错误提示 | 不存账号密码、不实现身份验证、不硬编码课程数据 |
| Controller（`controller/`） | `@WebServlet` 映射、参数解析与校验、Session 管理、状态码与 JSON 输出 | 不查 DAO、不核对密码、不筛选课程 |
| Service（`service/`） | 校验身份、过滤 `remaining > 0` | 不引用 Servlet/HTTP/Session、不维护数据 |
| DAO（`dao/`） | JDBC 连接、SQL、结果映射、资源释放 | 不做登录校验、不做课程筛选、不用内存数据替代数据库 |

装配按指南 8.1 的示例在字段初始化时完成：`private final CourseService service = new CourseService(new CourseDao());`。`CourseService` 只保留指南 7.1 规定的 `CourseService(CourseDao dao)` 构造，自身不创建 DAO。Controller 只调用 Service 的业务方法，`CourseDao` 仅用于装配注入，不参与控制层的任何业务判断；处理请求时不访问 DAO。

---

## 8. 测试情况

按指南第 11 节清单逐项实测（结果见下）：

| 编号 | 测试内容 | 结果 |
| --- | --- | --- |
| T01 | 20260001 / demo123 登录 | 通过：200、`SUCCESS`、返回张三，跳转课程页 |
| T02 | 20260002 / demo456 登录 | 通过：200、`SUCCESS`、返回李四 |
| T03 | 正确学号 + 错误密码 | 通过：401、`INVALID_CREDENTIALS`，无登录状态 |
| T04 | 不存在的学号 | 通过：401、`INVALID_CREDENTIALS` |
| T05 | 缺密码 / 空白学号 / 重复参数 | 通过：400、`INVALID_PARAMETER`（另已覆盖非表单类型、带查询串、空 body） |
| T06 | 新会话直接 GET 课程 | 通过：401、`UNAUTHORIZED`，无课程数据 |
| T07 | 登录后查询课程 | 通过：200，3 条记录，字段类型与值符合规范 |
| T08 | CS003 不存在、顺序正确 | 通过：仅 CS001、CS002、CS004，升序 |
| T09 | 刷新课程页保持会话 | 通过：Cookie 有效，无需重新登录 |
| T10 | 清除 Cookie 后刷新 | 通过：API 返回 401，页面提示并跳转登录页 |
| T11 | 登录成功后再次错误登录再查课程 | 通过：后续课程请求返回 401 |
| T12 | 单独检查 DAO 与 Service | 通过：DAO 返回 4 门，Service 返回 3 门，Student 不含密码 |
| T13 | 干净环境 Maven 打包 + 部署 | 通过：按 README 初始化数据库并配置环境变量后可构建运行 |
| T14 | 改 CS003 `remaining` 为 1 再查询 | 通过：CS003 立即出现；恢复为 0 后消失 |
| T15 | 数据库不可用（临时使用无效的数据库连接配置） | 通过：登录接口返回 500、`INTERNAL_ERROR`，未伪装成登录失败或空列表；恢复正确配置后复测正常 |

扩展自测（临时把全部课程 `remaining` 置 0）：Service 返回空列表、接口 `data` 为 `[]`，
前端显示“暂无可选课程”；测完已用 `db/init.sql` 把数据恢复为统一值。

测试环境：JDK 17.0.21.1 + Tomcat 10.1.62 + MySQL 8.0.44，Windows 11；
API 用 curl 逐项验证，页面在浏览器中实际运行并截图（`login.png` 由无头 Chromium 渲染，其余为登录后实时页面）。

运行截图见 `screenshots/`：

| 文件 | 内容 |
| --- | --- |
| `login.png` | 登录页初始状态 |
| `courses.png` | 20260001 登录后的课程列表（CS001、CS002、CS004 共 3 门） |
| `empty.png` | 全部满员时的空状态“暂无可选课程” |

---

## 9. 已知问题

1. 实验账号口令按教学要求在库中以明文保存，仅用于本实验，不可用于任何真实系统。
2. DAO 每次查询新建一条物理连接，未使用连接池——连接池框架属于本实验禁止的第三方运行库。
   当前数据量下性能足够；若并发量增大需要改用容器管理的连接池。
3. 会话存储在 Tomcat 进程内存中，重启容器会使所有会话失效，需要重新登录。
4. 应用只做查询，不提供选课、退课、注册、注销等指南未要求的功能，也未提供 `/api/logout`。
5. 若 `mysql-connector-j` 未被打进 WAR（例如误删依赖），`CourseDao` 的静态初始化会抛出
   `ExceptionInInitializerError`（属于 `Error`，不走 `catch (RuntimeException)`），此时由容器返回
   默认 500 页面而不是 JSON 契约。正常构建不会出现；T15 覆盖的是"数据库服务不可用"，走的是
   `RuntimeException` 分支，已正确返回 JSON 500。
