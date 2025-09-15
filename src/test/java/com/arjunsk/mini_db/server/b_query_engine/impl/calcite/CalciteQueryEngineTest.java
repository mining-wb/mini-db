package com.arjunsk.mini_db.server.b_query_engine.impl.calcite;

import com.arjunsk.mini_db.cli.utils.TablePrinter;
import com.arjunsk.mini_db.server.b_query_engine.IQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.BasicQueryEngine;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertNotNull;

public class CalciteQueryEngineTest {

  private IQueryEngine queryEngine;
    private  static final String DIR_PATH = "minidb_test_b";

  @Before
  public void setUp() {
    queryEngine = new CalciteQueryEngine(DIR_PATH);
  }

  @Test
  public void testSelectQuery() {
    String  sql = "select * from minidb_test_b.stu5";
    Object result = queryEngine.execute(sql);
    assertNotNull("Select result should not be null", result);
    // 进一步验证结果格式
    TableDto selectResult = (TableDto) result;
    new TablePrinter().print(selectResult);
  }

  @Test
  public void testInsertQuery() {
    Object result = queryEngine.execute("INSERT INTO T1 VALUES (1, 'test')");
    assertNotNull("Insert result should not be null", result);
    // 进一步验证插入是否成功
    System.out.println(((TableDto)result).message);
  }

  @Test
  public void testUpdateQuery() {
    Object result = queryEngine.execute("UPDATE T1 SET A = 2 WHERE B = 'test'");
    assertNotNull("Update result should not be null", result);
    // 进一步验证更新是否成功
    System.out.println(((TableDto)result).message);
  }

  @Test
  public void testDeleteQuery() {
    Object result = queryEngine.execute("DELETE FROM T1 WHERE A = 1");
    assertNotNull("Delete result should not be null", result);
    // 进一步验证删除是否成功
    System.out.println(((TableDto)result).message);
  }

  @Test(expected = UnsupportedOperationException.class)
  public void testDDLRejection() {
    System.out.println("=== 测试DDL语句是否被拒绝 ===");
    queryEngine.execute("CREATE TABLE T2 (A INT, B VARCHAR(20))");
  }
}