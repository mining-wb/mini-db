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
     * Saves the table name and schema.
     */
    public CreateTableData(String tblname, TableDefinition sch) {
        this.tblname = tblname;
        this.sch = sch;
    }

    /**
     * Returns the name of the new table.
     *
     * @return the name of the new table
     */
    public String tableName() {
        return tblname;
    }

    /**
     * Returns the schema of the new table.
     *
     * @return the schema of the new table
     */
    public TableDefinition newSchema() {
        return sch;
    }
}

