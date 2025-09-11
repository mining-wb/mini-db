package com.arjunsk.mini_db.tools;

import com.arjunsk.mini_db.server.c_key_value_store.impl.keyvalue.KeyValueStore;
import com.arjunsk.mini_db.server.c_key_value_store.impl.keyvalue.SimpleKeyValueStore;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.FileMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr.BufferMgr;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 键值存储系统综合测试
 * 测试基本CRUD操作、性能、并发安全等功能
 */
public class KeyValueStoreTest {
    
    private static final String TEST_DB_DIR = "test_kv_db";
    private static final int BLOCK_SIZE = 4096;
    private static final int BUFFER_SIZE = 50;
    
    public static void main(String[] args) {
        System.out.println("=== 键值存储系统综合测试开始 ===");
        
        // 清理测试环境
        cleanupTestDirectory();
        
        KeyValueStoreTest test = new KeyValueStoreTest();
        
        try {
            // 1. 基础CRUD操作测试
            test.testBasicCRUDOperations();
            
            // 2. 数据类型测试
            test.testDataTypes();
            
            // 3. 边界条件测试
            test.testBoundaryConditions();
            
            // 4. 性能测试
            test.testPerformance();
            
            // 5. 大数据量测试
            test.testLargeDataSet();
            
            // 6. 并发安全测试
            test.testConcurrentSafety();
            
            // 7. 内存使用测试
            test.testMemoryUsage();
            
            System.out.println("\n=== 键值存储系统综合测试完成 ===");
            
        } catch (Exception e) {
            System.err.println("测试过程中发生错误: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // 清理测试环境
            cleanupTestDirectory();
        }
    }
    
    /**
     * 创建键值存储实例
     */
    private KeyValueStore createKeyValueStore(String storeName) {
        File dbDir = new File(TEST_DB_DIR);
        FileMgr fm = new FileMgr(dbDir, BLOCK_SIZE);
        BufferMgr bm = new BufferMgr(fm, BUFFER_SIZE);
        Transaction tx = new Transaction(fm, bm);
        
        return new SimpleKeyValueStore(tx, storeName);
    }
    
    /**
     * 测试基础CRUD操作
     */
    public void testBasicCRUDOperations() {
        System.out.println("\n--- 1. 基础CRUD操作测试 ---");
        
        KeyValueStore kvStore = createKeyValueStore("basic_test");
        
        // 测试PUT操作
        System.out.println("✓ 测试PUT操作:");
        kvStore.put("name", "张三");
        kvStore.put("age", "25");
        kvStore.put("city", "北京");
        kvStore.put("email", "zhangsan@example.com");
        
        System.out.println("  - 插入4个键值对");
        System.out.println("  - 当前存储大小: " + kvStore.size());
        
        // 测试GET操作
        System.out.println("\n✓ 测试GET操作:");
        String name = kvStore.get("name");
        String age = kvStore.get("age");
        String city = kvStore.get("city");
        String email = kvStore.get("email");
        
        System.out.println("  - name: " + name + " (期望: 张三)");
        System.out.println("  - age: " + age + " (期望: 25)");
        System.out.println("  - city: " + city + " (期望: 北京)");
        System.out.println("  - email: " + email + " (期望: zhangsan@example.com)");
        
        assert "张三".equals(name) : "name读取失败";
        assert "25".equals(age) : "age读取失败";
        assert "北京".equals(city) : "city读取失败";
        assert "zhangsan@example.com".equals(email) : "email读取失败";
        
        // 测试CONTAINS操作
        System.out.println("\n✓ 测试CONTAINS操作:");
        boolean hasName = kvStore.containsKey("name");
        boolean hasPhone = kvStore.containsKey("phone");
        
        System.out.println("  - 包含'name': " + hasName + " (期望: true)");
        System.out.println("  - 包含'phone': " + hasPhone + " (期望: false)");
        
        assert hasName : "containsKey测试失败 - name应该存在";
        assert !hasPhone : "containsKey测试失败 - phone不应该存在";
        
        // 测试UPDATE操作
        System.out.println("\n✓ 测试UPDATE操作:");
        kvStore.put("age", "26");  // 更新年龄
        String updatedAge = kvStore.get("age");
        
        System.out.println("  - 更新age为26");
        System.out.println("  - 更新后的age: " + updatedAge + " (期望: 26)");
        System.out.println("  - 存储大小: " + kvStore.size() + " (期望: 4)");
        
        assert "26".equals(updatedAge) : "更新操作失败";
        assert kvStore.size() == 4 : "更新后大小应该保持不变";
        
        // 测试DELETE操作
        System.out.println("\n✓ 测试DELETE操作:");
        kvStore.delete("email");
        
        System.out.println("  - 删除email键");
        System.out.println("  - 删除后大小: " + kvStore.size() + " (期望: 3)");
        System.out.println("  - 包含'email': " + kvStore.containsKey("email") + " (期望: false)");
        System.out.println("  - 获取'email': " + kvStore.get("email") + " (期望: null)");
        
        assert kvStore.size() == 3 : "删除后大小错误";
        assert !kvStore.containsKey("email") : "删除后仍然包含email";
        assert kvStore.get("email") == null : "删除后仍能获取email值";
        
        System.out.println("✓ 基础CRUD操作测试通过");
    }
    
    /**
     * 测试不同数据类型
     */
    public void testDataTypes() {
        System.out.println("\n--- 2. 数据类型测试 ---");
        
        KeyValueStore kvStore = createKeyValueStore("datatype_test");
        
        // 测试各种数据类型的字符串表示
        System.out.println("✓ 测试不同数据类型:");
        
        kvStore.put("integer", "12345");
        kvStore.put("float", "3.14159");
        kvStore.put("boolean", "true");
        kvStore.put("chinese", "中文测试");
        kvStore.put("english", "English Test");
        kvStore.put("mixed", "Mixed中英文123");
        kvStore.put("special_chars", "!@#$%^&*()_+-=[]{}|;:,.<>?");
        kvStore.put("empty", "");
        kvStore.put("whitespace", "   spaces   ");
        kvStore.put("newline", "line1\nline2\nline3");
        
        System.out.println("  - 插入10种不同类型的数据");
        System.out.println("  - 存储大小: " + kvStore.size());
        
        // 验证读取
        System.out.println("\n✓ 验证数据读取:");
        System.out.println("  - integer: " + kvStore.get("integer"));
        System.out.println("  - float: " + kvStore.get("float"));
        System.out.println("  - boolean: " + kvStore.get("boolean"));
        System.out.println("  - chinese: " + kvStore.get("chinese"));
        System.out.println("  - english: " + kvStore.get("english"));
        System.out.println("  - mixed: " + kvStore.get("mixed"));
        System.out.println("  - special_chars: " + kvStore.get("special_chars"));
        System.out.println("  - empty: '" + kvStore.get("empty") + "'");
        System.out.println("  - whitespace: '" + kvStore.get("whitespace") + "'");
        System.out.println("  - newline: " + kvStore.get("newline").replace("\n", "\\n"));
        
        // 验证数据完整性
        assert "12345".equals(kvStore.get("integer")) : "整数类型测试失败";
        assert "3.14159".equals(kvStore.get("float")) : "浮点数类型测试失败";
        assert "true".equals(kvStore.get("boolean")) : "布尔类型测试失败";
        assert "中文测试".equals(kvStore.get("chinese")) : "中文测试失败";
        assert "".equals(kvStore.get("empty")) : "空字符串测试失败";
        
        System.out.println("✓ 数据类型测试通过");
    }
    
    /**
     * 测试边界条件
     */
    public void testBoundaryConditions() {
        System.out.println("\n--- 3. 边界条件测试 ---");
        
        KeyValueStore kvStore = createKeyValueStore("boundary_test");
        
        // 测试空键和空值
        System.out.println("✓ 测试边界条件:");
        
        try {
            kvStore.put("", "empty_key_test");
            System.out.println("  - 空键测试: " + kvStore.get(""));
        } catch (Exception e) {
            System.out.println("  - 空键测试抛出异常: " + e.getMessage());
        }
        
        // 测试null值处理
        try {
            String nullValue = kvStore.get("nonexistent_key");
            System.out.println("  - 不存在的键返回: " + nullValue + " (期望: null)");
            assert nullValue == null : "不存在的键应该返回null";
        } catch (Exception e) {
            System.out.println("  - 获取不存在键时异常: " + e.getMessage());
        }
        
        // 测试长键名
        String longKey = "very_long_key_name_".repeat(10);
        kvStore.put(longKey, "long_key_value");
        System.out.println("  - 长键名测试 (长度: " + longKey.length() + "): " + 
                          (kvStore.get(longKey) != null ? "成功" : "失败"));
        
        // 测试长值
        String longValue = "long_value_content_".repeat(100);
        kvStore.put("long_value_key", longValue);
        String retrievedLongValue = kvStore.get("long_value_key");
        System.out.println("  - 长值测试 (长度: " + longValue.length() + "): " + 
                          (longValue.equals(retrievedLongValue) ? "成功" : "失败"));
        
        // 测试重复删除
        kvStore.put("delete_test", "value");
        kvStore.delete("delete_test");
        kvStore.delete("delete_test");  // 重复删除
        System.out.println("  - 重复删除测试: 无异常");
        
        // 测试删除不存在的键
        kvStore.delete("never_existed");
        System.out.println("  - 删除不存在键测试: 无异常");
        
        System.out.println("✓ 边界条件测试通过");
    }
    
    /**
     * 测试性能
     */
    public void testPerformance() {
        System.out.println("\n--- 4. 性能测试 ---");
        
        KeyValueStore kvStore = createKeyValueStore("performance_test");
        
        int testCount = 10000;
        System.out.println("✓ 开始性能测试，操作数量: " + testCount);
        
        // PUT性能测试
        long putStartTime = System.currentTimeMillis();
        for (int i = 0; i < testCount; i++) {
            kvStore.put("key_" + i, "value_" + i + "_" + System.currentTimeMillis());
        }
        long putEndTime = System.currentTimeMillis();
        long putTime = putEndTime - putStartTime;
        
        System.out.println("\n✓ PUT性能测试结果:");
        System.out.println("  - 总时间: " + putTime + " ms");
        System.out.println("  - 平均时间: " + (putTime / (double) testCount) + " ms/操作");
        System.out.println("  - 吞吐量: " + (testCount * 1000.0 / putTime) + " 操作/秒");
        System.out.println("  - 存储大小: " + kvStore.size());
        
        // GET性能测试
        long getStartTime = System.currentTimeMillis();
        for (int i = 0; i < testCount; i++) {
            String value = kvStore.get("key_" + i);
        }
        long getEndTime = System.currentTimeMillis();
        long getTime = getEndTime - getStartTime;
        
        System.out.println("\n✓ GET性能测试结果:");
        System.out.println("  - 总时间: " + getTime + " ms");
        System.out.println("  - 平均时间: " + (getTime / (double) testCount) + " ms/操作");
        System.out.println("  - 吞吐量: " + (testCount * 1000.0 / getTime) + " 操作/秒");
        
        // CONTAINS性能测试
        long containsStartTime = System.currentTimeMillis();
        for (int i = 0; i < testCount; i++) {
            boolean exists = kvStore.containsKey("key_" + i);
        }
        long containsEndTime = System.currentTimeMillis();
        long containsTime = containsEndTime - containsStartTime;
        
        System.out.println("\n✓ CONTAINS性能测试结果:");
        System.out.println("  - 总时间: " + containsTime + " ms");
        System.out.println("  - 平均时间: " + (containsTime / (double) testCount) + " ms/操作");
        System.out.println("  - 吞吐量: " + (testCount * 1000.0 / containsTime) + " 操作/秒");
        
        // DELETE性能测试
        long deleteStartTime = System.currentTimeMillis();
        for (int i = 0; i < testCount / 2; i++) {  // 删除一半
            kvStore.delete("key_" + i);
        }
        long deleteEndTime = System.currentTimeMillis();
        long deleteTime = deleteEndTime - deleteStartTime;
        
        System.out.println("\n✓ DELETE性能测试结果:");
        System.out.println("  - 删除数量: " + (testCount / 2));
        System.out.println("  - 总时间: " + deleteTime + " ms");
        System.out.println("  - 平均时间: " + (deleteTime / (double) (testCount / 2)) + " ms/操作");
        System.out.println("  - 吞吐量: " + ((testCount / 2) * 1000.0 / deleteTime) + " 操作/秒");
        System.out.println("  - 删除后大小: " + kvStore.size());
        
        System.out.println("✓ 性能测试完成");
    }
    
    /**
     * 测试大数据量
     */
    public void testLargeDataSet() {
        System.out.println("\n--- 5. 大数据量测试 ---");
        
        KeyValueStore kvStore = createKeyValueStore("large_dataset_test");
        
        int largeCount = 50000;
        System.out.println("✓ 大数据量测试，数据量: " + largeCount);
        
        // 生成大量数据
        System.out.println("✓ 生成大量测试数据...");
        long startTime = System.currentTimeMillis();
        
        Random random = new Random();
        List<String> keys = new ArrayList<>();
        
        for (int i = 0; i < largeCount; i++) {
            String key = "large_key_" + i;
            String value = "large_value_" + i + "_" + random.nextInt(1000000);
            keys.add(key);
            kvStore.put(key, value);
            
            if (i % 10000 == 0) {
                System.out.println("  - 已插入: " + i + " 条记录");
            }
        }
        
        long insertTime = System.currentTimeMillis() - startTime;
        
        System.out.println("\n✓ 大数据量插入完成:");
        System.out.println("  - 插入时间: " + insertTime + " ms");
        System.out.println("  - 存储大小: " + kvStore.size());
        System.out.println("  - 平均插入时间: " + (insertTime / (double) largeCount) + " ms/条");
        
        // 随机访问测试
        System.out.println("\n✓ 随机访问测试...");
        startTime = System.currentTimeMillis();
        
        int accessCount = 10000;
        int hitCount = 0;
        
        for (int i = 0; i < accessCount; i++) {
            String randomKey = keys.get(random.nextInt(keys.size()));
            String value = kvStore.get(randomKey);
            if (value != null) {
                hitCount++;
            }
        }
        
        long accessTime = System.currentTimeMillis() - startTime;
        
        System.out.println("✓ 随机访问测试结果:");
        System.out.println("  - 访问次数: " + accessCount);
        System.out.println("  - 命中次数: " + hitCount);
        System.out.println("  - 命中率: " + (hitCount * 100.0 / accessCount) + "%");
        System.out.println("  - 访问时间: " + accessTime + " ms");
        System.out.println("  - 平均访问时间: " + (accessTime / (double) accessCount) + " ms/次");
        
        // 批量删除测试
        System.out.println("\n✓ 批量删除测试...");
        startTime = System.currentTimeMillis();
        
        int deleteCount = largeCount / 4;  // 删除1/4的数据
        for (int i = 0; i < deleteCount; i++) {
            kvStore.delete("large_key_" + i);
        }
        
        long deleteTime = System.currentTimeMillis() - startTime;
        
        System.out.println("✓ 批量删除结果:");
        System.out.println("  - 删除数量: " + deleteCount);
        System.out.println("  - 删除时间: " + deleteTime + " ms");
        System.out.println("  - 删除后大小: " + kvStore.size());
        System.out.println("  - 平均删除时间: " + (deleteTime / (double) deleteCount) + " ms/条");
        
        System.out.println("✓ 大数据量测试完成");
    }
    
    /**
     * 测试并发安全
     */
    public void testConcurrentSafety() {
        System.out.println("\n--- 6. 并发安全测试 ---");
        
        KeyValueStore kvStore = createKeyValueStore("concurrent_test");
        
        int threadCount = 10;
        int operationsPerThread = 1000;
        
        System.out.println("✓ 并发安全测试配置:");
        System.out.println("  - 线程数: " + threadCount);
        System.out.println("  - 每线程操作数: " + operationsPerThread);
        
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        
        // 预填充一些数据
        for (int i = 0; i < 1000; i++) {
            kvStore.put("shared_key_" + i, "initial_value_" + i);
        }
        
        System.out.println("  - 预填充数据: " + kvStore.size() + " 条");
        
        long startTime = System.currentTimeMillis();
        
        // 启动并发线程
        for (int i = 0; i < threadCount; i++) {
            final int threadId = i;
            executor.submit(() -> {
                try {
                    Random random = new Random();
                    
                    for (int j = 0; j < operationsPerThread; j++) {
                        int operation = random.nextInt(4);  // 0:put, 1:get, 2:contains, 3:delete
                        String key = "thread_" + threadId + "_key_" + j;
                        
                        switch (operation) {
                            case 0: // PUT
                                kvStore.put(key, "value_" + threadId + "_" + j);
                                break;
                            case 1: // GET
                                String value = kvStore.get(key);
                                break;
                            case 2: // CONTAINS
                                boolean exists = kvStore.containsKey(key);
                                break;
                            case 3: // DELETE
                                kvStore.delete(key);
                                break;
                        }
                        
                        // 偶尔访问共享数据
                        if (j % 10 == 0) {
                            String sharedKey = "shared_key_" + random.nextInt(1000);
                            kvStore.get(sharedKey);
                        }
                    }
                    
                    System.out.println("  ✓ 线程" + threadId + " 完成");
                    
                } finally {
                    latch.countDown();
                }
            });
        }
        
        try {
            latch.await();
        } catch (InterruptedException e) {
            System.err.println("等待线程完成时被中断");
        }
        
        executor.shutdown();
        long endTime = System.currentTimeMillis();
        
        System.out.println("\n✓ 并发测试结果:");
        System.out.println("  - 总执行时间: " + (endTime - startTime) + " ms");
        System.out.println("  - 最终存储大小: " + kvStore.size());
        System.out.println("  - 总操作数: " + (threadCount * operationsPerThread));
        System.out.println("  - 平均操作时间: " + 
                          ((endTime - startTime) / (double) (threadCount * operationsPerThread)) + " ms/操作");
        
        // 验证数据一致性
        System.out.println("\n✓ 验证数据一致性:");
        int validCount = 0;
        for (int i = 0; i < 100; i++) {
            String key = "shared_key_" + i;
            if (kvStore.containsKey(key)) {
                String value = kvStore.get(key);
                if (value != null && value.startsWith("initial_value_")) {
                    validCount++;
                }
            }
        }
        
        System.out.println("  - 检查前100个共享键");
        System.out.println("  - 有效数据: " + validCount + "/100");
        System.out.println("  - 数据一致性: " + (validCount > 80 ? "✓ 良好" : "⚠ 需要关注"));
        
        System.out.println("✓ 并发安全测试完成");
    }
    
    /**
     * 测试内存使用
     */
    public void testMemoryUsage() {
        System.out.println("\n--- 7. 内存使用测试 ---");
        
        Runtime runtime = Runtime.getRuntime();
        
        // 获取初始内存状态
        System.gc();
        long initialMemory = runtime.totalMemory() - runtime.freeMemory();
        
        System.out.println("✓ 初始内存使用: " + (initialMemory / 1024 / 1024) + " MB");
        
        KeyValueStore kvStore = createKeyValueStore("memory_test");
        
        // 插入大量数据测试内存使用
        int dataCount = 20000;
        System.out.println("✓ 插入 " + dataCount + " 条数据测试内存使用...");
        
        for (int i = 0; i < dataCount; i++) {
            String key = "memory_test_key_" + i;
            String value = "memory_test_value_" + i + "_" + "x".repeat(100);  // 较长的值
            kvStore.put(key, value);
            
            if (i % 5000 == 0) {
                System.gc();
                long currentMemory = runtime.totalMemory() - runtime.freeMemory();
                System.out.println("  - 插入 " + i + " 条后内存: " + 
                                  (currentMemory / 1024 / 1024) + " MB");
            }
        }
        
        // 最终内存状态
        System.gc();
        long finalMemory = runtime.totalMemory() - runtime.freeMemory();
        long memoryIncrease = finalMemory - initialMemory;
        
        System.out.println("\n✓ 内存使用统计:");
        System.out.println("  - 初始内存: " + (initialMemory / 1024 / 1024) + " MB");
        System.out.println("  - 最终内存: " + (finalMemory / 1024 / 1024) + " MB");
        System.out.println("  - 内存增长: " + (memoryIncrease / 1024 / 1024) + " MB");
        System.out.println("  - 存储数据量: " + kvStore.size() + " 条");
        System.out.println("  - 平均每条数据内存: " + (memoryIncrease / kvStore.size()) + " 字节");
        
        // 测试内存释放
        System.out.println("\n✓ 测试内存释放...");
        for (int i = 0; i < dataCount / 2; i++) {
            kvStore.delete("memory_test_key_" + i);
        }
        
        System.gc();
        long afterDeleteMemory = runtime.totalMemory() - runtime.freeMemory();
        
        System.out.println("  - 删除一半数据后内存: " + (afterDeleteMemory / 1024 / 1024) + " MB");
        System.out.println("  - 剩余数据量: " + kvStore.size() + " 条");
        System.out.println("  - 内存释放: " + ((finalMemory - afterDeleteMemory) / 1024 / 1024) + " MB");
        
        System.out.println("✓ 内存使用测试完成");
    }
    
    /**
     * 清理测试目录
     */
    private static void cleanupTestDirectory() {
        File testDir = new File(TEST_DB_DIR);
        if (testDir.exists()) {
            deleteDirectory(testDir);
        }
    }
    
    /**
     * 递归删除目录
     */
    private static void deleteDirectory(File dir) {
        File[] files = dir.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteDirectory(file);
                } else {
                    file.delete();
                }
            }
        }
        dir.delete();
    }
}
