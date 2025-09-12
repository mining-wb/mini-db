package com.arjunsk.mini_db.server.a_frontend.common.domain.commands;

import lombok.ToString;

/**
 * SQL DROP TABLE语句的数据
 */
@ToString
public class DropTableData {
    private String tblname;

    /**
     * 保存要删除的表名
     */
    public DropTableData(String tblname) {
        this.tblname = tblname;
    }

    /**
     * 返回要删除的表名
     *
     * @return 表名
     */
    public String tableName() {
        return tblname;
    }
}
