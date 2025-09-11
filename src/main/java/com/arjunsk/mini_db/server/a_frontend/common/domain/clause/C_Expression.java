package com.arjunsk.mini_db.server.a_frontend.common.domain.clause;

import com.arjunsk.mini_db.server.d_storage_engine.RORecordScan;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;

/**
 * 对应SQL表达式的接口
 */
public class C_Expression {
    private D_Constant val = null;
    private String fldname = null;

    public C_Expression(D_Constant val) {
        this.val = val;
    }

    public C_Expression(String fldname) {
        this.fldname = fldname;
    }

    /**
     * 根据指定扫描的当前记录求值表达式。
     *
     * @param s 扫描器
     * @return 表达式的值，作为常量
     */
    public D_Constant evaluate(RORecordScan s) {
        return (val != null) ? val : s.getVal(fldname);
    }

    /**
     * 如果表达式是字段引用，则返回true。
     *
     * @return 如果表达式表示字段则返回true
     */
    public boolean isFieldName() {
        return fldname != null;
    }

    /**
     * 返回常量表达式对应的常量，
     * 如果表达式不表示常量，则返回null。
     *
     * @return 表达式作为常量
     */
    public D_Constant asConstant() {
        return val;
    }

    /**
     * 返回常量表达式对应的字段名，
     * 如果表达式不表示字段，则返回null。
     *
     * @return 表达式作为字段名
     */
    public String asFieldName() {
        return fldname;
    }

    /**
     * 判断此表达式中提到的所有字段
     * 是否都包含在指定的模式中。
     *
     * @param sch 模式
     * @return 如果表达式中的所有字段都在模式中则返回true
     */
    public boolean appliesTo(TableDefinition sch) {
        return (val != null) ? true : sch.hasField(fldname);
    }

    public String toString() {
        return (val != null) ? val.toString() : fldname;
    }
}
