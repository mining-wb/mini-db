package com.arjunsk.mini_db.server.b_query_engine.impl.calcite.core;

import com.arjunsk.mini_db.cli.utils.TablePrinter;
import com.arjunsk.mini_db.server.b_query_engine.impl.calcite.CalciteQueryEngine;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.FileMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr.BufferMgr;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.MetadataMgr;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TablePhysicalLayout;
import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.stream.Collectors;
import org.apache.calcite.jdbc.CalciteConnection;
import org.apache.calcite.schema.SchemaPlus;
import org.apache.calcite.sql.type.SqlTypeName;

/**
 * 测试Calcite整体流程
 */
public class CalciteTest {

  public static int BLOCK_SIZE = 512;
  FileMgr fm;
//  BufferMgr bm;

  public void run(String tableName, String schemaName) throws SQLException, ClassNotFoundException {
    //1. 初始化元数据管理器（目录）
    File dbDirectory = new File("minidb_test_b");
    fm = new FileMgr(dbDirectory, BLOCK_SIZE);
//    bm = new BufferMgr(fm, 50); // 创建BufferMgr，缓存50个页
    Transaction tx1 = newTx();
    MetadataMgr mdm = new MetadataMgr(fm.isNew(), tx1);
    tx1.commit();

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

    // 4.a 类似JDBC
    Class.forName("org.apache.calcite.jdbc.Driver");
    Properties info = new Properties();
    info.setProperty("lex", "JAVA");
    Connection connection = DriverManager.getConnection("jdbc:calcite:", info);

    // 4.b 解包并添加代理
    CalciteConnection calciteConnection = connection.unwrap(CalciteConnection.class);
    SchemaPlus rootSchema = calciteConnection.getRootSchema();
    rootSchema.add(schemaName, schema);

    // 5. 执行JDBC查询
    Statement statement = calciteConnection.createStatement();
    String sql = "select * from minidb_test_b.stu5";
    ResultSet rs = statement.executeQuery(sql);

    // 6. 打印
    List<String> columnNames = tableLayout.schema().fields();
    List<List<String>> rows = new ArrayList<>();
    while (rs.next()) {
      List<String> row = new ArrayList<>();
        for (String field : columnNames) {
            row.add(rs.getString(field));
        }
      rows.add(row);
    }
    TableDto result = new TableDto(columnNames, rows);
    new TablePrinter().print(result);

    // 7. 关闭
    tx2.commit();
    rs.close();
    statement.close();
    connection.close();
  }

  private Transaction newTx() {
    return new Transaction(fm);
  }

  public static void main(String[] args) throws SQLException, ClassNotFoundException {
    CalciteQueryEngine queryEngine = new  CalciteQueryEngine("minidb_test_b");
    queryEngine.execute("select * from stu5");
  }


}
