package com.arjunsk.mini_db.server.b_query_engine.impl.basic.b_execution_engine;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import com.arjunsk.mini_db.server.d_storage_engine.RORecordScan;

/**
 * 扫描类的基类，封装公共逻辑。
 */
public abstract class BaseRecordScan implements RORecordScan {
    protected RORecordScan s;

    public BaseRecordScan(RORecordScan s) {
        this.s = s;
    }

    @Override
    public void seekToQueryStart() {
        s.seekToQueryStart();
    }

    @Override
    public boolean next() {
        return s.next();
    }

    @Override
    public int getInt(String fldname) {
        return s.getInt(fldname);
    }

    @Override
    public String getString(String fldname) {
        return s.getString(fldname);
    }

    @Override
    public D_Constant getVal(String fldname) {
        return s.getVal(fldname);
    }

    @Override
    public boolean hasField(String fldname) {
        return s.hasField(fldname);
    }

    @Override
    public void close() {
        s.close();
    }
}
