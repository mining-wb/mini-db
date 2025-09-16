package com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.b_rule_base;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import com.arjunsk.mini_db.server.a_frontend.common.domain.commands.QueryData;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.MetadataMgr;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.index.IndexInfo;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.Plan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.impl.C_ProjectPlan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.impl.B_SelectPlan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.impl.B_SelectWithIndexPlan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.impl.A_TablePlan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.QueryPlanner;

import java.util.List;
import java.util.Map;

/**
 * 考虑索引的查询计划器。
 */
public class BetterQueryPlanner implements QueryPlanner {
    private MetadataMgr mdm;

    public BetterQueryPlanner(MetadataMgr mdm) {
        this.mdm = mdm;
    }


    public Plan createPlan(QueryData data, Transaction tx) {

        // TODO: 使用索引和非索引字段的SELECT存在问题
        /*
        create table T2 ( A int, B varchar(9) );
        create index A_IDX on T2(A);
        insert into T2 (A, B) values (1, 'Alice');
        insert into T2 (A, B) values (2, 'Bob');
        select A,B from T2;
        select A,B from T2 where A=2 and B='Alice';
        * */
        Plan p = new A_TablePlan(tx, data.table(), mdm);

        boolean indexFound = false;
        Map<String, IndexInfo> indexes = mdm.getIndexInfo(data.table(), tx);
        //看看是否可以使用索引
        for (String columnName : indexes.keySet()) {
            D_Constant columnValue = data.pred().equatesWithConstant(columnName);
            if (columnValue != null) {
                IndexInfo columnIndexInfo = indexes.get(columnName);
                //如果可以使用索引，创建使用索引的计划。
                p = new B_SelectWithIndexPlan(p, columnIndexInfo, columnValue);

                indexFound = true;
                System.out.println("index on " + columnName + " used");
                break;
            }
        }

        //如果不能使用索引，则创建不带索引的计划。
        if (!indexFound) p = new B_SelectPlan(p, data.pred());

        // 处理SELECT * - 如果字段列表为空，使用表模式中的所有字段
        List<String> fields = data.fields();
        if (fields.isEmpty()) {
            fields = p.schema().fields();
        }
        p = new C_ProjectPlan(p, fields);
        return p;
    }
}
