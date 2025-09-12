package com.arjunsk.mini_db.server.b_query_engine.impl.basic.b_execution_engine;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import com.arjunsk.mini_db.server.d_storage_engine.RORecordScan;
import com.arjunsk.mini_db.server.d_storage_engine.RWIndexScan;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.HeapRWRecordScan;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.RecordKey;


/**
 * 使用索引的扫描。（由查询计划器调用）
 */
public class A_SelectUsingIndex_RORecordScan extends BaseRecordScan {
    private final RWIndexScan idx;
    private final D_Constant val;

    public A_SelectUsingIndex_RORecordScan(HeapRWRecordScan ts, RWIndexScan idx, D_Constant val) {
        super(ts);
        this.idx = idx;
        this.val = val;
        seekToQueryStart();
    }

    @Override
    public void seekToQueryStart() {
        idx.seek(val);
    }

    @Override
    public boolean next() {
        boolean ok = idx.hasNext();
        if (ok) {
            RecordKey recordKey = idx.next();
            ((HeapRWRecordScan) s).seekTo(recordKey);
        }
        return ok;
    }

    @Override
    public void close() {
        idx.close();
        super.close();
    }
}
