package com.arjunsk.mini_db.server.a_frontend.common.exception;

/**
 * 表示尝试访问不存在的字段时抛出的异常
 */
@SuppressWarnings("serial")
public class FieldNotFoundException extends MiniDbException {
    
    private final String fieldName;
    private final String tableName;
    
    public FieldNotFoundException(String fieldName, String tableName) {
        super("字段 '" + fieldName + "' 在表 '" + tableName + "' 中不存在");
        this.fieldName = fieldName;
        this.tableName = tableName;
    }
    
    public FieldNotFoundException(String fieldName, String tableName, String message) {
        super("字段 '" + fieldName + "' 在表 '" + tableName + "' 中不存在: " + message);
        this.fieldName = fieldName;
        this.tableName = tableName;
    }
    
    public String getFieldName() {
        return fieldName;
    }
    
    public String getTableName() {
        return tableName;
    }
    
    @Override
    public String getUserFriendlyMessage() {
        return "❌ 字段 '" + fieldName + "' 在表 '" + tableName + "' 中不存在。\n" +
               "💡 提示: 请检查字段名是否正确，或使用 DESCRIBE " + tableName + " 查看表结构。";
    }
}
