package com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.a_naive;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import com.arjunsk.mini_db.server.a_frontend.common.domain.commands.*;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.MetadataMgr;
import com.arjunsk.mini_db.server.d_storage_engine.RWRecordScan;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.Plan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.impl.B_SelectPlan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.impl.A_TablePlan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.UpdatePlanner;

import java.util.Iterator;
import java.util.List;

/**
 * 不考虑索引和成本的更新计划器。
 */
public class BasicUpdatePlanner implements UpdatePlanner {
    private MetadataMgr mdm;

    public BasicUpdatePlanner(MetadataMgr mdm) {
        this.mdm = mdm;
    }

    public int executeCreateTable(CreateTableData data, Transaction tx) {
        mdm.createTable(data.tableName(), data.newSchema(), tx);
        return 0;
    }

    public int executeCreateIndex(CreateIndexData data, Transaction tx) {
        mdm.createIndex(data.indexName(), data.tableName(), data.fieldName(), tx);
        return 0;
    }

    public int executeInsert(InsertData data, Transaction tx) {
        Plan p = new A_TablePlan(tx, data.tableName(), mdm);
        RWRecordScan scan = (RWRecordScan) p.open();
        scan.seekToInsertStart();
        
        // 处理没有字段名的INSERT - 使用所有表字段
        List<String> fields = data.fields();
        if (fields.isEmpty() && !data.vals().isEmpty()) {
            fields = p.schema().fields();
        }
        
        Iterator<D_Constant> iter = data.vals().iterator();
        for (String fldname : fields) {
            D_Constant val = iter.next();
            scan.setVal(fldname, val);
        }
        scan.close();
        return 1;
    }


    public int executeModify(ModifyData data, Transaction tx) {
        Plan p = new A_TablePlan(tx, data.tableName(), mdm);
        p = new B_SelectPlan(p, data.pred());
        RWRecordScan scan = (RWRecordScan) p.open();
        int count = 0;
        while (scan.next()) {
            D_Constant val = data.newValue().evaluate(scan);
            scan.setVal(data.targetField(), val);
            count++;
        }
        scan.close();
        return count;
    }

    public int executeDelete(DeleteData data, Transaction tx) {
        Plan p = new A_TablePlan(tx, data.tableName(), mdm);
        p = new B_SelectPlan(p, data.pred());
        RWRecordScan us = (RWRecordScan) p.open();
        int count = 0;
        while (us.next()) {
            us.delete();
            count++;
        }
        us.close();
        return count;
    }

    public int executeDropTable(DropTableData data, Transaction tx) {
        try {
            mdm.dropTable(data.tableName(), tx);
            System.out.println("表 '" + data.tableName() + "' 删除成功");
            return 0;
        } catch (Exception e) {
            System.out.println("删除表 '" + data.tableName() + "' 失败: " + e.getMessage());
            throw e;
        }
    }

    public int executeAlterTable(AlterTableData data, Transaction tx) {
        try {
            // 实际实现：添加列到表
            System.out.println("添加列 '" + data.columnName() + "' 到表 '" + data.tableName() + "'");
            
            // 确定列长度
            int columnLength = 4; // 默认长度
            if ("varchar".equalsIgnoreCase(data.columnType())) {
                columnLength = 20; // varchar默认长度
            }
            
            // 调用 MetadataMgr 来实际修改表结构
            mdm.addColumn(data.tableName(), data.columnName(), data.columnType(), columnLength, tx);
            return 0;
        } catch (Exception e) {
            System.out.println("修改表 '" + data.tableName() + "' 失败: " + e.getMessage());
            throw e;
        }
    }


}
