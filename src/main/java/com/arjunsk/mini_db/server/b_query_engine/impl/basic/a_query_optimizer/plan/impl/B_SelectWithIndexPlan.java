package com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.impl;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.index.IndexInfo;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.Plan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.b_execution_engine.A_SelectUsingIndex_RORecordScan;
import com.arjunsk.mini_db.server.d_storage_engine.RORecordScan;
import com.arjunsk.mini_db.server.d_storage_engine.RWIndexScan;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.HeapRWRecordScan;

/**
 * 对应于<i>indexselect</i>关系代数操作符的计划类。
 * 使用于带有谓词条件的查询，且该谓词是索引字段。
 */
public class B_SelectWithIndexPlan implements Plan {
    private Plan p;
    private IndexInfo ii;
    private D_Constant val;


    public B_SelectWithIndexPlan(Plan p, IndexInfo ii, D_Constant val) {
        this.p = p;
        this.ii = ii;
        this.val = val;
    }


    public RORecordScan open() {
        // 如果p不是tableplan则抛出异常。
        HeapRWRecordScan scan = (HeapRWRecordScan) p.open();
        RWIndexScan idx = ii.open();
        return new A_SelectUsingIndex_RORecordScan(scan, idx, val);
    }

    public TableDefinition schema() {
        return p.schema();
    }

    @Override
    public int blocksAccessed() {
        return ii.blocksAccessed() + ii.recordsOutput();
    }
}
