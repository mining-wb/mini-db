package com.arjunsk.mini_db.tools;

import com.arjunsk.mini_db.server.b_query_engine.IQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.BasicQueryEngine;

/**
 * 测试类：用于测试查询引擎
 * 需要一步步调试，观察数据库状态。
 * 每个步骤执行完后，注释掉该步骤，执行下一个步骤。
 * @author 林树琛
 */
public class DebugTool_b {
    public static void main(String[] args) {
        IQueryEngine db = new BasicQueryEngine("minidb_test_b");

        System.out.println("=== 调试数据库状态 ===");
        System.out.println();

        //创建表格
//        TableDto createTableDto = db.doUpdate("create table stu5(" +
//                "name varchar(10) primary key," +
//                "age int" +
//                ")");
//        System.out.println(createTableDto.message);
//        System.out.println();
//
//        TableDto insertResult = db.doUpdate("insert into stu5 values ('shulin', 266)");
//        System.out.println("测试："+insertResult.message);
//        System.out.println();

        TableDto selectResult = db.doQuery("select * from stu5");
        System.out.println(selectResult.columnNames);
        for (int i = 0; i < selectResult.rowValues.size(); i++) {
            System.out.println(i+1+": "+selectResult.rowValues.get(i));
        }
        System.out.println();

        //插入数据
//        TableDto insertResult = db.doUpdate("insert into stu1 values ('linshu', 18), ('shulin', 266)");
//        System.out.println("测试："+insertResult.message);
//        System.out.println();

        //删除数据
//        TableDto deleteResult = db.doUpdate("delete from stu1 where name='linshu'");
//        System.out.println("删除："+deleteResult.message);
//        System.out.println();

        //修改数据
//        TableDto updateResult = db.doUpdate("update stu1 set age=25 where name='shulin'");
//        System.out.println("修改："+updateResult.message);
//        System.out.println();

        //查询
//        TableDto selectResult = db.doQuery("select * from stu1");
//        System.out.println(selectResult.columnNames);
//        for (int i = 0; i < selectResult.rowValues.size(); i++) {
//            System.out.println(i+1+": "+selectResult.rowValues.get(i));
//        }
//        System.out.println();

        // 测试特定字段+特定条件查询
//        TableDto specificQuery = db.doQuery("SELECT name, age FROM stu1 WHERE name='shulin'");
//        for (int i = 0; i < specificQuery.rowValues.size(); i++) {
//            System.out.println("第" + (i+1) + "行: " + specificQuery.rowValues.get(i));
//        }
        db.close();
    }
}
