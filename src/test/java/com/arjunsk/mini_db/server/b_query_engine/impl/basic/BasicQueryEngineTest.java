package com.arjunsk.mini_db.server.b_query_engine.impl.basic;

import com.arjunsk.mini_db.server.b_query_engine.IQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class BasicQueryEngineTest {

  private IQueryEngine queryEngine;
  private  static final String DIR_PATH = "minidb_test_b";

  @Before
  public void setUp() {
    queryEngine = new BasicQueryEngine(DIR_PATH);
  }

  @Test
  public void testCreateTable() {
    Object result = queryEngine.execute("CREATE TABLE T1 (A INT, B VARCHAR(20))");
    System.out.println(((TableDto)result).message);
//    assertEquals("Table created successfully", result);
    // 进一步验证表是否实际创建
  }

  @Test
  public void testDropTable() {
    queryEngine.execute("CREATE TABLE T1 (A INT, B VARCHAR(20))");
    Object result = queryEngine.execute("DROP TABLE T1");
    System.out.println(((TableDto)result).message);

//    assertEquals("Table dropped successfully", result);
    // 进一步验证表是否实际删除
  }

  @Test(expected = UnsupportedOperationException.class)
  public void testUnsupportedDML() {
    System.out.println("=== 测试DML语句是否被拒绝 ===");
    queryEngine.execute("SELECT * FROM T1");
  }
}