package com.arjunsk.mini_db.server.b_query_engine.impl.basic.b_execution_engine;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.A_Predicate;
import com.arjunsk.mini_db.server.d_storage_engine.RORecordScan;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertTrue;


class A_Select_RWRecordScanTest {
    @Test
    void testNext_FilterValidRecord() {
        RORecordScan mockScan = Mockito.mock(RORecordScan.class);
        A_Predicate mockPred = Mockito.mock(A_Predicate.class);
        Mockito.when(mockScan.next()).thenReturn(true);
        Mockito.when(mockPred.isSatisfied(mockScan)).thenReturn(true);

        A_Select_RWRecordScan scan = new A_Select_RWRecordScan(mockScan, mockPred);
        assertTrue(scan.next()); // 验证返回true
    }
}

