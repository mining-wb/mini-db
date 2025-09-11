package com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan;

import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;
import com.arjunsk.mini_db.server.d_storage_engine.RORecordScan;

/**
 * 计划接口封装关系代数和操作成本。
 * 传递给计划器以获取高效的物理执行计划。
 */
public interface Plan {

    RORecordScan open();

    TableDefinition schema();

    int blocksAccessed();
}
