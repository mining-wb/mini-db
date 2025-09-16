package com.arjunsk.mini_db.server.a_frontend.common.exception;

/**
 * MiniDB系统的基异常类
 * 所有MiniDB相关的异常都应该继承此类
 */
@SuppressWarnings("serial")
public abstract class MiniDbException extends RuntimeException {
    
    public MiniDbException() {
        super();
    }
    
    public MiniDbException(String message) {
        super(message);
    }
    
    public MiniDbException(String message, Throwable cause) {
        super(message, cause);
    }
    
    /**
     * 返回用户友好的错误消息
     * 子类应该重写此方法以提供更具体的错误信息
     * 
     * @return 用户友好的错误消息
     */
    public String getUserFriendlyMessage() {
        String message = getMessage();
        if (message == null || message.isEmpty()) {
            return "❌ 发生了一个未知错误: " + getClass().getSimpleName();
        }
        return "❌ " + message;
    }
    
    /**
     * 获取错误类型
     * 
     * @return 错误类型字符串
     */
    public String getErrorType() {
        return getClass().getSimpleName();
    }
}
