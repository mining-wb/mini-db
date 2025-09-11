package com.arjunsk.mini_db.tools;

import com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.FileMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr.BufferMgr;

import java.io.File;
import java.util.Random;

/**
 * 存储引擎综合测试
 * 测试页式存储、缓存机制、事务管理等功能
 */
public class StorageEngineTest {
    
    private static final int BLOCK_SIZE = 4096;
    private static final int BUFFER_SIZE = 10;
    private static final String TEST_DB_DIR = "test_storage_db";
    
    public static void main(String[] args) {
        System.out.println("=== 存储引擎综合测试开始 ===");
        
        // 清理测试环境
        cleanupTestDirectory();
        
        StorageEngineTest test = new StorageEngineTest();
        
        try {
            // 1. 基础文件管理测试
            test.testFileManager();
            
            // 2. 缓存管理器测试
            test.testBufferManager();
            
            // 3. 事务管理测试
            test.testTransactionManager();
            
            // 4. 页面读写性能测试
            test.testPageReadWritePerformance();
            
            // 5. LRU缓存替换策略测试
            test.testLRUCacheReplacement();
            
            // 6. 并发访问测试
            test.testConcurrentAccess();
            
            System.out.println("\n=== 存储引擎综合测试完成 ===");
            
        } catch (Exception e) {
            System.err.println("测试过程中发生错误: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // 清理测试环境
            cleanupTestDirectory();
        }
    }
    
    /**
     * 测试文件管理器基础功能
     */
    public void testFileManager() {
        System.out.println("\n--- 1. 文件管理器测试 ---");
        
        File dbDir = new File(TEST_DB_DIR);
        FileMgr fm = new FileMgr(dbDir, BLOCK_SIZE);
        
        System.out.println("✓ 创建文件管理器，块大小: " + BLOCK_SIZE + " 字节");
        System.out.println("✓ 数据库目录: " + dbDir.getAbsolutePath());
        System.out.println("✓ 是否为新数据库: " + fm.isNew());
        
        // 测试文件创建和块操作
        String testFile = "test_file.tbl";
        
        // 测试追加块
        BlockId block1 = fm.append(testFile);
        BlockId block2 = fm.append(testFile);
        BlockId block3 = fm.append(testFile);
        
        System.out.println("✓ 创建测试文件: " + testFile);
        System.out.println("✓ 追加块1: " + block1);
        System.out.println("✓ 追加块2: " + block2);
        System.out.println("✓ 追加块3: " + block3);
        
        // 测试块计数
        int blockCount = fm.blockCount(testFile);
        System.out.println("✓ 文件块数量: " + blockCount);
        
        // 测试页面读写
        Page page = new Page(BLOCK_SIZE);
        page.setInt(0, 12345);
        page.setString(4, "Hello Storage Engine");
        
        fm.write(block1, page);
        System.out.println("✓ 写入数据到块1");
        
        Page readPage = new Page(BLOCK_SIZE);
        fm.read(block1, readPage);
        
        int readInt = readPage.getInt(0);
        String readString = readPage.getString(4);
        
        System.out.println("✓ 从块1读取数据:");
        System.out.println("  - 整数值: " + readInt + " (期望: 12345)");
        System.out.println("  - 字符串值: " + readString + " (期望: Hello Storage Engine)");
        
        assert readInt == 12345 : "整数读写测试失败";
        assert "Hello Storage Engine".equals(readString) : "字符串读写测试失败";
        
        System.out.println("✓ 文件管理器测试通过");
    }
    
    /**
     * 测试缓存管理器功能
     */
    public void testBufferManager() {
        System.out.println("\n--- 2. 缓存管理器测试 ---");
        
        File dbDir = new File(TEST_DB_DIR);
        FileMgr fm = new FileMgr(dbDir, BLOCK_SIZE);
        BufferMgr bm = new BufferMgr(fm, BUFFER_SIZE);
        
        System.out.println("✓ 创建缓存管理器，缓存大小: " + BUFFER_SIZE);
        
        // 创建测试文件和块
        String testFile = "cache_test.tbl";
        BlockId block1 = fm.append(testFile);
        BlockId block2 = fm.append(testFile);
        
        // 测试缓存命中和未命中
        System.out.println("\n测试缓存命中和未命中:");
        
        // 第一次访问 - 缓存未命中
        Page page1 = bm.pin(block1);
        page1.setInt(0, 100);
        bm.markDirty(block1);
        
        System.out.println("✓ 第一次pin块1 (缓存未命中)");
        System.out.println("  - 未命中次数: " + bm.getMissCount());
        System.out.println("  - 命中次数: " + bm.getHitCount());
        
        // 第二次访问同一块 - 缓存命中
        Page page1Again = bm.pin(block1);
        int value = page1Again.getInt(0);
        
        System.out.println("✓ 第二次pin块1 (缓存命中)");
        System.out.println("  - 读取值: " + value + " (期望: 100)");
        System.out.println("  - 未命中次数: " + bm.getMissCount());
        System.out.println("  - 命中次数: " + bm.getHitCount());
        System.out.println("  - 命中率: " + String.format("%.2f%%", bm.getHitRate() * 100));
        
        // 测试unpin
        bm.unpin(block1);
        bm.unpin(block1);
        System.out.println("✓ unpin块1两次");
        
        // 测试脏页刷新
        bm.flushAll();
        System.out.println("✓ 刷新所有脏页到磁盘");
        
        // 验证数据持久化
        Page verifyPage = new Page(BLOCK_SIZE);
        fm.read(block1, verifyPage);
        int persistedValue = verifyPage.getInt(0);
        System.out.println("✓ 验证持久化数据: " + persistedValue + " (期望: 100)");
        
        assert persistedValue == 100 : "数据持久化测试失败";
        
        // 打印缓存统计
        System.out.println("\n缓存统计信息:");
        bm.printStatistics();
        
        System.out.println("✓ 缓存管理器测试通过");
    }
    
    /**
     * 测试事务管理器功能
     */
    public void testTransactionManager() {
        System.out.println("\n--- 3. 事务管理器测试 ---");
        
        File dbDir = new File(TEST_DB_DIR);
        FileMgr fm = new FileMgr(dbDir, BLOCK_SIZE);
        BufferMgr bm = new BufferMgr(fm, BUFFER_SIZE);
        Transaction tx = new Transaction(fm, bm);
        
        System.out.println("✓ 创建事务管理器");
        
        // 创建测试文件
        String testFile = "transaction_test.tbl";
        BlockId block = tx.append(testFile);
        
        System.out.println("✓ 通过事务创建文件和块: " + block);
        
        // 测试事务读写操作
        tx.pin(block);
        tx.setInt(block, 0, 999);
        tx.setString(block, 4, "Transaction Test");
        
        System.out.println("✓ 通过事务写入数据");
        
        // 读取数据验证
        int readInt = tx.getInt(block, 0);
        String readString = tx.getString(block, 4);
        
        System.out.println("✓ 通过事务读取数据:");
        System.out.println("  - 整数值: " + readInt + " (期望: 999)");
        System.out.println("  - 字符串值: " + readString + " (期望: Transaction Test)");
        
        assert readInt == 999 : "事务整数读写测试失败";
        assert "Transaction Test".equals(readString) : "事务字符串读写测试失败";
        
        // 测试事务提交
        tx.commit();
        System.out.println("✓ 事务提交成功");
        
        tx.unpin(block);
        
        // 验证提交后数据持久化
        Transaction newTx = new Transaction(fm, bm);
        newTx.pin(block);
        int persistedInt = newTx.getInt(block, 0);
        String persistedString = newTx.getString(block, 4);
        
        System.out.println("✓ 新事务验证持久化数据:");
        System.out.println("  - 整数值: " + persistedInt + " (期望: 999)");
        System.out.println("  - 字符串值: " + persistedString + " (期望: Transaction Test)");
        
        newTx.unpin(block);
        newTx.commit();
        
        assert persistedInt == 999 : "事务提交后数据持久化测试失败";
        assert "Transaction Test".equals(persistedString) : "事务提交后字符串持久化测试失败";
        
        System.out.println("✓ 事务管理器测试通过");
    }
    
    /**
     * 测试页面读写性能
     */
    public void testPageReadWritePerformance() {
        System.out.println("\n--- 4. 页面读写性能测试 ---");
        
        File dbDir = new File(TEST_DB_DIR);
        FileMgr fm = new FileMgr(dbDir, BLOCK_SIZE);
        BufferMgr bm = new BufferMgr(fm, BUFFER_SIZE);
        Transaction tx = new Transaction(fm, bm);
        
        String testFile = "performance_test.tbl";
        int testCount = 1000;
        
        System.out.println("✓ 开始性能测试，操作次数: " + testCount);
        
        // 创建测试块
        BlockId[] blocks = new BlockId[10];
        for (int i = 0; i < 10; i++) {
            blocks[i] = tx.append(testFile);
        }
        
        // 写入性能测试
        long writeStartTime = System.currentTimeMillis();
        Random random = new Random();
        
        for (int i = 0; i < testCount; i++) {
            BlockId block = blocks[i % 10];
            tx.pin(block);
            tx.setInt(block, 0, i);
            tx.setString(block, 4, "Performance Test " + i);
            tx.unpin(block);
        }
        
        long writeEndTime = System.currentTimeMillis();
        long writeTime = writeEndTime - writeStartTime;
        
        System.out.println("✓ 写入性能测试完成:");
        System.out.println("  - 总写入时间: " + writeTime + " ms");
        System.out.println("  - 平均写入时间: " + (writeTime / (double) testCount) + " ms/操作");
        System.out.println("  - 写入吞吐量: " + (testCount * 1000.0 / writeTime) + " 操作/秒");
        
        // 读取性能测试
        long readStartTime = System.currentTimeMillis();
        
        for (int i = 0; i < testCount; i++) {
            BlockId block = blocks[i % 10];
            tx.pin(block);
            int value = tx.getInt(block, 0);
            String str = tx.getString(block, 4);
            tx.unpin(block);
        }
        
        long readEndTime = System.currentTimeMillis();
        long readTime = readEndTime - readStartTime;
        
        System.out.println("✓ 读取性能测试完成:");
        System.out.println("  - 总读取时间: " + readTime + " ms");
        System.out.println("  - 平均读取时间: " + (readTime / (double) testCount) + " ms/操作");
        System.out.println("  - 读取吞吐量: " + (testCount * 1000.0 / readTime) + " 操作/秒");
        
        tx.commit();
        
        // 打印缓存统计
        System.out.println("\n性能测试后的缓存统计:");
        bm.printStatistics();
        
        System.out.println("✓ 页面读写性能测试完成");
    }
    
    /**
     * 测试LRU缓存替换策略
     */
    public void testLRUCacheReplacement() {
        System.out.println("\n--- 5. LRU缓存替换策略测试 ---");
        
        File dbDir = new File(TEST_DB_DIR);
        FileMgr fm = new FileMgr(dbDir, BLOCK_SIZE);
        // 使用较小的缓存大小来触发替换
        BufferMgr bm = new BufferMgr(fm, 3);
        Transaction tx = new Transaction(fm, bm);
        
        String testFile = "lru_test.tbl";
        
        System.out.println("✓ 创建小缓存管理器 (大小: 3) 来测试LRU替换");
        
        // 创建多个块
        BlockId[] blocks = new BlockId[6];
        for (int i = 0; i < 6; i++) {
            blocks[i] = tx.append(testFile);
        }
        
        // 填满缓存
        System.out.println("\n填满缓存 (访问块0, 1, 2):");
        for (int i = 0; i < 3; i++) {
            tx.pin(blocks[i]);
            tx.setInt(blocks[i], 0, i * 100);
            tx.unpin(blocks[i]);
            System.out.println("  访问块" + i + ", 缓存大小: " + bm.getCacheSize());
        }
        
        bm.printStatistics();
        
        // 触发LRU替换
        System.out.println("\n触发LRU替换 (访问新块3, 4, 5):");
        for (int i = 3; i < 6; i++) {
            tx.pin(blocks[i]);
            tx.setInt(blocks[i], 0, i * 100);
            tx.unpin(blocks[i]);
            System.out.println("  访问块" + i + ", 缓存大小: " + bm.getCacheSize() + 
                             ", 替换次数: " + bm.getEvictionCount());
        }
        
        bm.printStatistics();
        bm.printReplacementLog();
        
        // 验证LRU行为：重新访问早期的块应该是缓存未命中
        System.out.println("\n验证LRU行为 (重新访问早期块):");
        long hitsBefore = bm.getHitCount();
        long missesBefore = bm.getMissCount();
        
        tx.pin(blocks[0]);  // 这应该是缓存未命中
        tx.unpin(blocks[0]);
        
        long hitsAfter = bm.getHitCount();
        long missesAfter = bm.getMissCount();
        
        System.out.println("  重新访问块0:");
        System.out.println("  - 访问前命中数: " + hitsBefore + ", 未命中数: " + missesBefore);
        System.out.println("  - 访问后命中数: " + hitsAfter + ", 未命中数: " + missesAfter);
        
        if (missesAfter > missesBefore) {
            System.out.println("✓ LRU替换策略工作正常 (块0被替换出缓存)");
        } else {
            System.out.println("⚠ LRU替换策略可能有问题");
        }
        
        tx.commit();
        
        System.out.println("✓ LRU缓存替换策略测试完成");
    }
    
    /**
     * 测试并发访问
     */
    public void testConcurrentAccess() {
        System.out.println("\n--- 6. 并发访问测试 ---");
        
        File dbDir = new File(TEST_DB_DIR);
        FileMgr fm = new FileMgr(dbDir, BLOCK_SIZE);
        BufferMgr bm = new BufferMgr(fm, BUFFER_SIZE);
        
        String testFile = "concurrent_test.tbl";
        
        // 创建共享的测试块
        Transaction setupTx = new Transaction(fm, bm);
        BlockId sharedBlock = setupTx.append(testFile);
        setupTx.pin(sharedBlock);
        setupTx.setInt(sharedBlock, 0, 0);  // 初始值为0
        setupTx.unpin(sharedBlock);
        setupTx.commit();
        
        System.out.println("✓ 创建共享测试块: " + sharedBlock);
        
        // 创建多个线程进行并发访问
        int threadCount = 5;
        int operationsPerThread = 100;
        Thread[] threads = new Thread[threadCount];
        
        System.out.println("✓ 启动 " + threadCount + " 个并发线程，每个线程执行 " + operationsPerThread + " 次操作");
        
        for (int i = 0; i < threadCount; i++) {
            final int threadId = i;
            threads[i] = new Thread(() -> {
                Transaction tx = new Transaction(fm, bm);
                
                for (int j = 0; j < operationsPerThread; j++) {
                    try {
                        tx.pin(sharedBlock);
                        
                        // 读取当前值
                        int currentValue = tx.getInt(sharedBlock, 0);
                        
                        // 模拟一些处理时间
                        Thread.sleep(1);
                        
                        // 写入新值
                        tx.setInt(sharedBlock, 0, currentValue + 1);
                        
                        tx.unpin(sharedBlock);
                        
                        if (j % 20 == 0) {
                            System.out.println("  线程" + threadId + " 完成操作 " + j);
                        }
                        
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
                
                tx.commit();
                System.out.println("✓ 线程" + threadId + " 完成所有操作");
            });
        }
        
        // 启动所有线程
        long startTime = System.currentTimeMillis();
        for (Thread thread : threads) {
            thread.start();
        }
        
        // 等待所有线程完成
        try {
            for (Thread thread : threads) {
                thread.join();
            }
        } catch (InterruptedException e) {
            System.err.println("等待线程完成时被中断");
        }
        
        long endTime = System.currentTimeMillis();
        
        // 验证最终结果
        Transaction verifyTx = new Transaction(fm, bm);
        verifyTx.pin(sharedBlock);
        int finalValue = verifyTx.getInt(sharedBlock, 0);
        verifyTx.unpin(sharedBlock);
        verifyTx.commit();
        
        int expectedValue = threadCount * operationsPerThread;
        
        System.out.println("\n并发测试结果:");
        System.out.println("  - 总执行时间: " + (endTime - startTime) + " ms");
        System.out.println("  - 最终值: " + finalValue);
        System.out.println("  - 期望值: " + expectedValue);
        System.out.println("  - 数据一致性: " + (finalValue == expectedValue ? "✓ 通过" : "✗ 失败"));
        
        // 打印最终缓存统计
        System.out.println("\n并发测试后的缓存统计:");
        bm.printStatistics();
        
        System.out.println("✓ 并发访问测试完成");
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
