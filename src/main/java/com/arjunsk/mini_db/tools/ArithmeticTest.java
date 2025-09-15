package com.arjunsk.mini_db.tools;

// 测试各种算术表达式
public class ArithmeticTest {
    public static void main(String[] args) {
        // 这些应该都能工作，但实际上只有 age + 1 能工作
        String[] testCases = {
            "UPDATE students SET age = age + 1",    // ✅ 应该工作
            "UPDATE students SET age = age - 1",    // ❌ 不会工作
            "UPDATE students SET age = age * 2",    // ❌ 不会工作  
            "UPDATE students SET age = age / 2",    // ❌ 不会工作
            "UPDATE students SET age = 1 + age",    // ❌ 不会工作
            "UPDATE students SET age = age + age"   // ❌ 不会工作
        };
        
        System.out.println("当前只支持: 字段 + 常量 格式的加法运算");
        System.out.println("需要改进 MySqlStatementVisitor 的解析逻辑");
    }
}
