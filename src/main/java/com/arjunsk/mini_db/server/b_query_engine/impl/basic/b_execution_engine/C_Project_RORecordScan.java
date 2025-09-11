package com.arjunsk.mini_db.server.b_query_engine.impl.basic.b_execution_engine;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import com.arjunsk.mini_db.server.d_storage_engine.RORecordScan;

import java.util.List;

/**
 * 对应于<i>project</i>关系代数操作符的扫描类。
 * 除了hasField方法外，所有方法都将工作委托给底层扫描。
 */
public class C_Project_RORecordScan implements RORecordScan {
    private final RORecordScan s;
    private final List<String> fieldlist;

    /**
     * 创建具有指定底层扫描和字段列表的投影扫描。
     *
     * @param s         底层扫描
     * @param fieldlist 字段名列表
     */
    public C_Project_RORecordScan(RORecordScan s, List<String> fieldlist) {
        this.s = s;
        this.fieldlist = fieldlist;
    }

    public void seekToQueryStart() {
        s.seekToQueryStart();
    }

    public boolean next() {
        return s.next();
    }

    public int getInt(String fldname) {
        if (hasField(fldname))
            return s.getInt(fldname);
        else
            throw new RuntimeException("field " + fldname + " not found.");
    }

    public String getString(String fldname) {
        if (hasField(fldname))
            return s.getString(fldname);
        else
            throw new RuntimeException("field " + fldname + " not found.");
    }

    public D_Constant getVal(String fldname) {
        if (hasField(fldname))
            return s.getVal(fldname);
        else
            throw new RuntimeException("field " + fldname + " not found.");
    }

    public boolean hasField(String fldname) {
        return fieldlist.contains(fldname);
    }

    public void close() {
        s.close();
    }
}
