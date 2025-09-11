package com.arjunsk.mini_db.server.a_frontend.common.domain.clause;

import com.arjunsk.mini_db.server.d_storage_engine.RORecordScan;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 谓词是项的布尔组合
 */
public class A_Predicate {
    private List<B_Term> terms = new ArrayList<B_Term>();

    /**
     * 创建一个空谓词，对应于"true"。
     */
    public A_Predicate() {
    }

    /**
     * 创建一个包含单个项的谓词。
     *
     * @param t 项
     */
    public A_Predicate(B_Term t) {
        terms.add(t);
    }

    /**
     * 修改谓词，使其成为自身和指定谓词的合取。
     *
     * @param pred 另一个谓词
     */
    public void conjoinWith(A_Predicate pred) {
        terms.addAll(pred.terms);
    }

    /**
     * 如果谓词在指定的扫描中求值为true，则返回true。
     *
     * @param s 扫描器
     * @return 如果谓词在扫描中为true则返回true
     */
    public boolean isSatisfied(RORecordScan s) {
        for (B_Term t : terms)
            if (!t.isSatisfied(s)) return false;
        return true;
    }


    public D_Constant equatesWithConstant(String fldname) {
        for (B_Term t : terms) {
            D_Constant c = t.equatesWithConstant(fldname);
            if (c != null)
                return c;
        }
        return null;
    }

    public String toString() {
        Iterator<B_Term> iter = terms.iterator();
        if (!iter.hasNext()) return "";
        String result = iter.next().toString();
        while (iter.hasNext()) result += " and " + iter.next().toString();
        return result;
    }
}
