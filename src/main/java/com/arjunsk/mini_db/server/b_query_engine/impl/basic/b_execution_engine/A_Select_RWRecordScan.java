package com.arjunsk.mini_db.server.b_query_engine.impl.basic.b_execution_engine;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.A_Predicate;
import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import com.arjunsk.mini_db.server.a_frontend.common.domain.commands.ModifyData;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.b_rule_base.BetterUpdatePlanner;
import com.arjunsk.mini_db.server.d_storage_engine.RORecordScan;
import com.arjunsk.mini_db.server.d_storage_engine.RWRecordScan;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.RecordKey;

/**
 * 对应于<i>select</i>关系代数操作符的扫描类。除了next方法外，
 * 所有方法都将工作委托给底层扫描。
 */
public class A_Select_RWRecordScan extends BaseRecordScan implements RWRecordScan {

  private A_Predicate pred;

  /**
   * 创建具有指定底层扫描和谓词的选择扫描。
   *
   * @param s    底层查询的扫描
   * @param pred 选择谓词
   */
  public A_Select_RWRecordScan(RORecordScan s, A_Predicate pred) {
    super(s);
    this.pred = pred;
  }

  @Override
  public boolean next() {
    while (s.next()) {
      if (pred.isSatisfied(s)) {
        return true;
      }
    }
    return false;
  }

  //--------------- 读写数据记录扫描方法

  /**
   * 用法
   * {@link
   * BetterUpdatePlanner#executeModify(ModifyData,
   * Transaction)}
   */

  @Override
  public void setInt(String fldname, int val) {
    RWRecordScan us = (RWRecordScan) s;
    us.setInt(fldname, val);
  }

  @Override
  public void setString(String fldname, String val) {
    RWRecordScan us = (RWRecordScan) s;
    us.setString(fldname, val);
  }

  @Override
  public void setVal(String fldname, D_Constant val) {
    RWRecordScan us = (RWRecordScan) s;
    us.setVal(fldname, val);
  }

  @Override
  public void delete() {
    RWRecordScan us = (RWRecordScan) s;
    us.delete();
  }

  @Override
  public void seekToInsertStart() {
    RWRecordScan us = (RWRecordScan) s;
    us.seekToInsertStart();
  }

  @Override
  public RecordKey getRid() {
    RWRecordScan us = (RWRecordScan) s;
    return us.getRid();
  }

  @Override
  public void seekTo(RecordKey recordKey) {
    RWRecordScan us = (RWRecordScan) s;
    us.seekTo(recordKey);
  }
}
