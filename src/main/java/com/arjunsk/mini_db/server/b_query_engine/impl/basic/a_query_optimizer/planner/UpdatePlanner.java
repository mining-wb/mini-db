package com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner;

import com.arjunsk.mini_db.server.a_frontend.common.domain.commands.*;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;


/**
 * 更新计划器
 * 处理数据修改操作（insert、delete、update）
 * 将解析后的 SQL 语句转换为逻辑执行计划。
 */
public interface UpdatePlanner {

    int executeCreateTable(CreateTableData data, Transaction tx);

    int executeCreateIndex(CreateIndexData data, Transaction tx);

    int executeInsert(InsertData data, Transaction tx);

    int executeModify(ModifyData data, Transaction tx);

    int executeDelete(DeleteData data, Transaction tx);

    int executeDropTable(DropTableData data, Transaction tx);

    int executeAlterTable(AlterTableData data, Transaction tx);

}
