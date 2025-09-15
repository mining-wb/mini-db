package com.arjunsk.mini_db.server.b_query_engine.impl.calcite;

import com.arjunsk.mini_db.server.a_frontend.IParser;
import com.arjunsk.mini_db.server.a_frontend.common.domain.commands.QueryData;
import com.arjunsk.mini_db.server.a_frontend.impl.mysql.MySqlParser;
import com.arjunsk.mini_db.server.b_query_engine.impl.calcite.core.B_Table;
import com.arjunsk.mini_db.server.b_query_engine.impl.calcite.core.C_Schema;
import com.arjunsk.mini_db.server.b_query_engine.impl.calcite.core.D_JavaSqlTypeToCalciteSqlTypeConversionRules;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.FileMgr;
import com.arjunsk.mini_db.server.b_query_engine.IQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.MetadataMgr;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TablePhysicalLayout;
import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.*;
import java.util.stream.Collectors;

import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr.BufferMgr;
import lombok.SneakyThrows;
import org.apache.calcite.jdbc.CalciteConnection;
import org.apache.calcite.schema.SchemaPlus;
import org.apache.calcite.sql.type.SqlTypeName;
import org.apache.shardingsphere.sql.parser.mysql.parser.MySQLParser;

/**
 * 使用Calcite解析器和计划器的查询引擎实现。
 * <p>
 * 注意：没有实现优化器。另外，由于在{@link  B_Table}中没有实现ModifiableTable，
 * 我们目前不支持DML操作。
 */
public class CalciteQueryEngine implements IQueryEngine {

  public static int BLOCK_SIZE = 512;
  FileMgr fm;
  BufferMgr bm;
  MetadataMgr mdm;
  Connection connection;

  String schemaName;

  /**
   * 仅支持 DML 和查询
   */
  @Override
  public Object execute(String sql) {
    if (isDDL(sql)) {
      throw new UnsupportedOperationException("DDL not supported in Calcite engine. Use BasicQueryEngine instead.");
    }
    // 执行 DML 或查询
    return doQuery(sql);
  }



  private boolean isDDL(String sql) {
    String normalizedSql = sql.trim().toUpperCase();
    return normalizedSql.startsWith("CREATE TABLE") 
        || normalizedSql.startsWith("DROP TABLE") 
        || normalizedSql.startsWith("ALTER TABLE");
  }

  @SneakyThrows
  public CalciteQueryEngine(String dirname) {

    //1. 初始化元数据管理器（目录）
    File dbDirectory = new File(dirname);
    fm = new FileMgr(dbDirectory, BLOCK_SIZE);
    schemaName= dirname;
    Transaction tx1 = newTx();
    mdm = new MetadataMgr(fm.isNew(), tx1);
    tx1.commit();

    // 4.a 类似JDBC
    Class.forName("org.apache.calcite.jdbc.Driver");
    Properties info = new Properties();
    info.setProperty("lex", "JAVA");
    connection = DriverManager.getConnection("jdbc:calcite:", info);
  }


  /**
   * 使用语法：
   * <code>
   * select A,B from T1;
   * </code>
   */
  @SneakyThrows
  public TableDto doQuery(String sql) {
    //解析sql语句
    IParser parser = new MySqlParser(sql);
    QueryData data = parser.queryCmd();
    String tableName = data.table();

    //2.a 获取表布局
    Transaction tx2 = newTx();
    TablePhysicalLayout tableLayout = mdm.getLayout(tableName, tx2);

    // 2.b 创建SqlType列表
    D_JavaSqlTypeToCalciteSqlTypeConversionRules dataTypeRules = D_JavaSqlTypeToCalciteSqlTypeConversionRules.instance();
    List<SqlTypeName> fieldTypes = tableLayout.schema().fields().stream()
        .map(e -> tableLayout.schema().type(e)).map(dataTypeRules::lookup)
        .collect(Collectors.toList());

    // 2.c 使用fieldNames、fieldTypes等创建CalciteTable对象
    B_Table calciteTable = new B_Table(tableName, tableLayout.schema().fields(), fieldTypes, tx2,
        mdm);

    // 3. 为CalciteTable创建Schema
    C_Schema schema = new C_Schema(Collections.singletonMap(tableName, calciteTable));

    // 4. 将schema添加到SQL根schema



    // 4.b 解包并添加代理
    CalciteConnection calciteConnection = connection.unwrap(CalciteConnection.class);
    SchemaPlus rootSchema = calciteConnection.getRootSchema();
    rootSchema.add(schemaName, schema);

    // 5. 执行JDBC查询
    Statement statement = calciteConnection.createStatement();
    ResultSet rs = statement.executeQuery(sql);

    List<String> columnNames = tableLayout.schema().fields();
    List<List<String>> rows = new ArrayList<>();
    while (rs.next()) {
      List<String> row = new ArrayList<>();
      for (String field : columnNames) {
        row.add(rs.getString(field));
      }
      rows.add(row);
    }

    rs.close();
    statement.close();
    tx2.commit();

    return new TableDto(columnNames, rows);
  }

  @Override
  @SneakyThrows
  public TableDto doUpdate(String sql) {
    Transaction tx = newTx();
    try (Statement statement = connection.createStatement()) {
      int updatedRows = statement.executeUpdate(sql);
      tx.commit();
      String message = updatedRows + " " + (updatedRows == 1 ? "row" : "rows") + " updated.";
      return new TableDto(message);
    } catch (Exception e) {
      tx.rollback();
      throw new RuntimeException("Failed to execute update: " + sql, e);
    }
  }

  @SneakyThrows
  @Override
  public void close() {
    connection.close();
  }

  private Transaction newTx() {
    return new Transaction(fm);
  }

}
