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
        
        // 创建统一存储引擎
        storageEngine = new SimpleStorageEngine(dbDirectory, BLOCK_SIZE, BUFFER_SIZE);
        
        // 从存储引擎获取BufferMgr实例，确保使用同一个缓存管理器
        if (storageEngine instanceof SimpleStorageEngine) {
            SimpleStorageEngine simpleEngine = (SimpleStorageEngine) storageEngine;
            if (simpleEngine.getBufferManager() instanceof BufferMgr) {
                bm = (BufferMgr) simpleEngine.getBufferManager();
            } else {
                // 如果不是BufferMgr类型，创建一个新的BufferMgr但使用相同的FileMgr
                bm = new BufferMgr(fm, BUFFER_SIZE);
            }
        } else {
            bm = new BufferMgr(fm, BUFFER_SIZE);
        }
        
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
            // 创建执行计划
            Plan p = planner.createQueryPlan(sql, tx);
            
            // 使用存储计划执行器执行
            StoragePlanExecutor executor = new StoragePlanExecutor(storageEngine, tx);
            TableDto result = executor.executeQueryPlan(p);
            
            // 打印执行统计
            System.out.println("=== 存储执行统计 ===");
            System.out.println(executor.getExecutionStats());
            System.out.println("=== 缓存统计 ===");
            System.out.println(storageEngine.getCacheStatistics());
            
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
            long  startTime = System.currentTimeMillis();
            int updatedRows = planner.executeUpdate(sql, tx);
            
            // 使用存储计划执行器统计
            StoragePlanExecutor executor = new StoragePlanExecutor(storageEngine, tx);
            executor.executeUpdatePlan(updatedRows,startTime);
            
            // 打印统计信息
            System.out.println("=== 存储执行统计 ===");
            System.out.println(executor.getExecutionStats());
            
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


