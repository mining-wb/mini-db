package com.arjunsk.mini_db.server.d_storage_engine;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.RecordKey;

/**
 * 所有可更新扫描实现的接口。
 */
public interface RWRecordScan extends RORecordScan {
    /**
     * 修改当前记录的字段值。
     *
     * @param fldname 字段名
     * @param val     新值，表示为常量
     */
    public void setVal(String fldname, D_Constant val);

    /**
     * 修改当前记录的字段值。
     *
     * @param fldname 字段名
     * @param val     新的整数值
     */
    public void setInt(String fldname, int val);

    /**
     * 修改当前记录的字段值。
     *
     * @param fldname 字段名
     * @param val     新的字符串值
     */
    public void setString(String fldname, String val);

    /**
     * 在扫描中的某个位置插入新记录。
     */
    public void seekToInsertStart();

    /**
     * 从扫描中删除当前记录。
     */
    public void delete();

    /**
     * 返回当前记录的ID。
     *
     * @return 当前记录的ID
     */
    public RecordKey getRid();

    /**
     * 定位扫描，使当前记录具有指定的ID。
     *
     * @param recordKey 所需记录的ID
     */
    public void seekTo(RecordKey recordKey);
}
