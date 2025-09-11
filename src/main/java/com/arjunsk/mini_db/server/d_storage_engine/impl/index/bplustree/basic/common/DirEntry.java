package com.arjunsk.mini_db.server.d_storage_engine.impl.index.bplustree.basic.common;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;

/**
 * 目录条目有两个组件：子块号，
 * 以及该块中第一条记录的数据值。
 */
public class DirEntry {
    private D_Constant dataval;
    private int blocknum;

    /**
     * 为指定的数据值和块号创建新条目。
     *
     * @param dataval  数据值
     * @param blocknum 块号
     */
    public DirEntry(D_Constant dataval, int blocknum) {
        this.dataval = dataval;
        this.blocknum = blocknum;
    }

    /**
     * 返回条目的数据值组件
     *
     * @return 条目的数据值组件
     */
    public D_Constant dataVal() {
        return dataval;
    }

    /**
     * 返回条目的块号组件
     *
     * @return 条目的块号组件
     */
    public int blockNumber() {
        return blocknum;
    }
}

