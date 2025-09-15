package com.arjunsk.mini_db.server;

import com.arjunsk.mini_db.server.b_query_engine.IQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.BasicQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.impl.calcite.CalciteQueryEngine;

/**
 * 根据 SQL 类型路由到不同的查询引擎
 */
public class QueryDispatcher {

  private final BasicQueryEngine basicEngine;
  private final CalciteQueryEngine calciteEngine;

  public QueryDispatcher(BasicQueryEngine basicEngine, CalciteQueryEngine calciteEngine) {
    this.basicEngine = basicEngine;
    this.calciteEngine = calciteEngine;
  }

  /**
   * 执行 SQL 并返回结果
   */
  public Object execute(String sql) {
    if (isDDL(sql)) {
      return basicEngine.execute(sql);
    } else {
      return calciteEngine.execute(sql);
    }
  }

  /**
   * 判断是否为 DDL 语句
   */
  private boolean isDDL(String sql) {
    String normalizedSql = sql.trim().toUpperCase();
    return normalizedSql.startsWith("CREATE TABLE") 
        || normalizedSql.startsWith("DROP TABLE") 
        || normalizedSql.startsWith("ALTER TABLE");
  }
}