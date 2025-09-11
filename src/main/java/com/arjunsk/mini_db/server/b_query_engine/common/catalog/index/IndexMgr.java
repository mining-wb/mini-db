package com.arjunsk.mini_db.server.b_query_engine.common.catalog.index;

import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableMgr;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TablePhysicalLayout;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.HeapRWRecordScan;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.stats.StatMgr;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.stats.domain.StatInfo;

import java.util.HashMap;
import java.util.Map;

/**
 * 索引管理器。索引管理器具有与表管理器类似的功能。
 */
public class IndexMgr {

  private TablePhysicalLayout recordValueLayout;
  private TableMgr tblmgr;
  private StatMgr statmgr;

  /**
   * 创建索引管理器。此构造函数在系统启动期间调用。
   * 如果数据库是新的，则创建<i>idxcat</i>表。
   *
   * @param isnew 指示这是否是新数据库
   * @param tx    系统启动事务
   */
  public IndexMgr(boolean isnew, TableMgr tblmgr, StatMgr statmgr, Transaction tx) {
    if (isnew) {
      TableDefinition sch = new TableDefinition();
      sch.addStringField("indexname", TableMgr.MAX_NAME);
      sch.addStringField("tablename", TableMgr.MAX_NAME);
      sch.addStringField("fieldname", TableMgr.MAX_NAME);

      tblmgr.createTable("idxcat", sch, tx);
    }
    this.tblmgr = tblmgr;
    this.statmgr = statmgr;
    recordValueLayout = tblmgr.getLayout("idxcat", tx);
  }

  /**
   * Create an index of the specified type for the specified field. A unique ID is assigned to this
   * index, and its information is stored in the idxcat table.
   *
   * @param idxname the name of the index
   * @param tblname the name of the indexed table
   * @param fldname the name of the indexed field
   * @param tx      the calling transaction
   */
  public void createIndex(String idxname, String tblname, String fldname, Transaction tx) {
    HeapRWRecordScan ts = new HeapRWRecordScan(tx, "idxcat", recordValueLayout);
    ts.seekToInsertStart();
    ts.setString("indexname", idxname);
    ts.setString("tablename", tblname);
    ts.setString("fieldname", fldname);
    ts.close();
  }

  /**
   * Return a map containing the index info for all indexes on the specified table.
   *
   * @param tblname the name of the table
   * @param tx      the calling transaction
   * @return a map of IndexInfo objects, keyed by their field names
   */
  public Map<String, IndexInfo> getIndexInfo(String tblname, Transaction tx) {
    Map<String, IndexInfo> result = new HashMap<String, IndexInfo>();
    HeapRWRecordScan ts = new HeapRWRecordScan(tx, "idxcat", recordValueLayout);
    while (ts.next()) {
      if (ts.getString("tablename").equals(tblname)) {
        String idxname = ts.getString("indexname");
        String fldname = ts.getString("fieldname");
        TablePhysicalLayout tblRecordValueLayout = tblmgr.getLayout(tblname, tx);
        StatInfo tblsi = statmgr.getStatInfo(tblname, tblRecordValueLayout, tx);

        IndexInfo ii = new IndexInfo(idxname, fldname, tblRecordValueLayout.schema(), tx, tblsi);
        result.put(fldname, ii);
      }
    }
    ts.close();
    return result;
  }
}
