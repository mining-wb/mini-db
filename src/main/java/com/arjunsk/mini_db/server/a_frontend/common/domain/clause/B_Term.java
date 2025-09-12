package com.arjunsk.mini_db.server.a_frontend.common.domain.clause;

import com.arjunsk.mini_db.server.d_storage_engine.RORecordScan;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;

/**
 * 项是两个表达式之间的比较
 */
public class B_Term {
    private C_Expression lhs, rhs;
    private String operator;

    /**
     * 创建一个新的项，用于比较两个表达式是否相等
     *
     * @param lhs 左侧表达式
     * @param rhs 右侧表达式
     */
    public B_Term(C_Expression lhs, C_Expression rhs) {
        this.lhs = lhs;
        this.rhs = rhs;
        this.operator = "=";
    }

    /**
     * 创建一个新的项，用于比较两个表达式
     *
     * @param lhs 左侧表达式
     * @param rhs 右侧表达式
     * @param operator 比较操作符 (=, >, <, >=, <=, !=)
     */
    public B_Term(C_Expression lhs, C_Expression rhs, String operator) {
        this.lhs = lhs;
        this.rhs = rhs;
        this.operator = operator;
    }

    /**
     * 如果该项的两个表达式在指定的扫描中
     * 求值满足比较条件，则返回true
     *
     * @param s 扫描器
     * @return 如果两个表达式在扫描中满足比较条件则返回true
     */
    public boolean isSatisfied(RORecordScan s) {
        D_Constant lhsval = lhs.evaluate(s);
        D_Constant rhsval = rhs.evaluate(s);
        
        switch (operator) {
            case "=":
                return lhsval.equals(rhsval);
            case ">":
                return lhsval.compareTo(rhsval) > 0;
            case "<":
                return lhsval.compareTo(rhsval) < 0;
            case ">=":
                return lhsval.compareTo(rhsval) >= 0;
            case "<=":
                return lhsval.compareTo(rhsval) <= 0;
            case "!=":
            case "<>":
                return !lhsval.equals(rhsval);
            default:
                // 默认使用相等比较
                return lhsval.equals(rhsval);
        }
    }

    /**
     * 判断该项是否为"F=c"的形式，
     * 其中F是指定的字段，c是某个常量。
     * 如果是，则返回该常量。
     * 如果不是，则返回null。
     *
     * @param fldname 字段名
     * @return 常量或null
     */
    public D_Constant equatesWithConstant(String fldname) {
        if (lhs.isFieldName() &&
                lhs.asFieldName().equals(fldname) &&
                !rhs.isFieldName())
            return rhs.asConstant();
        else if (rhs.isFieldName() &&
                rhs.asFieldName().equals(fldname) &&
                !lhs.isFieldName())
            return lhs.asConstant();
        else
            return null;
    }

    /**
     * 判断该项是否为"F1=F2"的形式，
     * 其中F1是指定的字段，F2是另一个字段。
     * 如果是，则返回该字段的名称。
     * 如果不是，则返回null。
     *
     * @param fldname 字段名
     * @return 另一个字段的名称，或null
     */
    public String equatesWithField(String fldname) {
        if (lhs.isFieldName() &&
                lhs.asFieldName().equals(fldname) &&
                rhs.isFieldName())
            return rhs.asFieldName();
        else if (rhs.isFieldName() &&
                rhs.asFieldName().equals(fldname) &&
                lhs.isFieldName())
            return lhs.asFieldName();
        else
            return null;
    }

    /**
     * 如果该项的两个表达式都适用于指定的模式，则返回true
     *
     * @param sch 模式
     * @return 如果两个表达式都适用于模式则返回true
     */
    public boolean appliesTo(TableDefinition sch) {
        return lhs.appliesTo(sch) && rhs.appliesTo(sch);
    }

    public String toString() {
        return lhs.toString() + operator + rhs.toString();
    }
}
