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
  // 检查是否满足谓词条件并移动到下一条记录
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
  /**
   * 设置指定字段的整数值。
   * @param fldname 字段名
   * @param val  整数值
   */
  public void setInt(String fldname, int val) {
    RWRecordScan us = (RWRecordScan) s;
    us.setInt(fldname, val);
  }

  @Override
  /**
   * 设置指定字段的字符串值。
   * @param fldname 字段名
   * @param val 字符串值
   */
  public void setString(String fldname, String val) {
    RWRecordScan us = (RWRecordScan) s;
    us.setString(fldname, val);
  }

  @Override
  /**
   * 设置指定字段的常量值。
   * @param fldname 字段名
   * @param val 常量值
   */
  public void setVal(String fldname, D_Constant val) {
    RWRecordScan us = (RWRecordScan) s;
    us.setVal(fldname, val);
  }

  @Override
  /**
   * 删除当前记录。
   */
  public void delete() {
    RWRecordScan us = (RWRecordScan) s;
    us.delete();
  }

  @Override
  /**
   * 移动到插入记录的起始位置。
   */
  public void seekToInsertStart() {
    RWRecordScan us = (RWRecordScan) s;
    us.seekToInsertStart();
  }

  @Override
  /**
   * 获取当前记录的键。
   * @return 记录键
   */
  public RecordKey getRid() {
    RWRecordScan us = (RWRecordScan) s;
    return us.getRid();
  }

  @Override
  /**
   * 移动到指定记录键的位置。
   * @param recordKey 记录键
   */
  public void seekTo(RecordKey recordKey) {
    RWRecordScan us = (RWRecordScan) s;
    us.seekTo(recordKey);
  }
}
