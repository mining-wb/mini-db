package com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.b_rule_base;


import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import com.arjunsk.mini_db.server.a_frontend.common.domain.commands.*;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.MetadataMgr;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.index.IndexInfo;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TablePhysicalLayout;
import com.arjunsk.mini_db.server.b_query_engine.common.constraint.PrimaryKeyConstraintChecker;
import com.arjunsk.mini_db.server.d_storage_engine.RWIndexScan;
import com.arjunsk.mini_db.server.d_storage_engine.RWRecordScan;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.RecordKey;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.Plan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.impl.B_SelectPlan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.impl.A_TablePlan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.UpdatePlanner;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;


/**
 * 带索引的更新计划器。
 */
public class BetterUpdatePlanner implements UpdatePlanner {
    private MetadataMgr mdm;

    public BetterUpdatePlanner(MetadataMgr mdm) {
        this.mdm = mdm;
    }

    public int executeCreateTable(CreateTableData data, Transaction tx) {
        mdm.createTable(data.tableName(), data.newSchema(), tx);
        return 1;
    }


    public int executeCreateIndex(CreateIndexData data, Transaction tx) {
        return  mdm.createIndex(data.indexName(), data.tableName(), data.fieldName(), tx);
    }

    public int executeInsert(InsertData data, Transaction tx) {
        int result = 0;
        String tblname = data.tableName();
        Plan p = new A_TablePlan(tx, tblname, mdm);

        // Handle INSERT without field names - use all table fields
        List<String> fields = data.fields();
        if (fields.isEmpty() && !data.vals().isEmpty()) {
            fields = p.schema().fields();
        }

        // 构建新值映射用于主键约束检查
        Map<String, Object> newValues = new HashMap<>();
        Iterator<D_Constant> valIter = data.vals().iterator();
        Iterator<D_Constant> it = data.vals().iterator();
        D_Constant val1 = it.next();

        // 获取读写扫描器
        RWRecordScan scan = (RWRecordScan) p.open();

        do {
            //循环以插入数据
            for (String fldname : fields) {
                //判断类型是否相等
                if (p.schema().type(fldname) == java.sql.Types.INTEGER && val1.asInt() == null) {
                    throw new RuntimeException("字段类型不匹配，无法插入数据:" + fldname + "需要Integer");
                } else if (p.schema().type(fldname) == java.sql.Types.VARCHAR && val1.asString() == null) {
                    throw new RuntimeException("字段类型不匹配，无法插入数据:" + fldname + "需要Varchar");
                }
                if (val1 != null) {
                    // 根据字段类型转换值
                    if (p.schema().type(fldname) == java.sql.Types.INTEGER) {
                        newValues.put(fldname, val1.asInt());
                    } else {
                        newValues.put(fldname, val1.asString());
                    }
                }
                if(it.hasNext()) val1 = it.next();
            }




        // 检查主键约束
        TablePhysicalLayout layout = mdm.getLayout(tblname, tx);
        PrimaryKeyConstraintChecker.checkPrimaryKeyConstraint(tblname, p.schema(), layout, newValues, tx);

        //找到插入的位置
        scan.seekToInsertStart();

        // Get index information before inserting data
        Map<String, IndexInfo> indexes = mdm.getIndexInfo(tblname, tx);
        
        // Insert all field values first
        for (String fldname : fields) {
            //移动D_Constant迭代器
            D_Constant val = valIter.next();
            scan.setVal(fldname, val);

            // Get the record key after data is inserted
            RecordKey recordKey = scan.getRid();
            // Now update indexes with the inserted data
            IndexInfo ii = indexes.get(fldname);
            if (ii != null) {
                RWIndexScan idx = ii.open();
                idx.insert(val, recordKey);
                idx.close();
            }

        }
            result++;
        } while (it.hasNext());
        scan.close();
        return result;
    }

    public int executeDelete(DeleteData data, Transaction tx) {
        String tblname = data.tableName();
        Plan p = new A_TablePlan(tx, tblname, mdm);
        p = new B_SelectPlan(p, data.pred());
        Map<String, IndexInfo> indexes = mdm.getIndexInfo(tblname, tx);

        RWRecordScan s = (RWRecordScan) p.open();
        int count = 0;
        while (s.next()) {
            // first, delete the record's RID from every index
            RecordKey recordKey = s.getRid();
            for (String fldname : indexes.keySet()) {
                D_Constant val = s.getVal(fldname);
                RWIndexScan idx = indexes.get(fldname).open();
                idx.delete(val, recordKey);
                idx.close();
            }
            // then delete the record
            s.delete();
            count++;
        }
        s.close();
        return count;
    }

    public int executeModify(ModifyData data, Transaction tx) {
        String tblname = data.tableName();
        String fldname = data.targetField();
        Plan p = new A_TablePlan(tx, tblname, mdm);
        p = new B_SelectPlan(p, data.pred());

        IndexInfo ii = mdm.getIndexInfo(tblname, tx).get(fldname);
        RWIndexScan idx = (ii == null) ? null : ii.open();

        RWRecordScan s = (RWRecordScan) p.open();
        int count = 0;
        while (s.next()) {
            // first, update the record
            D_Constant newval = data.newValue().evaluate(s);
            if (newval == null) {
                throw new RuntimeException("表达式求值失败，无法更新字段: " + fldname);
            }
            D_Constant oldval = s.getVal(fldname);
            s.setVal(data.targetField(), newval);

            // then update the appropriate index, if it exists
            if (idx != null) {
                RecordKey recordKey = s.getRid();
                idx.delete(oldval, recordKey);
                idx.insert(newval, recordKey);
            }
            count++;
        }
        if (idx != null) idx.close();
        s.close();
        return count;
    }

    public int executeDropTable(DropTableData data, Transaction tx) {
        try {
            mdm.dropTable(data.tableName(), tx);
            System.out.println("表 '" + data.tableName() + "' 删除成功");
            return 1;
        } catch (Exception e) {
            System.out.println("删除表 '" + data.tableName() + "' 失败: " + e.getMessage());
            throw e;
        }
    }

    public int executeAlterTable(AlterTableData data, Transaction tx) {
        try {
            int  result = 0;
            if (data.isAddColumn()) {
                // 添加列操作
                System.out.println("添加列 '" + data.columnName() + "' 到表 '" + data.tableName() + "'");
                
                // 解析列类型和长度
                String columnType = data.columnType();
                int columnLength = parseColumnLength(columnType);
                String baseType = parseBaseType(columnType);
                
                // 调用 MetadataMgr 来实际修改表结构
                result = mdm.addColumn(data.tableName(), data.columnName(), baseType, columnLength, tx);
                
                System.out.println("成功添加列 '" + data.columnName() + "' (" + columnType + ") 到表 '" + data.tableName() + "'");
                
            } else if (data.isDropColumn()) {
                // 删除列操作
                System.out.println("删除列 '" + data.columnName() + "' 从表 '" + data.tableName() + "'");
                
                // 调用 MetadataMgr 来删除列
                result = mdm.dropColumn(data.tableName(), data.columnName(), tx);
                
                System.out.println("成功删除列 '" + data.columnName() + "' 从表 '" + data.tableName() + "'");
            }
            
            return result;
        } catch (Exception e) {
            System.out.println("修改表 '" + data.tableName() + "' 失败: " + e.getMessage());
            throw e;
        }
    }

    /**
     * 解析列类型的基础类型
     */
    private String parseBaseType(String columnType) {
        String upperType = columnType.toUpperCase();
        if (upperType.startsWith("VARCHAR")) {
            return "varchar";
        } else if (upperType.equals("INT")) {
            return "int";
        }
        return "int"; // 默认类型
    }

    /**
     * 解析列类型的长度
     */
    private int parseColumnLength(String columnType) {
        String upperType = columnType.toUpperCase();
        
        if (upperType.startsWith("VARCHAR")) {
            // 解析VARCHAR(length)格式
            if (upperType.contains("(") && upperType.contains(")")) {
                try {
                    int start = upperType.indexOf("(") + 1;
                    int end = upperType.indexOf(")");
                    String lengthStr = upperType.substring(start, end);
                    return Integer.parseInt(lengthStr);
                } catch (Exception e) {
                    return 50; // 默认VARCHAR长度
                }
            }
            return 50; // 默认VARCHAR长度
        } else if (upperType.equals("INT")) {
            return 4; // INT类型长度
        }
        
        return 4; // 默认长度
    }
}
