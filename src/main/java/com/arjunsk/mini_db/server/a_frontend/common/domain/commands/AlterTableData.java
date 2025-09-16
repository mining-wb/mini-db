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
    private AlterOperation operation;

    /**
     * 保存表名、要添加的列名及其类型
     */
    public AlterTableData(String tableName, String columnName, String columnType) {
        this.tableName = tableName;
        this.columnName = columnName;
        this.columnType = columnType;
        // 根据columnType判断操作类型
        if ("DROP".equals(columnType)) {
            this.operation = AlterOperation.DROP_COLUMN;
        } else {
            this.operation = AlterOperation.ADD_COLUMN;
        }
    }

    /**
     * ALTER TABLE操作类型枚举
     */
    public enum AlterOperation {
        ADD_COLUMN,    // 添加列
        DROP_COLUMN    // 删除列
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

    /**
     * 返回ALTER操作类型
     *
     * @return 操作类型
     */
    public AlterOperation getOperation() {
        return operation;
    }

    /**
     * 检查是否为添加列操作
     *
     * @return 如果是添加列操作返回true
     */
    public boolean isAddColumn() {
        return operation == AlterOperation.ADD_COLUMN;
    }

    /**
     * 检查是否为删除列操作
     *
     * @return 如果是删除列操作返回true
     */
    public boolean isDropColumn() {
        return operation == AlterOperation.DROP_COLUMN;
    }
}
