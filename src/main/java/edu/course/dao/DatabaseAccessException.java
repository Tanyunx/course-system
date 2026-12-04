package edu.course.dao;

/**
 * 数据访问层的基础设施异常。
 * 用于把数据库连接失败、SQL 执行失败等情况向上传递，
 * 避免与“账号不存在”之类的业务结果混淆。
 * 消息中不得包含密码或带凭证的连接串。
 */
public class DatabaseAccessException extends RuntimeException {

    public DatabaseAccessException(String message) {
        super(message);
    }

    public DatabaseAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
