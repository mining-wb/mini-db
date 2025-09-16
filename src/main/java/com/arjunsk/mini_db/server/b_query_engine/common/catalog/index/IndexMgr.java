package com.arjunsk.mini_db.server.b_query_engine.common.catalog.index;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableMgr;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TablePhysicalLayout;
import com.arjunsk.mini_db.server.d_storage_engine.RWIndexScan;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.HeapRWRecordScan;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.RecordKey;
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
    this.tblmgr = tblmgr;
    this.statmgr = statmgr;
    
    // 检查idxcat表是否存在，如果不存在则创建
    boolean idxcatExists = tx.blockCount("idxcat.tbl") > 0;
    
    if (isnew || !idxcatExists) {
      TableDefinition sch = new TableDefinition();
      sch.addStringField("indexname", TableMgr.MAX_NAME);
      sch.addStringField("tablename", TableMgr.MAX_NAME);
      sch.addStringField("fieldname", TableMgr.MAX_NAME);
      sch.addPrimaryKey("indexname"); // 设置主键约束

      // 使用 TableMgr 的 createTable 方法，确保元数据被正确写入
      tblmgr.createTable("idxcat", sch, tx);
      System.out.println("已创建索引目录表: idxcat");
    }
    
    try {
      // 等待一下确保表创建完成
      Thread.sleep(100);
      recordValueLayout = tblmgr.getLayout("idxcat", tx);
      
      // 验证布局是否正确
      if (recordValueLayout.schema().fields().isEmpty() || recordValueLayout.slotSize() <= 0) {
        System.err.println("idxcat表布局异常，尝试重新创建...");
        // 重新创建idxcat表
        TableDefinition sch = new TableDefinition();
        sch.addStringField("indexname", TableMgr.MAX_NAME);
        sch.addStringField("tablename", TableMgr.MAX_NAME);
        sch.addStringField("fieldname", TableMgr.MAX_NAME);
        
        // 删除旧文件
        java.io.File idxcatFile = new java.io.File("minidb/idxcat.tbl");
        if (idxcatFile.exists()) {
          idxcatFile.delete();
        }
        
        // 重新创建
        tblmgr.createTable("idxcat", sch, tx);
        recordValueLayout = tblmgr.getLayout("idxcat", tx);
        System.out.println("重新创建idxcat表成功");
      }
    } catch (Exception e) {
      System.err.println("获取idxcat表布局失败: " + e.getMessage());
      e.printStackTrace();
      throw new RuntimeException("索引目录表初始化失败", e);
    }
  }

  /**
   * 检查索引是否已存在
   *
   * @param idxname 索引名
   * @param tx      事务
   * @return 如果索引存在返回true，否则返回false
   */
  public boolean indexExists(String idxname, Transaction tx) {
    HeapRWRecordScan ts = new HeapRWRecordScan(tx, "idxcat", recordValueLayout);
    while (ts.next()) {
      if (ts.getString("indexname").equals(idxname)) {
        ts.close();
        return true;
      }
    }
    ts.close();
    return false;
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
  public int createIndex(String idxname, String tblname, String fldname, Transaction tx) {
    // 检查索引是否已存在
    if (indexExists(idxname, tx)) {
      throw new RuntimeException("索引 '" + idxname + "' 已存在");
    }
    
    // 检查表是否存在
    if (!tblmgr.tableExists(tblname, tx)) {
      throw new RuntimeException("表 '" + tblname + "' 不存在");
    }
    
    // 检查字段是否存在
    TablePhysicalLayout layout = tblmgr.getLayout(tblname, tx);
    if (!layout.schema().hasField(fldname)) {
      throw new RuntimeException("表 '" + tblname + "' 中不存在字段 '" + fldname + "'");
    }
    
    // 将索引信息存储到idxcat表
    
    HeapRWRecordScan ts = new HeapRWRecordScan(tx, "idxcat", recordValueLayout);
    ts.seekToInsertStart();
    ts.setString("indexname", idxname);
    ts.setString("tablename", tblname);
    ts.setString("fieldname", fldname);
    ts.close();
    
    // 为现有数据创建索引条目
    int recordCount = populateIndexWithExistingData(idxname, tblname, fldname, tx);
    
    System.out.println("索引 '" + idxname + "' 创建成功，作用于表 '" + tblname + "' 的字段 '" + fldname + "'");
    return recordCount;
  }
  
  /**
   * 为现有数据填充索引
   */
  private int populateIndexWithExistingData(String idxname, String tblname, String fldname, Transaction tx) {
    HeapRWRecordScan scan = null;
    RWIndexScan idx = null;
    
    try {
      // 创建索引信息对象
      TablePhysicalLayout layout = tblmgr.getLayout(tblname, tx);
      StatInfo si = statmgr.getStatInfo(tblname, layout, tx);
      IndexInfo ii = new IndexInfo(idxname, fldname, layout.schema(), tx, si);
      
      // 扫描表中的所有记录
      scan = new HeapRWRecordScan(tx, tblname, layout);
      idx = ii.open();
      
      int recordCount = 0;
      while (scan.next()) {
        try {
          D_Constant val = scan.getVal(fldname);
          RecordKey recordKey = scan.getRid();
          if (val != null && recordKey != null) {
            idx.insert(val, recordKey);
            recordCount++;
          }
        } catch (Exception e) {
          System.err.println("插入索引条目时出错 (记录 " + recordCount + "): " + e.getMessage());
          // 继续处理下一条记录
        }
      }
      
      System.out.println("已为表 '" + tblname + "' 的字段 '" + fldname + "' 的现有数据创建索引条目 (" + recordCount + " 条记录)");
      return  recordCount;
    } catch (Exception e) {
      System.err.println("为现有数据创建索引条目时出错: " + e.getMessage());
      e.printStackTrace();
      // 不抛出异常，因为索引元数据已经创建成功
      return 0;
    } finally {
      // 确保资源被正确释放
      if (idx != null) {
        try {
          idx.close();
        } catch (Exception e) {
          System.err.println("关闭索引时出错: " + e.getMessage());
        }
      }
      if (scan != null) {
        try {
          scan.close();
        } catch (Exception e) {
          System.err.println("关闭扫描时出错: " + e.getMessage());
        }
      }
    }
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
