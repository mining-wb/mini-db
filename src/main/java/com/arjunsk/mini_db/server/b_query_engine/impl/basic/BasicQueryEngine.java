package com.arjunsk.mini_db.server.b_query_engine.impl.basic;

import com.arjunsk.mini_db.server.b_query_engine.common.catalog.MetadataMgr;
import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.BasicPlanner;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.Plan;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.QueryPlanner;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.UpdatePlanner;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.b_rule_base.BetterQueryPlanner;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.planner.b_rule_base.BetterUpdatePlanner;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.FileMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr.BufferMgr;
import com.arjunsk.mini_db.server.d_storage_engine.StorageEngine;
import com.arjunsk.mini_db.server.d_storage_engine.impl.SimpleStorageEngine;
import com.arjunsk.mini_db.server.d_storage_engine.impl.StoragePlanExecutor;
import com.arjunsk.mini_db.server.b_query_engine.IQueryEngine;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.UserTableInitializer;

import java.io.File;
/**
 * SQLite方言的ANTLR解析器。
 */
public class BasicQueryEngine implements IQueryEngine {
    public static int BLOCK_SIZE = 4096; // Changed to 4KB as required
    public static int BUFFER_SIZE = 100; // Number of pages in buffer pool

    private final FileMgr fm;
    private final BufferMgr bm;
    private final BasicPlanner planner;
    private final StorageEngine storageEngine; // 新增：统一存储引擎
    private final MetadataMgr mdm; // 新增：元数据管理器

    public BasicQueryEngine(String dirname) {
        File dbDirectory = new File(dirname);
        fm = new FileMgr(dbDirectory, BLOCK_SIZE);
        
        // 创建传统的独立BufferMgr
        bm = new BufferMgr(fm, BUFFER_SIZE);
        
        // 创建统一存储引擎（用于其他存储操作）
        storageEngine = new SimpleStorageEngine(dbDirectory, BLOCK_SIZE, BUFFER_SIZE);
        
        Transaction tx = newTx();

        mdm = new MetadataMgr(fm.isNew(), tx);
        
        // 初始化用户表
        UserTableInitializer.initializeUserTable(mdm.getTableMgr(), tx);
        UserTableInitializer.insertDefaultUsers(mdm.getTableMgr(), tx);
        
        QueryPlanner qp = new BetterQueryPlanner(mdm);
        UpdatePlanner up = new BetterUpdatePlanner(mdm);
        planner = new BasicPlanner(qp, up);

        tx.commit();
    }


    public TableDto doQuery(String sql) {
        Transaction tx = newTx();
        
        try {
            // 记录执行前的缓存统计基线
            long hitCountBefore = bm.getHitCount();
            long missCountBefore = bm.getMissCount();
            long evictionCountBefore = bm.getEvictionCount();
            int cacheSizeBefore = bm.getCacheSize();
            
            // 创建执行计划
            Plan p = planner.createQueryPlan(sql, tx);
            
            // 使用存储计划执行器执行
            StoragePlanExecutor executor = new StoragePlanExecutor(storageEngine, tx);
            TableDto result = executor.executeQueryPlan(p);
            
            // 计算本次执行的增量统计
            long hitCountAfter = bm.getHitCount();
            long missCountAfter = bm.getMissCount();
            long evictionCountAfter = bm.getEvictionCount();
            int cacheSizeAfter = bm.getCacheSize();
            
            long deltaHits = hitCountAfter - hitCountBefore;
            long deltaMisses = missCountAfter - missCountBefore;
            long deltaEvictions = evictionCountAfter - evictionCountBefore;
            int deltaCacheSize = cacheSizeAfter - cacheSizeBefore;
            
            // 打印执行统计
            System.out.println("=== 存储执行统计 ===");
            System.out.println(executor.getExecutionStats());
            System.out.println("=== 缓存统计 ===");
            System.out.println(getCurrentQueryCacheStatistics(deltaHits, deltaMisses, deltaEvictions, deltaCacheSize, cacheSizeAfter));
            
            tx.commit();
            return result;
            
        } catch (Exception e) {
            tx.rollback();
            throw e;
        }
    }


    public TableDto doUpdate(String sql) {
        Transaction tx = newTx();
        
        try {
            // 记录执行前的缓存统计基线
            long hitCountBefore = bm.getHitCount();
            long missCountBefore = bm.getMissCount();
            long evictionCountBefore = bm.getEvictionCount();
            int cacheSizeBefore = bm.getCacheSize();
            
            long  startTime = System.currentTimeMillis();
            int updatedRows = planner.executeUpdate(sql, tx);
            
            // 计算本次执行的增量统计
            long hitCountAfter = bm.getHitCount();
            long missCountAfter = bm.getMissCount();
            long evictionCountAfter = bm.getEvictionCount();
            int cacheSizeAfter = bm.getCacheSize();
            
            long deltaHits = hitCountAfter - hitCountBefore;
            long deltaMisses = missCountAfter - missCountBefore;
            long deltaEvictions = evictionCountAfter - evictionCountBefore;
            int deltaCacheSize = cacheSizeAfter - cacheSizeBefore;
            
            // 使用存储计划执行器统计
            StoragePlanExecutor executor = new StoragePlanExecutor(storageEngine, tx);
            executor.executeUpdatePlan(updatedRows,startTime);
            
            // 打印统计信息
            System.out.println("=== 存储执行统计 ===");
            System.out.println(executor.getExecutionStats());
            System.out.println("=== 缓存统计 ===");
            System.out.println(getCurrentQueryCacheStatistics(deltaHits, deltaMisses, deltaEvictions, deltaCacheSize, cacheSizeAfter));
            
            tx.commit();
            String message = updatedRows + " " + (updatedRows == 1 ? "row" : "rows") + " updated.";
            return new TableDto(message);
            
        } catch (Exception e) {
            tx.rollback();
            throw e;
        }
    }

    @Override
    public void close() {
        System.out.println("正在关闭");
    }

    public Transaction newTx() {
        return new Transaction(fm, bm);
    }

    public FileMgr fileMgr() {
        return fm;
    }
    
    /**
     * 获取元数据管理器
     * @return 元数据管理器实例
     */
    public MetadataMgr getMetadataMgr() {
        return mdm;
    }
    
    /**
     * 获取存储引擎
     * @return 存储引擎实例
     */
    public StorageEngine getStorageEngine() {
        return storageEngine;
    }
    
    /**
     * 获取BufferMgr的缓存统计信息
     * @return 缓存统计信息字符串
     */
    public String getBufferCacheStatistics() {
        return String.format(
            "缓存统计信息:\n" +
            "  命中次数: %d\n" +
            "  未命中次数: %d\n" +
            "  命中率: %.2f%%\n" +
            "  替换次数: %d\n" +
            "  当前缓存大小: %d/%d",
            bm.getHitCount(),
            bm.getMissCount(),
            bm.getHitRate() * 100,
            bm.getEvictionCount(),
            bm.getCacheSize(),
            BUFFER_SIZE
        );
    }
    
    /**
     * 获取当前查询的缓存统计信息（仅显示本次执行的增量）
     * @param deltaHits 本次命中增量
     * @param deltaMisses 本次未命中增量
     * @param deltaEvictions 本次替换增量
     * @param deltaCacheSize 缓存大小变化
     * @param currentCacheSize 当前缓存大小
     * @return 本次查询的缓存统计信息字符串
     */
    public String getCurrentQueryCacheStatistics(long deltaHits, long deltaMisses, long deltaEvictions, int deltaCacheSize, int currentCacheSize) {
        long totalAccess = deltaHits + deltaMisses;
        double hitRate = totalAccess > 0 ? (double) deltaHits / totalAccess * 100 : 0.0;
        
        return String.format(
            "缓存统计信息:\n" +
            "  命中次数: %d\n" +
            "  未命中次数: %d\n" +
            "  命中率: %.2f%%\n" +
            "  替换次数: %d\n" +
            "  当前缓存大小: %d/%d",
            deltaHits,
            deltaMisses,
            hitRate,
            deltaEvictions,
            currentCacheSize,
            BUFFER_SIZE
        );
    }
    
    /**
     * 打印存储统计信息
     */
    public void printStorageStatistics() {
        System.out.println("=== 存储引擎统计 ===");
        System.out.println(storageEngine.getCacheStatistics());
        
        if (storageEngine instanceof SimpleStorageEngine) {
            ((SimpleStorageEngine) storageEngine).printCacheStatistics();
            ((SimpleStorageEngine) storageEngine).printReplacementLog();
        }
    }

    /**
     * 仅支持 DDL
     */
    public Object execute(String sql) {
        if (!isDDL(sql)) {
            throw new UnsupportedOperationException("DML not supported in BasicQuery engine. Use CalciteQueryEngine instead.");
        }
        // 执行 DDL
        return doUpdate(sql);
    }

    /**
     * 判断是否为 DDL 语句
     */
    private boolean isDDL(String sql) {
        String normalizedSql = sql.trim().toUpperCase();
        return normalizedSql.startsWith("CREATE TABLE")
                || normalizedSql.startsWith("DROP TABLE")
                || normalizedSql.startsWith("ALTER TABLE");
    }

}


