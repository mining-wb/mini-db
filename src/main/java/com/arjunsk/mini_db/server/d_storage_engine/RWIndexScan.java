package com.arjunsk.mini_db.server.d_storage_engine;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.RecordKey;

/**
 * 此接口包含遍历索引的方法。
 */
public interface RWIndexScan {

    // 增删改查
    public void insert(D_Constant key, RecordKey value);

    public void delete(D_Constant key, RecordKey value);

    // 迭代器
    public void seek(D_Constant key);

    public boolean hasNext();

    public RecordKey next();


    public void close();


}
