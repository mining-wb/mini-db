package com.arjunsk.mini_db.server.b_query_engine.common.constraint;

import com.arjunsk.mini_db.server.a_frontend.common.exception.MiniDbException;

/**
 * 主键约束违反异常 - 主键唯一性约束违反时抛出
 */
public class PrimaryKeyViolationException extends MiniDbException {
    
    /**
     * 构造主键约束违反异常
     * @param message 错误信息
     */
    public PrimaryKeyViolationException(String message) {
        super(message);
    }
    
    /**
     * 构造主键约束违反异常（带原因）
     * @param message 错误信息
     * @param cause 引起异常的原因
     */
    public PrimaryKeyViolationException(String message, Throwable cause) {
        super(message, cause);
    }
    
    /**
     * 获取用户友好的错误信息
     */
    @Override
    public String getUserFriendlyMessage() {
        return "❌ 主键约束违反: " + getMessage() + "\n" +
               "💡 提示: 主键字段必须唯一且不能为空，请检查插入的数据是否重复。";
    }
}
