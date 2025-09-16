package com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer;

import com.arjunsk.mini_db.server.a_frontend.IParser;
import com.arjunsk.mini_db.server.a_frontend.common.domain.commands.*;
import com.arjunsk.mini_db.server.a_frontend.impl.mysql.MySqlParser;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.Plan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.QueryPlanner;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.UpdatePlanner;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;


/**
 * 处理查询和更新的复合计划器。
 */
public class BasicPlanner {
    private final QueryPlanner queryPlanner;
    private final UpdatePlanner updatePlanner;

    public BasicPlanner(QueryPlanner queryPlanner, UpdatePlanner updatePlanner) {
        this.queryPlanner = queryPlanner;
        this.updatePlanner = updatePlanner;
    }

    // 生成执行计划
    public Plan createQueryPlan(String qry, Transaction tx) {
        IParser parser = new MySqlParser(qry);
        QueryData data = parser.queryCmd();
//        System.out.println(data);
        return queryPlanner.createPlan(data, tx);
    }

    public int executeUpdate(String cmd, Transaction tx) {
        IParser parser = new MySqlParser(cmd);
        Object data = parser.updateCmd();
//        System.out.println(data);
        if (data instanceof InsertData) return updatePlanner.executeInsert((InsertData) data, tx);
        else if (data instanceof DeleteData) return updatePlanner.executeDelete((DeleteData) data, tx);
        else if (data instanceof ModifyData) return updatePlanner.executeModify((ModifyData) data, tx);
        else if (data instanceof CreateTableData) return updatePlanner.executeCreateTable((CreateTableData) data, tx);
        else if (data instanceof CreateIndexData) return updatePlanner.executeCreateIndex((CreateIndexData) data, tx);
        else if (data instanceof DropTableData) return updatePlanner.executeDropTable((DropTableData) data, tx);
        else if (data instanceof AlterTableData) return updatePlanner.executeAlterTable((AlterTableData) data, tx);
        else return 0;
    }

}
