package com.arjunsk.mini_db.server;

import com.arjunsk.mini_db.server.b_query_engine.impl.basic.BasicQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.impl.calcite.CalciteQueryEngine;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.*;

public class QueryDispatcherTest {

    private BasicQueryEngine basicEngine;
    private CalciteQueryEngine calciteEngine;
    private QueryDispatcher dispatcher;

    @Before
    public void setUp() {
        // 使用 Mockito.mock() 创建模拟对象
        basicEngine = Mockito.mock(BasicQueryEngine.class);
        calciteEngine = Mockito.mock(CalciteQueryEngine.class);
        dispatcher = new QueryDispatcher(basicEngine, calciteEngine);
    }

    @Test
    public void testRouteDDLToBasicEngine() {
        when(basicEngine.execute("CREATE TABLE T1 (A INT, B VARCHAR(20))")).thenReturn("Table created successfully");
        Object result = dispatcher.execute("CREATE TABLE T1 (A INT, B VARCHAR(20))");
        assertEquals("Table created successfully", result);
        verify(basicEngine, times(1)).execute("CREATE TABLE T1 (A INT, B VARCHAR(20))");
        verify(calciteEngine, never()).execute(anyString());
    }

    @Test
    public void testRouteDMLToCalciteEngine() {
        when(calciteEngine.execute("SELECT * FROM T1")).thenReturn("Query result");
        Object result = dispatcher.execute("SELECT * FROM T1");
        assertEquals("Query result", result);
        verify(calciteEngine, times(1)).execute("SELECT * FROM T1");
        verify(basicEngine, never()).execute(anyString());
    }
}