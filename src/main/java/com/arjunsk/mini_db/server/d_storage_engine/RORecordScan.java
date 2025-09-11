package com.arjunsk.mini_db.server.d_storage_engine;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;

/**
 * 此接口将由每个查询扫描实现。
 * 每个关系代数操作符都有一个扫描类。
 */
public interface RORecordScan {

    /**
     * 将扫描定位到第一条记录之前。
     * 随后调用next()将返回第一条记录。
     */
    public void seekToQueryStart();

    /**
     * 将扫描移动到下一条记录。
     *
     * @return 如果没有下一条记录则返回false
     */
    public boolean next();

    /**
     * 返回当前记录中指定整数字段的值。
     *
     * @param fldname 字段名
     * @return 当前记录中字段的整数值
     */
    public int getInt(String fldname);

    /**
     * 返回当前记录中指定字符串字段的值。
     *
     * @param fldname 字段名
     * @return 当前记录中字段的字符串值
     */
    public String getString(String fldname);

    /**
     * 返回当前记录中指定字段的值。
     * 该值表示为常量。
     *
     * @param fldname 字段名
     * @return 该字段的值，表示为常量。
     */
    public D_Constant getVal(String fldname);

    /**
     * 如果扫描具有指定字段则返回true。
     *
     * @param fldname 字段名
     * @return 如果扫描具有该字段则返回true
     */
    public boolean hasField(String fldname);

    /**
     * 关闭扫描及其子扫描（如果有）。
     */
    public void close();
}
