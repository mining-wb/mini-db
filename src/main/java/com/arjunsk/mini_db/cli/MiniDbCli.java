

package com.arjunsk.mini_db.cli;

import com.arjunsk.mini_db.cli.utils.TablePrinter;
import com.arjunsk.mini_db.cli.utils.ErrorHandler;
import com.arjunsk.mini_db.server.b_query_engine.IQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.BasicQueryEngine;
import java.util.Scanner;

/**
 * 数据库访问的CLI驱动
 */
public class MiniDbCli {

  public static void run(String[] args) {
    // 创建数据库
    String dirname = (args.length == 0) ? "minidb" : args[0];
    IQueryEngine db = new BasicQueryEngine(dirname);

    // 解析查询
    cliLoop(db);

    // 关闭数据库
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
      
      // 验证SQL语句必须以分号结尾
      if (!sql.endsWith(";")) {
        System.out.println("❌ 错误: SQL语句必须以分号(;)结尾");
        continue;
      }
      
      // 移除末尾的分号
      sql = sql.substring(0, sql.length() - 1).trim();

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
        // 使用新的错误处理系统
        String errorMessage = ErrorHandler.handleException(e);
        System.out.println(errorMessage);
        
        // 检查是否为致命错误
        if (ErrorHandler.isFatalError(e)) {
          System.out.println("❌ 发生致命错误，程序将退出");
          break;
        }
        
        // 在调试模式下记录详细错误信息
        if (isDebugMode()) {
          ErrorHandler.logError(e, sql);
        }
      }
    }
    scanner.close();
  }

  /**
   * 检查是否为调试模式
   * 可以通过环境变量或系统属性控制
   */
  private static boolean isDebugMode() {
    String debugMode = System.getProperty("minidb.debug");
    return "true".equalsIgnoreCase(debugMode) || 
           "true".equalsIgnoreCase(System.getenv("MINIDB_DEBUG"));
  }
}
