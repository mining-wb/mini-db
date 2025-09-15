package com.arjunsk.mini_db.server.a_frontend.common.exception;

/**
 * 表示尝试创建已存在的表时抛出的异常
 */
@SuppressWarnings("serial")
public class TableAlreadyExistsException extends MiniDbException {
    
    private final String tableName;
    
    public TableAlreadyExistsException(String tableName) {
        super("表 '" + tableName + "' 已存在");
        this.tableName = tableName;
    }
    
    public TableAlreadyExistsException(String tableName, String message) {
        super("表 '" + tableName + "' 已存在: " + message);
        this.tableName = tableName;
    }
    
    public String getTableName() {
        return tableName;
    }
    
    @Override
    public String getUserFriendlyMessage() {
        return "❌ 表 '" + tableName + "' 已经存在，无法重复创建。\n" +
               "💡 提示: 如果您想重新创建表，请先使用 DROP TABLE " + tableName + " 删除现有表。";
    }
}
