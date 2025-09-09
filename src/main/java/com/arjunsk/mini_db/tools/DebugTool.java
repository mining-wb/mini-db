package com.arjunsk.mini_db.tools;

import com.arjunsk.mini_db.server.b_query_engine.IQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.BasicQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;

/**
 * 调试工具，用于检查数据库状态
 */
public class DebugTool {
    
    public static void main(String[] args) {
        IQueryEngine db = new BasicQueryEngine("minidb");
        
        System.out.println("=== 调试数据库状态 ===");
        
        // 测试插入
        System.out.println("1. 插入数据...");
        TableDto insertResult = db.doUpdate("INSERT INTO students VALUES (1, 'Alice', 20)");
        System.out.println("插入结果: " + insertResult.message);
        
        // 测试查询
        System.out.println("2. 查询数据...");
        TableDto queryResult = db.doQuery("SELECT * FROM students");
        System.out.println("查询结果:");
        System.out.println("列名: " + queryResult.columnNames);
        System.out.println("行数: " + queryResult.rowValues.size());
        for (int i = 0; i < queryResult.rowValues.size(); i++) {
            System.out.println("第" + (i+1) + "行: " + queryResult.rowValues.get(i));
        }
        
        // 测试特定字段查询
        System.out.println("3. 查询特定字段...");
        TableDto specificQuery = db.doQuery("SELECT name, age FROM students");
        System.out.println("特定字段查询结果:");
        System.out.println("列名: " + specificQuery.columnNames);
        System.out.println("行数: " + specificQuery.rowValues.size());
        for (int i = 0; i < specificQuery.rowValues.size(); i++) {
            System.out.println("第" + (i+1) + "行: " + specificQuery.rowValues.get(i));
        }
        
        db.close();
    }
}
