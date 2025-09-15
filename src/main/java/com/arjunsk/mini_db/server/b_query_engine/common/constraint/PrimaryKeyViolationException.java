package com.arjunsk.mini_db.server.b_query_engine.common.constraint;

import com.arjunsk.mini_db.server.a_frontend.common.exception.MiniDbException;

/**
 * 主键约束违反异常
 * 当插入或更新数据违反主键唯一性约束时抛出
 */
public class PrimaryKeyViolationException extends MiniDbException {
    
    public PrimaryKeyViolationException(String message) {
        super(message);
    }
    
    public PrimaryKeyViolationException(String message, Throwable cause) {
        super(message, cause);
    }
    
    @Override
    public String getUserFriendlyMessage() {
        return "❌ 主键约束违反: " + getMessage() + "\n" +
               "💡 提示: 主键字段必须唯一且不能为空，请检查插入的数据是否重复。";
    }
}
