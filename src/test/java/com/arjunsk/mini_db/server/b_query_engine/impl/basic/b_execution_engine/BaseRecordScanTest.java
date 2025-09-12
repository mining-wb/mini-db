package com.arjunsk.mini_db.server.b_query_engine.impl.basic.b_execution_engine;


import com.arjunsk.mini_db.server.d_storage_engine.RORecordScan;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class BaseRecordScanTest {
    @Test
    void testClose() {
        RORecordScan mockScan = Mockito.mock(RORecordScan.class);
        BaseRecordScan baseScan = new BaseRecordScan(mockScan) {};
        baseScan.close();
        Mockito.verify(mockScan).close(); // 验证是否调用了底层扫描的close
    }
}
