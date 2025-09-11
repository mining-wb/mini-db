package com.arjunsk.mini_db.server.a_frontend.common.domain.commands;

import lombok.ToString;

/**
 * SQL create index语句的数据
 */
@ToString
public class CreateIndexData {
    private String idxname, tblname, fldname;

    /**
     * 保存指定索引的表名和字段名。
     */
    public CreateIndexData(String idxname, String tblname, String fldname) {
        this.idxname = idxname;
        this.tblname = tblname;
        this.fldname = fldname;
    }

    /**
     * 返回索引的名称。
     *
     * @return 索引的名称
     */
    public String indexName() {
        return idxname;
    }

    /**
     * 返回被索引表的名称。
     *
     * @return 被索引表的名称
     */
    public String tableName() {
        return tblname;
    }

    /**
     * 返回被索引字段的名称。
     *
     * @return 被索引字段的名称
     */
    public String fieldName() {
        return fldname;
    }
}
//ok
