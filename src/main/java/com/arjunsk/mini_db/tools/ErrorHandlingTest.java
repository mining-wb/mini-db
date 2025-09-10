package com.arjunsk.mini_db.tools;

import com.arjunsk.mini_db.server.b_query_engine.IQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.BasicQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;

/**
 * 错误处理测试工具
 * 用于测试各种错误情况的处理
 */
public class ErrorHandlingTest {
    
    public static void main(String[] args) {
        IQueryEngine db = new BasicQueryEngine("minidb");
        
        System.out.println("=== 错误处理测试 ===");
        
        // 测试用例
        String[] testCases = {
            // 语法错误
            "SELECT * FROM",  // 缺少表名
            "SELECT * FROM students WHERE",  // WHERE子句不完整
            "INSERT INTO students VALUES",  // VALUES子句不完整
            "CREATE TABLE",  // CREATE TABLE语句不完整
            
            // 表名错误
            "SELECT * FROM nonexistent_table",
            "INSERT INTO nonexistent_table VALUES (1, 'test')",
            "UPDATE nonexistent_table SET name = 'test'",
            
            // 字段名错误
            "SELECT nonexistent_field FROM students",
            "SELECT * FROM students WHERE nonexistent_field = 1",
            
            // 空输入
            "",
            "   ",
            
            // 无效的SQL
            "INVALID SQL STATEMENT",
            "SELECT * FROM students; DROP TABLE students;"
        };
        
        for (int i = 0; i < testCases.length; i++) {
            String sql = testCases[i];
            System.out.println("\n" + (i + 1) + ". 测试SQL: " + (sql.isEmpty() ? "(空输入)" : sql));
            
            try {
                TableDto result;
                if (sql.startsWith("select")) {
                    result = db.doQuery(sql);
                } else {
                    result = db.doUpdate(sql);
                }
                
                if (result.message.isEmpty()) {
                    System.out.println("   结果: 查询成功，返回 " + result.rowValues.size() + " 行");
                } else {
                    System.out.println("   结果: " + result.message);
                }
                
            } catch (Exception e) {
                System.out.println("   捕获异常: " + e.getClass().getSimpleName());
                System.out.println("   错误信息: " + e.getMessage());
            }
        }
        
        db.close();
        System.out.println("\n=== 测试完成 ===");
    }
}
