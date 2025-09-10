package com.arjunsk.mini_db.server.a_frontend.common.domain.commands;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.A_Predicate;
import lombok.ToString;

import java.util.List;

/**
 * SQL select语句的数据
 */
@ToString
public class QueryData {
    private List<String> fields;
    private String table;
    private A_Predicate pred;

    /**
     * 保存字段和表列表以及谓词。
     */
    public QueryData(List<String> fields, String table, A_Predicate pred) {
        this.fields = fields;
        this.table = table;
        this.pred = pred;
    }

    /**
     * 返回select子句中提到的字段。
     *
     * @return 字段名列表
     */
    public List<String> fields() {
        return fields;
    }

    /**
     * 返回from子句中提到的表。
     *
     * @return 表名集合
     */
    public String table() {
        return table;
    }

    /**
     * 返回描述哪些记录应该在输出表中的谓词。
     *
     * @return 查询谓词
     */
    public A_Predicate pred() {
        return pred;
    }

}
//DONE