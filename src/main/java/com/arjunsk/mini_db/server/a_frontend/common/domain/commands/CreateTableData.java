package com.arjunsk.mini_db.server.a_frontend.common.domain.commands;

import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;
import lombok.ToString;

/**
 * SQL create table语句的数据
 */
@ToString
public class CreateTableData {
    private String tblname;
    private TableDefinition sch;

    /**
     * 保存表名和模式。
     */
    public CreateTableData(String tblname, TableDefinition sch) {
        this.tblname = tblname;
        this.sch = sch;
    }

    /**
     * 返回新表的名称。
     *
     * @return 新表的名称
     */
    public String tableName() {
        return tblname;
    }

    /**
     * 返回新表的模式。
     *
     * @return 新表的模式
     */
    public TableDefinition newSchema() {
        return sch;
    }
}

