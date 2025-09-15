package com.arjunsk.mini_db.cli.utils;

import com.arjunsk.mini_db.server.a_frontend.common.exception.MiniDbException;

/**
 * CLI错误处理工具类
 * 提供统一的错误处理和用户友好的错误消息
 */
public class ErrorHandler {
    
    /**
     * 处理异常并返回用户友好的错误消息
     * 
     * @param e 异常对象
     * @return 用户友好的错误消息
     */
    public static String handleException(Exception e) {
        if (e instanceof MiniDbException) {
            return ((MiniDbException) e).getUserFriendlyMessage();
        }
        
        // 处理其他类型的异常
        String message = e.getMessage();
        if (message == null || message.isEmpty()) {
            return "❌ 发生了一个未知错误: " + e.getClass().getSimpleName() + 
                   "\n💡 提示: 请检查您的输入是否正确。";
        }
        
        // 根据错误消息内容提供更友好的提示
        if (message.contains("syntax") || message.contains("语法")) {
            return "❌ SQL语法错误: " + message + 
                   "\n💡 提示: 请检查SQL语法是否正确，确保所有关键字、表名、字段名都正确。";
        }
        
        if (message.contains("table") && message.contains("not found")) {
            return "❌ 表不存在: " + message + 
                   "\n💡 提示: 请检查表名是否正确，或使用 SHOW TABLES 查看所有可用的表。";
        }
        
        if (message.contains("field") && message.contains("not found")) {
            return "❌ 字段不存在: " + message + 
                   "\n💡 提示: 请检查字段名是否正确，或使用 DESCRIBE 表名 查看表结构。";
        }
        
        if (message.contains("index")) {
            return "❌ 索引错误: " + message + 
                   "\n💡 提示: 请检查索引名称是否正确。";
        }
        
        if (message.contains("已存在") || message.contains("already exists")) {
            return "❌ 资源已存在: " + message + 
                   "\n💡 提示: 该资源已经存在，无法重复创建。";
        }
        
        // 默认错误消息
        return "❌ 错误: " + message + 
               "\n💡 提示: 请检查您的输入是否正确。";
    }
    
    /**
     * 检查是否为严重错误（需要终止程序）
     * 
     * @param e 异常对象
     * @return 如果是严重错误返回true，否则返回false
     */
    public static boolean isFatalError(Exception e) {
        // 对于MiniDB系统，大部分错误都不是致命的，CLI应该继续运行
        // 只有系统级错误（如内存不足、文件系统错误等）才考虑终止程序
        
        if (e instanceof SecurityException) {
            return true; // 安全异常通常是致命的
        }
        
        if (e instanceof java.io.IOException) {
            return false; // IO错误通常可以恢复
        }
        
        // 其他异常都不是致命的
        return false;
    }
    
    /**
     * 获取错误类型描述
     * 
     * @param e 异常对象
     * @return 错误类型描述
     */
    public static String getErrorType(Exception e) {
        if (e instanceof MiniDbException) {
            return ((MiniDbException) e).getErrorType();
        }
        
        return e.getClass().getSimpleName();
    }
    
    /**
     * 记录错误日志（用于调试）
     * 
     * @param e 异常对象
     * @param sql 导致错误的SQL语句
     */
    public static void logError(Exception e, String sql) {
        System.err.println("=== 错误日志 ===");
        System.err.println("时间: " + java.time.LocalDateTime.now());
        System.err.println("错误类型: " + getErrorType(e));
        System.err.println("SQL语句: " + (sql != null ? sql : "N/A"));
        System.err.println("错误消息: " + e.getMessage());
        System.err.println("堆栈跟踪:");
        e.printStackTrace(System.err);
        System.err.println("================");
    }
}
