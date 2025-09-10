

package com.arjunsk.mini_db.cli;

import com.arjunsk.mini_db.cli.utils.TablePrinter;
import com.arjunsk.mini_db.server.b_query_engine.IQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.BasicQueryEngine;
import java.util.Scanner;

/**
 * CLI Driver for accessing this database.
 *
 * @author Arjun Sunil Kumar
 */
public class MiniDbCli {

  public static void run(String[] args) {
    // Create Database
    String dirname = (args.length == 0) ? "minidb" : args[0];
    IQueryEngine db = new BasicQueryEngine(dirname);

    // Parse Queries
    cliLoop(db);

    // Close Database
    db.close();
  }

  private static void cliLoop(IQueryEngine db) {
    Scanner scanner = new Scanner(System.in);
    TablePrinter tablePrinter = new TablePrinter();
    while (true) {
      System.out.print("minisql> ");
      String sql = scanner.nextLine().trim();

      // 处理空输入
      if (sql.isEmpty()) {
        continue;
      }
      
      // 移除末尾的分号（如果有的话）
      if (sql.endsWith(";")) {
        sql = sql.substring(0, sql.length() - 1).trim();
      }

      TableDto result;
      try {
        System.out.println("执行SQL: " + sql); // 调试信息
        
        if (sql.toLowerCase().startsWith("exit")) {
            break;
        } else if (sql.toLowerCase().startsWith("select")) {
            System.out.println("开始查询..."); // 调试信息
            result = db.doQuery(sql);
            System.out.println("查询完成，结果行数: " + result.rowValues.size()); // 调试信息
        } else {
            System.out.println("开始更新..."); // 调试信息
            result = db.doUpdate(sql);
            System.out.println("更新完成"); // 调试信息
        }

        if (result.message.isEmpty()) {
            tablePrinter.print(result);
        } else {
            System.out.println(result.message);
        }
      } catch (Exception e) {
        // 处理各种异常
        String errorMessage = getErrorMessage(e);
        System.out.println("❌ 错误: " + errorMessage);
        System.out.println("💡 提示: 请检查SQL语法是否正确，表名是否存在");
        e.printStackTrace(); // 添加堆栈跟踪
      }
    }
    scanner.close();
  }

  /**
   * 根据异常类型返回用户友好的错误消息
   */
  private static String getErrorMessage(Exception e) {
    String message = e.getMessage();
    
    if (message == null || message.isEmpty()) {
      return "未知错误: " + e.getClass().getSimpleName();
    }
    
    // 处理常见的错误类型
    if (message.contains("BadSyntaxException") || message.contains("syntax")) {
      return "SQL语法错误: " + message;
    }
    
    if (message.contains("table") && message.contains("not found")) {
      return "表不存在: " + message;
    }
    
    if (message.contains("field") && message.contains("not found")) {
      return "字段不存在: " + message;
    }
    
    if (message.contains("index")) {
      return "索引错误: " + message;
    }
    
    // 默认返回原始消息
    return message;
  }
}
