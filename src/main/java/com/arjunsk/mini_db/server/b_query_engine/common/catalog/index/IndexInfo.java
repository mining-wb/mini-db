package com.arjunsk.mini_db.server.b_query_engine.common.catalog.index;

import static java.sql.Types.INTEGER;

import com.arjunsk.mini_db.server.b_query_engine.common.catalog.stats.domain.StatInfo;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TablePhysicalLayout;
import com.arjunsk.mini_db.server.d_storage_engine.RWIndexScan;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.impl.index.bplustree.basic.BasicBPlusTreeIndex;


/**
 * 索引信息类 - 存储索引的基本信息和操作方法
 * 用于查询优化器估算索引使用成本，提供索引访问接口
 */
public class IndexInfo {

  /** 索引名称 */
  private String idxname;
  /** 索引字段名 */
  private String fldname;
  /** 事务上下文 */
  private Transaction tx;
  /** 表结构定义 */
  private TableDefinition tblTableDefinition;
  /** 索引记录的物理布局 */
  private TablePhysicalLayout idxRecordValueLayout;
  /** 统计信息 */
  private StatInfo si;


  /**
   * 构造索引信息对象
   * @param idxname 索引名
   * @param fldname 索引字段名
   * @param tblTableDefinition 表定义
   * @param tx 事务
   * @param si 统计信息
   */
  public IndexInfo(String idxname, String fldname, TableDefinition tblTableDefinition,
      Transaction tx, StatInfo si) {
    this.idxname = idxname;
    this.fldname = fldname;
    this.tx = tx;
    this.tblTableDefinition = tblTableDefinition;
    this.idxRecordValueLayout = createIdxLayout();
    this.si = si;
  }


  /**
   * 打开索引扫描器
   * @return B+树索引扫描器
   */
  public RWIndexScan open() {
    return new BasicBPlusTreeIndex(tx, idxname, idxRecordValueLayout);
  }


  /**
   * 创建索引记录的物理布局
   * 索引记录包含：block(块号) + id(记录号) + dataval(索引值)
   */
  private TablePhysicalLayout createIdxLayout() {
    TableDefinition sch = new TableDefinition();
    sch.addIntField("block");    // 数据块号
    sch.addIntField("id");       // 记录ID
    // 根据索引字段类型确定索引值字段类型
    if (tblTableDefinition.type(fldname) == INTEGER) {
      sch.addIntField("dataval");
    } else {
      int fldlen = tblTableDefinition.length(fldname);
      sch.addStringField("dataval", fldlen);
    }
    return new TablePhysicalLayout(sch);
  }

  /**
   * 估算使用索引访问的块数量
   * @return 预计访问的磁盘块数
   */
  public int blocksAccessed() {
    int rpb = tx.blockSize() / idxRecordValueLayout.slotSize();  // 每块记录数
    int numblocks = si.recordsOutput() / rpb;                    // 总块数
    return BasicBPlusTreeIndex.searchCost(numblocks, rpb);       // B+树搜索成本
  }

  /**
   * 估算索引查询返回的记录数
   * @return 预计返回的记录数量
   */
  public int recordsOutput() {
    return si.recordsOutput() / si.distinctValues(fldname);
  }
}
