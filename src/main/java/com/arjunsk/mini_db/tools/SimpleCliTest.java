package com.arjunsk.mini_db.tools;

import com.arjunsk.mini_db.server.b_query_engine.IQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.BasicQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;
import java.util.Scanner;

/**
 * 简化的CLI测试工具，用于诊断CLI卡住问题
 */
public class SimpleCliTest {
    
    public static void main(String[] args) {
        IQueryEngine db = new BasicQueryEngine("minidb");
        Scanner scanner = new Scanner(System.in);
        
        System.out.println("=== 简化CLI测试 ===");
        System.out.println("输入 'exit' 退出");
        
        while (true) {
            System.out.print("> ");
            String sql = scanner.nextLine().trim();
            
            if (sql.equals("exit")) {
                break;
            }
            
            if (sql.isEmpty()) {
                continue;
            }
            
            try {
                System.out.println("执行: " + sql);
                
                TableDto result;
                if (sql.startsWith("select")) {
                    result = db.doQuery(sql);
                } else {
                    result = db.doUpdate(sql);
                }
                
                // 简化输出，不使用TablePrinter
                if (result.message.isEmpty()) {
                    System.out.println("查询成功，共 " + result.rowValues.size() + " 行数据");
                    // 只显示前3行数据
                    for (int i = 0; i < Math.min(3, result.rowValues.size()); i++) {
                        System.out.println("第" + (i+1) + "行: " + result.rowValues.get(i));
                    }
                    if (result.rowValues.size() > 3) {
                        System.out.println("... (还有 " + (result.rowValues.size() - 3) + " 行)");
                    }
                } else {
                    System.out.println("结果: " + result.message);
                }
                
            } catch (Exception e) {
                System.out.println("错误: " + e.getMessage());
                e.printStackTrace();
            }
        }
        
        scanner.close();
        db.close();
        System.out.println("退出");
    }
}
