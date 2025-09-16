package com.arjunsk.mini_db.server.b_query_engine.common.catalog.stats.domain;

/**
 * 表统计信息类 - 存储表的统计数据用于查询优化
 */
public class StatInfo {
    /** 表占用的块数 */
    private int numBlocks;
    /** 表中的记录数 */
    private int numRecs;

    /**
     * 构造统计信息对象
     * @param numblocks 表占用的块数
     * @param numrecs 表中的记录数
     */
    public StatInfo(int numblocks, int numrecs) {
        this.numBlocks = numblocks;
        this.numRecs = numrecs;
    }

    /**
     * 获取表访问需要的块数
     * @return 块数
     */
    public int blocksAccessed() {
        return numBlocks;
    }

    /**
     * 获取表中的记录数
     * @return 记录数
     */
    public int recordsOutput() {
        return numRecs;
    }

    /**
     * 估算字段的不同值数量（简化算法）
     * @param fldname 字段名
     * @return 估计的不同值数量
     */
    public int distinctValues(String fldname) {
        return 1 + (numRecs / 3);  // 简单的启发式估算
    }
}
