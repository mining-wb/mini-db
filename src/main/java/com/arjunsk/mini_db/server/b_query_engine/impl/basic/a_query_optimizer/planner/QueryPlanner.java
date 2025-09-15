package com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner;

import com.arjunsk.mini_db.server.a_frontend.common.domain.commands.QueryData;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.Plan;


/**
 * 查询计划器
 * 将解析后的 SQL 语句转换为逻辑执行计划。
 */
public interface QueryPlanner {

    Plan createPlan(QueryData data, Transaction tx);
}
