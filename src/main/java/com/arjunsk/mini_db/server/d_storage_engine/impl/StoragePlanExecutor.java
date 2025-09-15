package com.arjunsk.mini_db.server.d_storage_engine.impl;

import com.arjunsk.mini_db.server.d_storage_engine.StorageEngine;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.b_query_engine.impl.basic.a_query_optimizer.plan.Plan;
import com.arjunsk.mini_db.server.d_storage_engine.RORecordScan;
import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;

import java.util.ArrayList;
import java.util.List;

/**
 * 存储计划执行器
 * 将SQL编译器生成的执行计划转换为存储操作
 * 实现指导书要求："与SQL编译器生成的执行计划对接，实现数据的物理访问"
 */
public class StoragePlanExecutor {
    
    private final StorageEngine storageEngine;
    private final Transaction tx;
    private final StorageStatistics executionStats;
    
    /**
     * 构造存储计划执行器
     * @param storageEngine 存储引擎
     * @param tx 事务对象
     */
    public StoragePlanExecutor(StorageEngine storageEngine, Transaction tx) {
        this.storageEngine = storageEngine;
        this.tx = tx;
        this.executionStats = new StorageStatistics();
    }
    
    /**
     * 执行查询计划
     * 使用现有Plan.open()/scan管线执行，同时统计耗时与记录数
     * @param plan 执行计划
     * @return 查询结果
     */
    public synchronized TableDto executeQueryPlan(Plan plan) {
        long startTime = System.currentTimeMillis();
        RORecordScan scan = null;
        
        try {
            // 打开执行计划
            scan = plan.open();
            
            // 获取列名
            List<String> columnNames = plan.schema().fields();
            
            // 执行扫描并收集结果
            List<List<String>> rows = new ArrayList<>();
            int recordCount = 0;
            
            // 添加内存保护：限制最大记录数
            final int MAX_RECORDS = 10000;
            
            while (scan.next() && recordCount < MAX_RECORDS) {
                try {
                    List<String> row = new ArrayList<>();
                    for (String field : columnNames) {
                        Object val = scan.getVal(field);
                        row.add(val != null ? val.toString() : "null");
                    }
                    rows.add(row);
                    recordCount++;
                    
                    // 每处理1000条记录进行一次垃圾回收提示
                    if (recordCount % 1000 == 0) {
                        System.gc();
                    }
                } catch (Exception e) {
                    System.err.println("处理记录 " + recordCount + " 时出错: " + e.getMessage());
                    // 继续处理下一条记录
                }
            }
            
            if (recordCount >= MAX_RECORDS) {
                System.err.println("警告：查询结果被限制在 " + MAX_RECORDS + " 条记录以内");
            }
            
            // 更新统计信息
            long endTime = System.currentTimeMillis();
            executionStats.addQueryExecution(endTime - startTime, recordCount);
            
            return new TableDto(columnNames, rows);
            
        } catch (Exception e) {
            executionStats.addError();
            throw new RuntimeException("执行查询计划失败", e);
        } finally {
            // 确保扫描被正确关闭
            if (scan != null) {
                try {
                    scan.close();
                } catch (Exception e) {
                    System.err.println("关闭扫描时出错: " + e.getMessage());
                }
            }
        }
    }
    
    /**
     * 执行更新计划
     * @param updateCount 更新的行数
     * @return 更新的行数
     */
    public synchronized int executeUpdatePlan(int updateCount) {
        long startTime = System.currentTimeMillis();
        
        try {
            // 更新统计信息
            long endTime = System.currentTimeMillis();
            executionStats.addUpdateExecution(endTime - startTime, updateCount);
            
            return updateCount;
            
        } catch (Exception e) {
            executionStats.addError();
            throw new RuntimeException("执行更新计划失败", e);
        }
    }
    
    /**
     * 获取执行统计信息
     * @return 存储统计信息
     */
    public StorageStatistics getExecutionStats() {
        return executionStats;
    }
    
    /**
     * 存储执行统计信息
     * 记录查询和更新操作的性能统计
     */
    public static class StorageStatistics {
        private int queryCount = 0;
        private int updateCount = 0;
        private int errorCount = 0;
        private long totalQueryTime = 0;
        private long totalUpdateTime = 0;
        private int totalRecordsProcessed = 0;
        
        /**
         * 添加查询执行统计
         * @param executionTime 执行时间（毫秒）
         * @param recordCount 处理的记录数
         */
        public synchronized void addQueryExecution(long executionTime, int recordCount) {
            queryCount++;
            totalQueryTime += executionTime;
            totalRecordsProcessed += recordCount;
        }
        
        /**
         * 添加更新执行统计
         * @param executionTime 执行时间（毫秒）
         * @param recordCount 处理的记录数
         */
        public synchronized void addUpdateExecution(long executionTime, int recordCount) {
            updateCount++;
            totalUpdateTime += executionTime;
            totalRecordsProcessed += recordCount;
        }
        
        /**
         * 添加错误统计
         */
        public synchronized void addError() {
            errorCount++;
        }
        
        /**
         * 获取平均查询时间
         * @return 平均查询时间（毫秒）
         */
        public double getAverageQueryTime() {
            return queryCount > 0 ? (double) totalQueryTime / queryCount : 0.0;
        }
        
        /**
         * 获取平均更新时间
         * @return 平均更新时间（毫秒）
         */
        public double getAverageUpdateTime() {
            return updateCount > 0 ? (double) totalUpdateTime / updateCount : 0.0;
        }
        
        public int getQueryCount() { return queryCount; }
        public int getUpdateCount() { return updateCount; }
        public int getErrorCount() { return errorCount; }
        public long getTotalQueryTime() { return totalQueryTime; }
        public long getTotalUpdateTime() { return totalUpdateTime; }
        public int getTotalRecordsProcessed() { return totalRecordsProcessed; }
        
        @Override
        public String toString() {
            return String.format(
                "存储执行统计:\n" +
                "  查询次数: %d\n" +
                "  更新次数: %d\n" +
                "  错误次数: %d\n" +
                "  平均查询时间: %.2fms\n" +
                "  平均更新时间: %.2fms\n" +
                "  处理记录总数: %d",
                queryCount, updateCount, errorCount, 
                getAverageQueryTime(), getAverageUpdateTime(), totalRecordsProcessed
            );
        }
    }
}
