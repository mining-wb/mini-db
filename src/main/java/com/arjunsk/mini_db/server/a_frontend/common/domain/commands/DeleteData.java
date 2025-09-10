package com.arjunsk.mini_db.server.a_frontend.common.domain.commands;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.A_Predicate;
import lombok.ToString;

/**
 * SQL delete语句的数据
 */
@ToString
public class DeleteData {
    private String tblname;
    private A_Predicate pred;

    /**
     * 保存表名和谓词。
     */
    public DeleteData(String tblname, A_Predicate pred) {
        this.tblname = tblname;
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
     * 返回描述哪些记录应该被删除的谓词。
     *
     * @return 删除谓词
     */
    public A_Predicate pred() {
        return pred;
    }
}

//ok