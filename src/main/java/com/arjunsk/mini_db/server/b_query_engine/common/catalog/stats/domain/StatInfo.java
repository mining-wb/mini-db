package com.arjunsk.mini_db.server.b_query_engine.common.catalog.stats.domain;

/**
 * StatInfo对象保存关于表的三个统计信息：
 * 块数、记录数以及每个字段的不同值数量。
 */
public class StatInfo {
    private int numBlocks;
    private int numRecs;

    /**
     * 创建StatInfo对象。
     * 注意不同值的数量不会传入构造函数。
     * 对象会伪造这个值。
     *
     * @param numblocks 表中的块数
     * @param numrecs   表中的记录数
     */
    public StatInfo(int numblocks, int numrecs) {
        this.numBlocks = numblocks;
        this.numRecs = numrecs;
    }

    /**
     * 返回表中估计的块数。
     *
     * @return 表中估计的块数
     */
    public int blocksAccessed() {
        return numBlocks;
    }

    /**
     * 返回表中估计的记录数。
     *
     * @return 表中估计的记录数
     */
    public int recordsOutput() {
        return numRecs;
    }

    /**
     * 返回指定字段的不同值估计数量。
     * 这个估计是完全猜测的，因为做合理的事情超出了这个系统的范围。
     *
     * @param fldname 字段名
     * @return 对字段不同值数量的猜测
     */
    public int distinctValues(String fldname) {
        return 1 + (numRecs / 3);
    }
}
