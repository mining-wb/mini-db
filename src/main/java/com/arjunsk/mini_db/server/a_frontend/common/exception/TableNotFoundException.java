package com.arjunsk.mini_db.server.a_frontend.common.exception;

/**
 * 表示尝试访问不存在的表时抛出的异常
 */
@SuppressWarnings("serial")
public class TableNotFoundException extends MiniDbException {
    
    private final String tableName;
    
    public TableNotFoundException(String tableName) {
        super("表 '" + tableName + "' 不存在");
        this.tableName = tableName;
    }
    
    public TableNotFoundException(String tableName, String message) {
        super("表 '" + tableName + "' 不存在: " + message);
        this.tableName = tableName;
    }
    
    public String getTableName() {
        return tableName;
    }
    
    @Override
    public String getUserFriendlyMessage() {
        return "❌ 表 '" + tableName + "' 不存在。\n" +
               "💡 提示: 请检查表名是否正确，或使用 SHOW TABLES 查看所有可用的表。";
    }
}
