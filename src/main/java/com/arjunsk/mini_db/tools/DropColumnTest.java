package com.arjunsk.mini_db.tools;

import com.arjunsk.mini_db.server.b_query_engine.IQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.BasicQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;

/**
 * DROP COLUMN功能专项测试
 */
public class DropColumnTest {
    
    public static void main(String[] args) {
        System.out.println("=== DROP COLUMN功能专项测试 ===\n");
        
        // 创建数据库
        IQueryEngine db = new BasicQueryEngine("test_drop_db");
        
        try {
            // 1. 创建简单测试表
            System.out.println("--- 步骤1：创建简单测试表 ---");
            executeUpdate(db, "CREATE TABLE simple_test (id INT, name VARCHAR(50))");
            
            // 2. 插入一条测试数据
            System.out.println("\n--- 步骤2：插入测试数据 ---");
            executeUpdate(db, "INSERT INTO simple_test (id, name) VALUES (1, 'Test')");
            
            // 3. 查看初始数据
            System.out.println("\n--- 步骤3：查看初始数据 ---");
            executeQuery(db, "SELECT * FROM simple_test");
            
            // 4. 添加一列（验证ADD COLUMN正常）
            System.out.println("\n--- 步骤4：添加age列 ---");
            executeUpdate(db, "ALTER TABLE simple_test ADD COLUMN age INT");
            
            // 5. 查看ADD COLUMN后的数据
            System.out.println("\n--- 步骤5：验证ADD COLUMN ---");
            executeQuery(db, "SELECT * FROM simple_test");
            
            // 6. 删除刚添加的列（关键测试）
            System.out.println("\n--- 步骤6：删除age列（关键测试）---");
            executeUpdate(db, "ALTER TABLE simple_test DROP COLUMN age");
            
            // 7. 验证数据完整性（关键验证）
            System.out.println("\n--- 步骤7：验证数据完整性（关键验证）---");
            executeQuery(db, "SELECT * FROM simple_test");
            
            // 8. 再次插入数据验证表结构
            System.out.println("\n--- 步骤8：插入新数据验证表结构 ---");
            executeUpdate(db, "INSERT INTO simple_test (id, name) VALUES (2, 'NewData')");
            executeQuery(db, "SELECT * FROM simple_test");
            
            // 9. 清理测试表
            System.out.println("\n--- 步骤9：清理测试表 ---");
            executeUpdate(db, "DROP TABLE simple_test");
            
            System.out.println("\n=== 简化DROP COLUMN测试完成 ===");
            
        } catch (Exception e) {
            System.err.println("测试过程中发生错误: " + e.getMessage());
            e.printStackTrace();
        } finally {
            db.close();
        }
    }
    
    private static void executeUpdate(IQueryEngine db, String sql) {
        try {
            System.out.println("执行: " + sql);
            TableDto result = db.doUpdate(sql);
            if (!result.message.isEmpty()) {
                System.out.println("结果: " + result.message);
            }
        } catch (Exception e) {
            System.err.println("执行失败: " + e.getMessage());
        }
    }
    
    private static void executeQuery(IQueryEngine db, String sql) {
        try {
            System.out.println("执行: " + sql);
            
            // 添加表布局调试信息
            if (sql.toUpperCase().contains("FROM")) {
                String tableName = extractTableName(sql);
                if (tableName != null && db instanceof com.arjunsk.mini_db.server.b_query_engine.impl.basic.BasicQueryEngine) {
                    com.arjunsk.mini_db.server.b_query_engine.impl.basic.BasicQueryEngine basicDb = 
                        (com.arjunsk.mini_db.server.b_query_engine.impl.basic.BasicQueryEngine) db;
                    
                    try {
                        com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction debugTx = basicDb.newTx();
                        com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TablePhysicalLayout layout = 
                            basicDb.getMetadataMgr().getLayout(tableName, debugTx);
                        
                        System.out.println("查询时表布局: 字段=" + layout.schema().fields() + 
                                         ", 槽大小=" + layout.slotSize());
                        debugTx.commit();
                    } catch (Exception e) {
                        System.err.println("获取表布局调试信息失败: " + e.getMessage());
                    }
                }
            }
            
            TableDto result = db.doQuery(sql);
            
            if (result.rowValues.isEmpty()) {
                System.out.println("查询结果：空表");
            } else {
                // 使用TablePrinter显示美观的表格
                System.out.println("查询结果：");
                com.arjunsk.mini_db.cli.utils.TablePrinter tablePrinter = new com.arjunsk.mini_db.cli.utils.TablePrinter();
                tablePrinter.print(result);
            }
        } catch (Exception e) {
            System.err.println("查询失败: " + e.getMessage());
        }
    }
    
    private static String extractTableName(String sql) {
        try {
            String upperSql = sql.toUpperCase();
            int fromIndex = upperSql.indexOf("FROM");
            if (fromIndex >= 0) {
                String afterFrom = sql.substring(fromIndex + 4).trim();
                String[] tokens = afterFrom.split("\\s+");
                if (tokens.length > 0) {
                    return tokens[0];
                }
            }
        } catch (Exception e) {
            // 忽略解析错误
        }
        return null;
    }
}
