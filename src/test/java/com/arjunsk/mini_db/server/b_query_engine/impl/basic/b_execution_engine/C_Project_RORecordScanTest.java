package com.arjunsk.mini_db.server.b_query_engine.impl.basic.b_execution_engine;

import com.arjunsk.mini_db.server.d_storage_engine.RORecordScan;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;


class C_Project_RORecordScanTest {
    @Test
    void testHasField_WhenFieldExists() {
        RORecordScan mockScan = Mockito.mock(RORecordScan.class);
        List<String> fields = List.of("id", "name");
        C_Project_RORecordScan scan = new C_Project_RORecordScan(mockScan, fields);
        assertTrue(scan.hasField("id")); // 验证字段存在
    }
}
