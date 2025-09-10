package com.arjunsk.mini_db.server.a_frontend.common.domain.commands;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.C_Expression;
import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.A_Predicate;
import lombok.ToString;

/**
 * SQL update语句的数据
 */
@ToString
public class ModifyData {
    private String tblname;
    private String fldname;
    private C_Expression newval;
    private A_Predicate pred;

    /**
     * 保存表名、修改的字段及其新值，以及谓词。
     */
    public ModifyData(String tblname, String fldname, C_Expression newval, A_Predicate pred) {
        this.tblname = tblname;
        this.fldname = fldname;
        this.newval = newval;
        this.pred = pred;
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
     * 返回其值将被修改的字段
     *
     * @return 目标字段的名称
     */
    public String targetField() {
        return fldname;
    }

    /**
     * 返回一个表达式。
     * 对记录求值此表达式将产生
     * 将存储在记录目标字段中的值。
     *
     * @return 目标表达式
     */
    public C_Expression newValue() {
        return newval;
    }

    /**
     * 返回描述哪些记录应该被修改的谓词。
     *
     * @return 修改谓词
     */
    public A_Predicate pred() {
        return pred;
    }
}