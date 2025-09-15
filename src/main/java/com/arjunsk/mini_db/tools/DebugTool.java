package com.arjunsk.mini_db.tools;

import com.arjunsk.mini_db.server.b_query_engine.IQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.BasicQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;
import com.arjunsk.mini_db.cli.utils.TablePrinter;

/**
 * 调试工具，用于测试数据库的完整功能
 * 包括建表、增删改查、删除表等操作
 */
public class DebugTool {
    
    private static IQueryEngine db;
    private static TablePrinter printer = new TablePrinter();
    
    public static void main(String[] args) {
        System.out.println("=== Mini-DB 调试工具 ===");
        System.out.println("测试完整的数据库操作功能");
        System.out.println();
        
        try {
            // 初始化数据库
            db = new BasicQueryEngine("minidb");
            
            // 1. 创建表
            testCreateTable();
            
            // 2. 插入数据（不带条件）
            testInsertData();
            
            // 3. 查询数据（不带条件）
            testSelectAll();
            
            // 4. 查询数据（带条件）
            testSelectWithCondition();
            
            // 5. 更新数据（不带条件）
            testUpdateAll();
            
            // 6. 更新数据（带条件）
            testUpdateWithCondition();
            
            // 6.5. 测试四则运算
            testArithmeticOperations();
            
            // 7. 删除数据（带条件）
            testDeleteWithCondition();
            
            // 8. 删除数据（不带条件）
            testDeleteAll();
            
            // 9. 测试创建索引（在删除表之前）
            testCreateIndex();
            
            // 10. 删除表
            testDropTable();
            
            System.out.println("\n=== 测试完成 ===");
            System.out.println("提示: 如需清理数据库文件，请使用 DatabaseCleaner 工具");
            
        } catch (Exception e) {
            System.err.println("测试过程中发生错误: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (db != null) {
                db.close();
            }
        }
    }
    
    
    /**
     * 测试创建表
     */
    private static void testCreateTable() {
        System.out.println("1. 测试创建表...");
        
        // 创建学生表
        String createStudentsTable = "CREATE TABLE students (id int, name varchar(20), age int, grade varchar(10))";
        executeUpdate("创建学生表", createStudentsTable);
        
        // 创建课程表
        String createCoursesTable = "CREATE TABLE courses (course_id int, course_name varchar(30), credits int)";
        executeUpdate("创建课程表", createCoursesTable);
        
        // 测试重复创建表（应该失败）
        System.out.println("  测试重复创建表...");
        executeUpdate("重复创建学生表（应该失败）", createStudentsTable);
        
        System.out.println();
    }
    
    /**
     * 测试插入数据（不带条件）
     */
    private static void testInsertData() {
        System.out.println("2. 测试插入数据（不带条件）...");
        
        // 插入学生数据 - 使用指定字段名的方式
        String[] studentInserts = {
            "INSERT INTO students (id, name, age, grade) VALUES (1, 'Alice', 20, 'A')",
            "INSERT INTO students (id, name, age, grade) VALUES (2, 'Bob', 21, 'B')",
            "INSERT INTO students (id, name, age, grade) VALUES (3, 'Charlie', 19, 'A')",
            "INSERT INTO students (id, name, age, grade) VALUES (4, 'David', 22, 'C')",
            "INSERT INTO students (id, name, age, grade) VALUES (5, 'Eve', 20, 'B')"
        };
        
        for (String insert : studentInserts) {
            executeUpdate("插入学生数据", insert);
        }
        
        // 插入课程数据 - 使用指定字段名的方式
        String[] courseInserts = {
            "INSERT INTO courses (course_id, course_name, credits) VALUES (101, 'Database Systems', 3)",
            "INSERT INTO courses (course_id, course_name, credits) VALUES (102, 'Data Structures', 4)",
            "INSERT INTO courses (course_id, course_name, credits) VALUES (103, 'Algorithms', 4)",
            "INSERT INTO courses (course_id, course_name, credits) VALUES (104, 'Operating Systems', 3)"
        };
        
        for (String insert : courseInserts) {
            executeUpdate("插入课程数据", insert);
        }
        
        System.out.println();
    }
    
    /**
     * 测试查询所有数据（不带条件）
     */
    private static void testSelectAll() {
        System.out.println("3. 测试查询所有数据（不带条件）...");
        
        // 查询所有学生
        executeQuery("查询所有学生", "SELECT * FROM students");
        
        // 查询所有课程
        executeQuery("查询所有课程", "SELECT * FROM courses");
        
        // 查询特定字段
        executeQuery("查询学生姓名和年龄", "SELECT name, age FROM students");
        
        System.out.println();
    }
    
    /**
     * 测试带条件的查询
     */
    private static void testSelectWithCondition() {
        System.out.println("4. 测试带条件的查询...");
        
        // 查询年龄大于20的学生
        executeQuery("查询年龄大于20的学生", "SELECT * FROM students WHERE age > 20");
        
        // 查询成绩为A的学生
        executeQuery("查询成绩为A的学生", "SELECT * FROM students WHERE grade = 'A'");
        
        // 查询特定姓名的学生
        executeQuery("查询姓名为Alice的学生", "SELECT * FROM students WHERE name = 'Alice'");
        
        // 查询年龄在19-21之间的学生
        executeQuery("查询年龄在19-21之间的学生", "SELECT * FROM students WHERE age >= 19 AND age <= 21");
        
        // 查询学分为4的课程
        executeQuery("查询学分为4的课程", "SELECT * FROM courses WHERE credits = 4");
        
        System.out.println();
    }
    
    /**
     * 测试更新所有数据（不带条件）
     */
    private static void testUpdateAll() {
        System.out.println("5. 测试更新所有数据（不带条件）...");
        
        // 将所有学生的年龄增加1岁
        executeUpdate("将所有学生年龄增加1岁", "UPDATE students SET age = age + 1");
        
        // 查看更新后的结果
        executeQuery("查看更新后的学生数据", "SELECT * FROM students");
        
        System.out.println();
    }
    
    /**
     * 测试带条件的更新
     */
    private static void testUpdateWithCondition() {
        System.out.println("6. 测试带条件的更新...");
        
        // 将成绩为A的学生的年龄设置为18
        executeUpdate("将成绩为A的学生年龄设置为18", "UPDATE students SET age = 18 WHERE grade = 'A'");
        
        // 将学分为4的课程学分改为5
        executeUpdate("将学分为4的课程学分改为5", "UPDATE courses SET credits = 5 WHERE credits = 4");
        
        // 查看更新后的结果
        executeQuery("查看更新后的学生数据", "SELECT * FROM students");
        executeQuery("查看更新后的课程数据", "SELECT * FROM courses");
        
        System.out.println();
    }
    
    /**
     * 测试四则运算
     */
    private static void testArithmeticOperations() {
        System.out.println("6.5. 测试四则运算...");
        
        // 先清理数据，然后重新插入测试数据
        executeUpdate("清理现有数据", "DELETE FROM students");
        executeUpdate("插入测试学生数据", "INSERT INTO students (id, name, age, grade) VALUES (6, 'Alice', 20, 'A')");
        executeUpdate("插入测试学生数据", "INSERT INTO students (id, name, age, grade) VALUES (7, 'Bob', 25, 'B')");
        executeUpdate("插入测试学生数据", "INSERT INTO students (id, name, age, grade) VALUES (8, 'Charlie', 30, 'C')");
        
        System.out.println("初始数据:");
        executeQuery("查看初始学生数据", "SELECT * FROM students");
        
        // 测试加法运算
        System.out.println("\n--- 测试加法运算 ---");
        executeUpdate("测试 age + 1", "UPDATE students SET age = age + 1");
        executeQuery("查看 age + 1 后的结果", "SELECT * FROM students");
        
        executeUpdate("测试 1 + age", "UPDATE students SET age = 1 + age");
        executeQuery("查看 1 + age 后的结果", "SELECT * FROM students");
        
        // 测试减法运算
        System.out.println("\n--- 测试减法运算 ---");
        executeUpdate("测试 age - 2", "UPDATE students SET age = age - 2");
        executeQuery("查看 age - 2 后的结果", "SELECT * FROM students");
        
        executeUpdate("测试 50 - age", "UPDATE students SET age = 50 - age");
        executeQuery("查看 50 - age 后的结果", "SELECT * FROM students");
        
        // 测试乘法运算
        System.out.println("\n--- 测试乘法运算 ---");
        executeUpdate("测试 age * 2", "UPDATE students SET age = age * 2");
        executeQuery("查看 age * 2 后的结果", "SELECT * FROM students");
        
        executeUpdate("测试 3 * age", "UPDATE students SET age = 3 * age");
        executeQuery("查看 3 * age 后的结果", "SELECT * FROM students");
        
        // 测试除法运算
        System.out.println("\n--- 测试除法运算 ---");
        executeUpdate("测试 age / 2", "UPDATE students SET age = age / 2");
        executeQuery("查看 age / 2 后的结果", "SELECT * FROM students");
        
        executeUpdate("测试 100 / age", "UPDATE students SET age = 100 / age");
        executeQuery("查看 100 / age 后的结果", "SELECT * FROM students");
        
        // 测试字段间运算（需要先添加一个数字字段）
        System.out.println("\n--- 测试字段间运算 ---");
        executeUpdate("添加score字段", "ALTER TABLE students ADD COLUMN score int");
        executeUpdate("设置score值", "UPDATE students SET score = 80");
        executeUpdate("测试 age + score", "UPDATE students SET age = age + score");
        executeQuery("查看 age + score 后的结果", "SELECT * FROM students");
        
        System.out.println();
    }
    

    
    /**
     * 测试带条件的删除
     */
    private static void testDeleteWithCondition() {
        System.out.println("7. 测试带条件的删除...");
        
        // 先插入一些测试数据
        executeUpdate("插入测试学生数据", "INSERT INTO students (id, name, age, grade) VALUES (200, 'Test1', 18, 'C')");
        executeUpdate("插入测试学生数据", "INSERT INTO students (id, name, age, grade) VALUES (201, 'Test2', 19, 'B')");
        
        // 查看删除前的数据
        executeQuery("查看删除前的学生数据", "SELECT * FROM students");
        
        // 删除年龄小于20的学生
        executeUpdate("删除年龄小于20的学生", "DELETE FROM students WHERE age < 20");
        
        // 查看删除后的结果
        executeQuery("查看删除后的学生数据", "SELECT * FROM students");
        
        System.out.println();
    }
    
    /**
     * 测试删除所有数据（不带条件）
     */
    private static void testDeleteAll() {
        System.out.println("8. 测试删除所有数据（不带条件）...");
        
        // 先插入一些测试数据
        executeUpdate("插入测试学生数据", "INSERT INTO students (id, name, age, grade) VALUES (300, 'Final1', 25, 'A')");
        executeUpdate("插入测试学生数据", "INSERT INTO students (id, name, age, grade) VALUES (301, 'Final2', 26, 'B')");
        
        // 查看删除前的数据
        executeQuery("查看删除前的学生数据", "SELECT * FROM students");
        
        // 删除所有学生数据
        executeUpdate("删除所有学生数据", "DELETE FROM students");
        
        // 查看删除后的结果
        executeQuery("查看删除后的学生数据", "SELECT * FROM students");
        
        System.out.println();
    }

        /**
     * 测试创建索引
     */
    private static void testCreateIndex() {
        System.out.println("9. 测试创建索引...");
        
        // 先清理并重新插入一些简单的测试数据
        System.out.println("  准备测试数据...");
        executeUpdate("删除所有学生数据", "DELETE FROM students");
        executeUpdate("插入测试学生数据", "INSERT INTO students (id, name, age, grade) VALUES (100, 'Alice', 20, 'A')");
        executeUpdate("插入测试学生数据", "INSERT INTO students (id, name, age, grade) VALUES (101, 'Bob', 21, 'B')");
        executeUpdate("插入测试学生数据", "INSERT INTO students (id, name, age, grade) VALUES (102, 'Charlie', 22, 'A')");
        
        // 查看插入的数据
        executeQuery("查看插入的学生数据", "SELECT * FROM students");
        
        // 测试创建索引（只测试整数索引，避免字符串索引的问题）
        System.out.println("  测试创建索引...");
        executeUpdate("为学生表id字段创建索引", "CREATE INDEX idx_students_id ON students(id)");
        executeUpdate("为学生表age字段创建索引", "CREATE INDEX idx_students_age ON students(age)");
        
        // 测试重复创建索引（应该失败）
        System.out.println("  测试重复创建索引（应该失败）...");
        executeUpdate("重复创建id索引（应该失败）", "CREATE INDEX idx_students_id ON students(id)");
        
        // 测试索引创建后的查询性能
        System.out.println("  测试索引创建后的查询...");
        
        // 先测试不使用索引的查询，确保数据正确
        executeQuery("不使用索引查询学生", "SELECT * FROM students WHERE id = 100");
        
        // 再测试使用索引的查询
        executeQuery("使用id索引查询学生", "SELECT * FROM students WHERE id = 100");
        executeQuery("使用age索引查询学生", "SELECT * FROM students WHERE age = 21");
        executeQuery("使用age索引查询学生", "SELECT * FROM students WHERE age = 22");
        
        // 测试复合条件查询
        executeQuery("复合条件查询", "SELECT * FROM students WHERE id > 100 AND age < 25");
        
        System.out.println();
    }
    
    /**
     * 测试删除表
     */
    private static void testDropTable() {
        System.out.println("10. 测试删除表...");
        
        // 注意：DROP TABLE功能可能尚未完全实现
        // 删除学生表
        executeUpdate("删除学生表", "DROP TABLE students");
        
        // 删除课程表
        executeUpdate("删除课程表", "DROP TABLE courses");

        System.out.println();
    }
    
    /**
     * 执行查询操作并打印结果
     */
    private static void executeQuery(String description, String sql) {
        try {
            System.out.println("  " + description + ": " + sql);
            TableDto result = db.doQuery(sql);
            
            if (result != null && result.columnNames != null && !result.columnNames.isEmpty()) {
                System.out.println("  查询成功，结果:");
                printer.print(result);
            } else {
                System.out.println("  查询成功，无结果");
            }
        } catch (Exception e) {
            System.out.println("  查询失败: " + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
            // 不再打印堆栈跟踪，避免红色错误信息
            // e.printStackTrace();
        }
        System.out.println();
    }
    
    /**
     * 执行更新操作并打印结果
     */
    private static void executeUpdate(String description, String sql) {
        try {
            System.out.println("  " + description + ": " + sql);
            TableDto result = db.doUpdate(sql);
            
            if (result != null && result.message != null) {
                System.out.println("  执行成功: " + result.message);
            } else {
                System.out.println("  执行成功");
            }
        } catch (Exception e) {
            System.out.println("  执行失败: " + (e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName()));
            // 不再打印堆栈跟踪，避免红色错误信息
            // e.printStackTrace();
        }
        System.out.println();
    }
}
