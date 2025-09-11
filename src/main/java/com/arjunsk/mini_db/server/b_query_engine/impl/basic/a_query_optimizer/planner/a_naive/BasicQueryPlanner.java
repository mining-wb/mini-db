package com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.a_naive;

import com.arjunsk.mini_db.server.a_frontend.common.domain.commands.QueryData;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.MetadataMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.Plan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.impl.C_ProjectPlan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.impl.B_SelectPlan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.impl.A_TablePlan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.QueryPlanner;

import java.util.List;

/**
 * 不考虑索引和成本的查询计划器。
 */
public class BasicQueryPlanner implements QueryPlanner {
    private MetadataMgr mdm;

    public BasicQueryPlanner(MetadataMgr mdm) {
        this.mdm = mdm;
    }

    public Plan createPlan(QueryData data, Transaction tx) {
        // 步骤1：创建计划
        Plan p = new A_TablePlan(tx, data.table(), mdm);

        // 步骤3：为谓词添加选择计划
        p = new B_SelectPlan(p, data.pred());

        // 步骤4：在字段名上进行投影
        // 处理SELECT * - 如果字段列表为空，使用表模式中的所有字段
        List<String> fields = data.fields();
        if (fields.isEmpty()) {
            fields = p.schema().fields();
        }
        p = new C_ProjectPlan(p, fields);
        return p;
    }
}
