package com.arjunsk.mini_db.server.a_frontend.common.domain.commands;

import lombok.ToString;

/**
 * SQL ALTER TABLE语句的数据
 */
@ToString
public class AlterTableData {
    private String tableName;
    private String columnName;
    private String columnType;

    /**
     * 保存表名、要添加的列名及其类型
     */
    public AlterTableData(String tableName, String columnName, String columnType) {
        this.tableName = tableName;
        this.columnName = columnName;
        this.columnType = columnType;
    }

    /**
     * 返回要修改的表名
     *
     * @return 表名
     */
    public String tableName() {
        return tableName;
    }

    /**
     * 返回要添加的列名
     *
     * @return 列名
     */
    public String columnName() {
        return columnName;
    }

    /**
     * 返回列的类型
     *
     * @return 列类型
     */
    public String columnType() {
        return columnType;
    }
}
