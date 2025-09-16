package com.arjunsk.mini_db.server.b_query_engine.common.dto;

import java.util.List;

/**
 * 表数据传输对象 - 用于查询结果和消息的传输
 */
public class TableDto {

    /** 列名列表 */
    public List<String> columnNames;

    /** 行数据列表 */
    public List<List<String>> rowValues;

    /** 消息信息 */
    public String message;

    /**
     * 构造表数据传输对象（用于查询结果）
     * @param columnNames 列名列表
     * @param rowValues 行数据列表
     */
    public TableDto(List<String> columnNames, List<List<String>> rowValues) {
        this.columnNames = columnNames;
        this.rowValues = rowValues;
        this.message = "";
    }

    /**
     * 构造表数据传输对象（用于消息传输）
     * @param message 消息内容
     */
    public TableDto(String message) {
        this.message = message;
    }
}
