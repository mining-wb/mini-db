package com.arjunsk.mini_db.server.a_frontend.common.exception;

/**
 * A runtime exception indicating that the submitted query
 * has incorrect syntax.
 *
 * @author Edward Sciore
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
