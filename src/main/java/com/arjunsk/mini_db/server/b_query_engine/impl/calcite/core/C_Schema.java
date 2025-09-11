package com.arjunsk.mini_db.server.b_query_engine.impl.calcite.core;

import java.util.Map;
import org.apache.calcite.schema.Table;
import org.apache.calcite.schema.impl.AbstractSchema;

/**
 * 包含多个表的Calcite Schema。
 * <p>
 * 此schema将作为代理注入到连接中的JDBMs schema。
 */
public class C_Schema extends AbstractSchema {

  private final Map<String, Table> tableMap;

  public C_Schema(Map<String, Table> tableMap) {
    this.tableMap = tableMap;
  }

  @Override
  public Map<String, Table> getTableMap() {
    return tableMap;
  }

}