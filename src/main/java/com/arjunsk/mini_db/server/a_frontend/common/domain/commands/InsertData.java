package com.arjunsk.mini_db.server.a_frontend.common.domain.commands;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import lombok.ToString;

import java.util.List;

/**
 * SQL insert语句的数据
 */
@ToString
public class InsertData {
    private String tblname;
    private List<String> flds;
    private List<D_Constant> vals;

    /**
     * 保存表名以及字段和值列表。
     */
    public InsertData(String tblname, List<String> flds, List<D_Constant> vals) {
        this.tblname = tblname;
        this.flds = flds;
        this.vals = vals;
    }

    /**
     * 返回受影响表的名称。
     *
     * @return 受影响表的名称
     */
    public String tableName() {
        return tblname;
    }

    /**
     * 返回将在新记录中指定值的字段列表。
     *
     * @return 字段名列表
     */
    public List<String> fields() {
        return flds;
    }

    /**
     * 返回指定字段的值列表。
     * 此值列表与字段列表之间存在一一对应关系。
     *
     * @return 常量值列表
     */
    public List<D_Constant> vals() {
        return vals;
    }
}

