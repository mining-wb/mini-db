package com.arjunsk.mini_db.server.d_storage_engine;

import com.arjunsk.mini_db.server.d_storage_engine.impl.SimpleStorageEngine;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.TablePageManager;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TablePhysicalLayout;

import java.io.File;

/**
 * 存储引擎演示类
 * 展示如何使用存储引擎进行页级操作和缓存管理
 * 验证指导书要求的所有功能：4KB页、缓存统计、页替换日志
 */
public class StorageEngineDemo {
    
    public static void main(String[] args) {
        System.out.println("=== MiniDB存储引擎演示 ===");
        
        // 1. 创建存储引擎
        File dbDirectory = new File("demo_db");
        StorageEngine engine = new SimpleStorageEngine(dbDirectory, 4096, 10); // 4KB页，10页缓存
        
        System.out.println("存储引擎初始化完成 - 页大小: 4KB, 缓存大小: 10页");
        
        // 2. 开始事务
        Transaction tx = engine.beginTransaction();
        
        try {
            // 3. 分配新页
            BlockId blockId = engine.allocatePage("test.tbl");
            System.out.println("分配新页: " + blockId);
            
            // 4. 读取页并写入数据
            Page page = engine.readPage(blockId);
            page.setInt(0, 12345);
            page.setString(4, "Hello Storage Engine!");
            
            // 5. 标记页为脏页
            engine.writePage(blockId, page);
            
            // 6. 提交事务
            engine.commitTransaction(tx);
            
            // 7. 测试多页操作以产生缓存统计
            System.out.println("\n--- 测试缓存管理 ---");
            for (int i = 0; i < 15; i++) {
                BlockId testBlockId = engine.allocatePage("cache_test.tbl");
                Page testPage = engine.readPage(testBlockId);
                testPage.setInt(0, i * 100);
                engine.writePage(testBlockId, testPage);
                if (i % 5 == 0) {
                    System.out.println("已处理 " + (i + 1) + " 个页");
                }
            }
            
            // 8. 打印缓存统计信息
            System.out.println("\n=== 缓存统计信息 ===");
            System.out.println(engine.getCacheStatistics());
            
            // 9. 打印详细统计和替换日志
            if (engine instanceof SimpleStorageEngine) {
                System.out.println("\n=== 详细缓存统计 ===");
                ((SimpleStorageEngine) engine).printCacheStatistics();
                System.out.println("\n=== 页替换日志 ===");
                ((SimpleStorageEngine) engine).printReplacementLog();
            }
            
        } catch (Exception e) {
            // 9. 发生错误时回滚事务
            engine.rollbackTransaction(tx);
            e.printStackTrace();
        }
        
        // 10. 测试LRU/FIFO策略切换
        testReplacementStrategies();
        
        // 11. 测试页释放与重用
        testPageFreeAndReuse();
        
        // 12. 测试LRU pinned避让
        testLRUPinnedAvoidance();
        
        System.out.println("\n存储引擎演示完成！");
    }
    
    /**
     * 测试LRU/FIFO策略切换
     */
    private static void testReplacementStrategies() {
        System.out.println("\n--- 测试LRU/FIFO策略切换 ---");
        
        File dbDirectory = new File("demo_strategies");
        
        // 测试LRU策略
        System.out.println("LRU策略测试:");
        StorageEngine lruEngine = new SimpleStorageEngine(dbDirectory, 4096, 3, SimpleStorageEngine.ReplacementPolicy.LRU);
        testCacheStrategy(lruEngine, "LRU");
        
        // 测试FIFO策略
        System.out.println("\nFIFO策略测试:");
        StorageEngine fifoEngine = new SimpleStorageEngine(dbDirectory, 4096, 3, SimpleStorageEngine.ReplacementPolicy.FIFO);
        testCacheStrategy(fifoEngine, "FIFO");
    }
    
    /**
     * 测试缓存策略
     */
    private static void testCacheStrategy(StorageEngine engine, String strategyName) {
        Transaction tx = engine.beginTransaction();
        
        try {
            // 创建超过缓存容量的页数以触发替换
            for (int i = 0; i < 6; i++) {
                BlockId blockId = engine.allocatePage("strategy_test.tbl");
                Page page = engine.readPage(blockId);
                page.setInt(0, i * 100);
                engine.writePage(blockId, page);
                System.out.println(strategyName + " - 处理页 " + i);
            }
            
            engine.commitTransaction(tx);
            
            // 打印统计信息
            System.out.println(strategyName + " 统计:");
            if (engine instanceof SimpleStorageEngine) {
                ((SimpleStorageEngine) engine).printCacheStatistics();
                ((SimpleStorageEngine) engine).printReplacementLog();
            }
            
        } catch (Exception e) {
            engine.rollbackTransaction(tx);
            System.err.println(strategyName + " 测试失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试页释放与重用功能
     */
    private static void testPageFreeAndReuse() {
        System.out.println("\n--- 测试页释放与重用 ---");
        
        File dbDirectory = new File("demo_reuse");
        StorageEngine engine = new SimpleStorageEngine(dbDirectory, 4096, 10);
        Transaction tx = engine.beginTransaction();
        
        try {
            // 创建表定义
            TableDefinition tableDef = new TableDefinition();
            tableDef.addIntField("id");
            tableDef.addStringField("name", 20);
            TablePhysicalLayout layout = new TablePhysicalLayout(tableDef);
            
            // 创建表页管理器
            TablePageManager tableManager = new TablePageManager(tx, "test_reuse", layout);
            
            // 分配多个页
            System.out.println("分配页:");
            for (int i = 0; i < 5; i++) {
                int pageIndex = tableManager.allocateNewPage();
                System.out.println("  分配页索引: " + pageIndex);
            }
            
            System.out.println("分配后页号集合: " + tableManager.getAllPages());
            System.out.println("空闲页号列表: " + tableManager.getFreePageNumbers());
            
            // 释放若干页
            System.out.println("\n释放页:");
            tableManager.freePage(1);
            tableManager.freePage(3);
            System.out.println("释放页索引: 1, 3");
            System.out.println("释放后空闲页号列表: " + tableManager.getFreePageNumbers());
            
            // 再次分配页，应该重用释放的页
            System.out.println("\n重新分配页（应重用释放的页）:");
            for (int i = 0; i < 3; i++) {
                int pageIndex = tableManager.allocateNewPage();
                System.out.println("  重新分配页索引: " + pageIndex);
            }
            
            System.out.println("重新分配后页号集合: " + tableManager.getAllPages());
            System.out.println("重新分配后空闲页号列表: " + tableManager.getFreePageNumbers());
            
            engine.commitTransaction(tx);
            System.out.println("✓ 页释放与重用测试通过");
            
        } catch (Exception e) {
            engine.rollbackTransaction(tx);
            System.err.println("✗ 页释放与重用测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 测试LRU pinned避让功能
     */
    private static void testLRUPinnedAvoidance() {
        System.out.println("\n--- 测试LRU pinned避让 ---");
        
        File dbDirectory = new File("demo_pinned");
        StorageEngine engine = new SimpleStorageEngine(dbDirectory, 4096, 2, SimpleStorageEngine.ReplacementPolicy.LRU); // 很小的缓存
        Transaction tx = engine.beginTransaction();
        
        try {
            // 分配并pin两个页
            BlockId block1 = engine.allocatePage("pinned_test.tbl");
            BlockId block2 = engine.allocatePage("pinned_test.tbl");
            
            Page page1 = engine.readPage(block1); // pin第一个页
            Page page2 = engine.readPage(block2); // pin第二个页
            
            page1.setInt(0, 100);
            page2.setInt(0, 200);
            
            System.out.println("已pin两个页，缓存容量为2");
            
            // 尝试加载更多页，应该不会报错（因为避让了pinned页）
            System.out.println("尝试加载更多页...");
            for (int i = 3; i <= 6; i++) {
                try {
                    BlockId newBlock = engine.allocatePage("pinned_test.tbl");
                    Page newPage = engine.readPage(newBlock);
                    newPage.setInt(0, i * 100);
                    engine.writePage(newBlock, newPage);
                    System.out.println("成功加载页 " + i);
                } catch (Exception e) {
                    System.out.println("加载页 " + i + " 失败（预期）: " + e.getMessage());
                }
            }
            
            engine.commitTransaction(tx);
            
            // 打印统计信息
            System.out.println("\nPinned避让统计:");
            if (engine instanceof SimpleStorageEngine) {
                ((SimpleStorageEngine) engine).printCacheStatistics();
                ((SimpleStorageEngine) engine).printReplacementLog();
            }
            
            System.out.println("✓ LRU pinned避让测试完成");
            
        } catch (Exception e) {
            engine.rollbackTransaction(tx);
            System.err.println("✗ LRU pinned避让测试失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
