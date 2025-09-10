package com.arjunsk.mini_db.server.a_frontend.common.exception;

/**
 * 表示提交的查询语法错误的运行时异常
 */
@SuppressWarnings("serial")
public class BadSyntaxException extends RuntimeException {
    
    public BadSyntaxException() {
        super("SQL语法错误");
    }
    
    public BadSyntaxException(String message) {
        super(message);
    }
    
    public BadSyntaxException(String message, Throwable cause) {
        super(message, cause);
    }
}
