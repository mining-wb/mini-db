package com.arjunsk.mini_db.server.a_frontend.common.exception;

/**
 * 表示提交的查询语法错误的运行时异常
 */
@SuppressWarnings("serial")
public class BadSyntaxException extends MiniDbException {
    
    private final String sql;
    private final int line;
    private final int column;
    
    public BadSyntaxException() {
        super("SQL语法错误");
        this.sql = null;
        this.line = -1;
        this.column = -1;
    }
    
    public BadSyntaxException(String message) {
        super(message);
        this.sql = null;
        this.line = -1;
        this.column = -1;
    }
    
    public BadSyntaxException(String message, Throwable cause) {
        super(message, cause);
        this.sql = null;
        this.line = -1;
        this.column = -1;
    }
    
    public BadSyntaxException(String message, String sql, int line, int column) {
        super(message);
        this.sql = sql;
        this.line = line;
        this.column = column;
    }
    
    public String getSql() {
        return sql;
    }
    
    public int getLine() {
        return line;
    }
    
    public int getColumn() {
        return column;
    }
    
    @Override
    public String getUserFriendlyMessage() {
        StringBuilder sb = new StringBuilder();
        sb.append("❌ SQL语法错误");
        
        if (line > 0 && column > 0) {
            sb.append(" (第").append(line).append("行第").append(column).append("列)");
        }
        
        sb.append(": ").append(getMessage());
        
        if (sql != null && !sql.trim().isEmpty()) {
            sb.append("\n📝 问题SQL: ").append(sql);
        }
        
        sb.append("\n💡 提示: 请检查SQL语法是否正确，确保所有关键字、表名、字段名都正确。");
        
        return sb.toString();
    }
}
