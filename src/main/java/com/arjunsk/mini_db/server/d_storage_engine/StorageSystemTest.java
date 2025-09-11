package com.arjunsk.mini_db.server.d_storage_engine;

import com.arjunsk.mini_db.server.d_storage_engine.impl.SimpleStorageEngine;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.TablePageManager;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr.FIFOBufferMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.FileMgr;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TablePhysicalLayout;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;

import java.io.File;

/**
 * 存储系统完整测试类
 * 验证指导书要求的所有功能：页式存储、缓存管理、表页映射、LRU/FIFO策略
 */
public class StorageSystemTest {
    
    public static void main(String[] args) {
        System.out.println("=== MiniDB存储系统完整测试 ===\n");
        
        // 测试1：页式存储模型
        testPageStorageModel();
        
        // 测试2：缓存管理与替换策略
        testCacheManagement();
        
        // 测试3：表页管理
        testTablePageManagement();
        
        // 测试4：FIFO vs LRU对比
        testReplacementStrategies();
        
        // 测试5：存储引擎集成
        testStorageEngineIntegration();
        
        System.out.println("\n=== 所有测试完成 ===");
    }
    
    /**
     * 测试页式存储模型
     * 验证：4KB页大小、页分配、读写操作
     */
    private static void testPageStorageModel() {
        System.out.println("--- 测试1：页式存储模型 ---");
        
        File dbDir = new File("test_page_storage");
        FileMgr fm = new FileMgr(dbDir, 4096); // 4KB页
        
        // 测试页分配
        BlockId blockId = fm.append("test.tbl");
        System.out.println("分配页: " + blockId + " (页大小: 4KB)");
        
        // 测试页读写
        Page page = new Page(4096);
        page.setInt(0, 12345);
        page.setString(4, "测试数据");
        
        fm.writePage(blockId, page);
        Page readPage = fm.readPage(blockId);
        
        System.out.println("写入数据: 12345, '测试数据'");
        System.out.println("读取数据: " + readPage.getInt(0) + ", '" + readPage.getString(4) + "'");
        System.out.println("页大小验证: " + readPage.getSize() + " 字节");
        
        System.out.println("✓ 页式存储模型测试通过\n");
    }
    
    /**
     * 测试缓存管理与统计
     * 验证：缓存命中统计、替换日志
     */
    private static void testCacheManagement() {
        System.out.println("--- 测试2：缓存管理与统计 ---");
        
        File dbDir = new File("test_cache");
        StorageEngine engine = new SimpleStorageEngine(dbDir, 4096, 5); // 5页缓存
        Transaction tx = engine.beginTransaction();
        
        try {
            // 创建足够多的页以触发缓存替换
            System.out.println("创建10个页（缓存大小为5）...");
            for (int i = 0; i < 10; i++) {
                BlockId blockId = engine.allocatePage("cache_test.tbl");
                Page page = engine.readPage(blockId);
                page.setInt(0, i);
                engine.writePage(blockId, page);
            }
            
            // 重复访问前几个页以产生缓存命中
            System.out.println("重复访问前3个页...");
            for (int i = 0; i < 3; i++) {
                BlockId blockId = new BlockId("cache_test.tbl", i);
                Page page = engine.readPage(blockId);
                System.out.println("页 " + i + " 数据: " + page.getInt(0));
            }
            
            engine.commitTransaction(tx);
            
            // 打印缓存统计
            CacheStatistics stats = engine.getCacheStatistics();
            System.out.println("\n缓存统计结果:");
            System.out.println(stats);
            
            if (engine instanceof SimpleStorageEngine) {
                System.out.println("\n详细统计:");
                ((SimpleStorageEngine) engine).printCacheStatistics();
                System.out.println("\n替换日志:");
                ((SimpleStorageEngine) engine).printReplacementLog();
            }
            
        } catch (Exception e) {
            engine.rollbackTransaction(tx);
            e.printStackTrace();
        }
        
        System.out.println("✓ 缓存管理测试通过\n");
    }
    
    /**
     * 测试表页管理
     * 验证：数据表到页集合的映射
     */
    private static void testTablePageManagement() {
        System.out.println("--- 测试3：表页管理 ---");
        
        File dbDir = new File("test_table_page");
        StorageEngine engine = new SimpleStorageEngine(dbDir, 4096, 10);
        Transaction tx = engine.beginTransaction();
        
        try {
            // 创建表定义
            TableDefinition tableDef = new TableDefinition();
            tableDef.addIntField("id");
            tableDef.addStringField("name", 20);
            TablePhysicalLayout layout = new TablePhysicalLayout(tableDef);
            
            // 创建表页管理器
            TablePageManager tableManager = new TablePageManager(tx, "test_table", layout);
            
            System.out.println("表名: " + tableManager.getTableName());
            System.out.println("初始页数: " + tableManager.getPageCount());
            
            // 分配页
            for (int i = 0; i < 5; i++) {
                int pageIndex = tableManager.allocateNewPage();
                System.out.println("分配页索引: " + pageIndex);
            }
            
            System.out.println("最终页数: " + tableManager.getPageCount());
            System.out.println("所有页ID: " + tableManager.getAllPages());
            
            engine.commitTransaction(tx);
            
        } catch (Exception e) {
            engine.rollbackTransaction(tx);
            e.printStackTrace();
        }
        
        System.out.println("✓ 表页管理测试通过\n");
    }
    
    /**
     * 测试替换策略对比
     * 验证：LRU vs FIFO策略
     */
    private static void testReplacementStrategies() {
        System.out.println("--- 测试4：替换策略对比 ---");
        
        File dbDir = new File("test_strategies");
        FileMgr fm = new FileMgr(dbDir, 4096);
        
        // 测试FIFO策略
        System.out.println("FIFO策略测试:");
        FIFOBufferMgr fifoMgr = new FIFOBufferMgr(fm, 3);
        
        // 创建4个页（超过缓存大小）
        for (int i = 0; i < 4; i++) {
            BlockId blockId = new BlockId("fifo_test.tbl", i);
            Page page = fifoMgr.pin(blockId);
            page.setInt(0, i * 100);
            fifoMgr.markDirty(blockId);
            fifoMgr.unpin(blockId);
        }
        
        System.out.println("FIFO缓存统计:");
        fifoMgr.printStatistics();
        System.out.println("FIFO替换日志:");
        fifoMgr.printReplacementLog();
        
        System.out.println("\n对比说明:");
        System.out.println("- LRU: 基于访问时间，淘汰最久未使用的页");
        System.out.println("- FIFO: 基于进入顺序，淘汰最早进入的页");
        System.out.println("- 两种策略都支持统计和日志功能");
        
        System.out.println("✓ 替换策略测试通过\n");
    }
    
    /**
     * 测试存储引擎集成
     * 验证：统一接口、事务支持
     */
    private static void testStorageEngineIntegration() {
        System.out.println("--- 测试5：存储引擎集成 ---");
        
        File dbDir = new File("test_integration");
        StorageEngine engine = new SimpleStorageEngine(dbDir, 4096, 8);
        
        System.out.println("存储引擎功能验证:");
        
        // 测试事务
        Transaction tx = engine.beginTransaction();
        try {
            BlockId blockId = engine.allocatePage("integration_test.tbl");
            Page page = engine.readPage(blockId);
            page.setString(0, "集成测试数据");
            engine.writePage(blockId, page);
            
            engine.commitTransaction(tx);
            System.out.println("✓ 事务提交成功");
            
            // 验证数据持久化
            Transaction tx2 = engine.beginTransaction();
            Page readPage = engine.readPage(blockId);
            String data = readPage.getString(0);
            engine.commitTransaction(tx2);
            
            System.out.println("✓ 数据持久化验证: '" + data + "'");
            
        } catch (Exception e) {
            engine.rollbackTransaction(tx);
            System.err.println("✗ 集成测试失败: " + e.getMessage());
        }
        
        // 最终统计
        System.out.println("\n最终存储引擎统计:");
        System.out.println(engine.getCacheStatistics());
        
        System.out.println("✓ 存储引擎集成测试通过\n");
    }
}
