package com.arjunsk.mini_db.tools;

/**
 * 综合测试套件
 * 整合存储引擎和键值存储的所有测试
 */
public class ComprehensiveTest {
    
    public static void main(String[] args) {
        System.out.println("===============================================");
        System.out.println("       Mini-DB 存储系统综合测试套件");
        System.out.println("===============================================");
        System.out.println("测试范围:");
        System.out.println("- d_storage_engine: 存储引擎 (页式存储、缓存、事务)");
        System.out.println("- c_key_value_store: 键值存储 (CRUD、性能、并发)");
        System.out.println("===============================================\n");
        
        long totalStartTime = System.currentTimeMillis();
        
        try {
            // 1. 存储引擎测试
            System.out.println("🚀 开始存储引擎测试...");
            StorageEngineTest.main(new String[]{});
            
            System.out.println("\n" + "=".repeat(50));
            
            // 2. 键值存储测试
            System.out.println("🚀 开始键值存储测试...");
            KeyValueStoreTest.main(new String[]{});
            
        } catch (Exception e) {
            System.err.println("❌ 综合测试过程中发生错误: " + e.getMessage());
            e.printStackTrace();
        }
        
        long totalEndTime = System.currentTimeMillis();
        long totalTime = totalEndTime - totalStartTime;
        
        System.out.println("\n" + "=".repeat(50));
        System.out.println("📊 综合测试完成统计:");
        System.out.println("- 总执行时间: " + totalTime + " ms (" + (totalTime / 1000.0) + " 秒)");
        System.out.println("- 测试模块: 存储引擎 + 键值存储");
        System.out.println("- 测试覆盖: 基础功能、性能、并发、边界条件");
        System.out.println("===============================================");
        System.out.println("✅ Mini-DB 存储系统综合测试完成!");
        System.out.println("===============================================");
    }
}
