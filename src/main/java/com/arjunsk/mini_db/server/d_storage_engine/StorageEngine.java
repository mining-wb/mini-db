package com.arjunsk.mini_db.server.d_storage_engine;

import com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.CacheStatistics;

/**
 * 统一存储引擎接口
 * 提供页级读写、缓存管理、事务支持等功能
 */
public interface StorageEngine {
    
    /**
     * 读取指定页 - 会自动pin页面
     * 使用后必须调用unpinPage(blockId)来释放pin计数
     * @param blockId 页标识符
     * @return 页内容
     */
    Page readPage(BlockId blockId);
    
    /**
     * 写入指定页 - 会自动pin页面并标记为脏页
     * 使用后必须调用unpinPage(blockId)来释放pin计数
     * @param blockId 页标识符
     * @param page 页内容
     */
    void writePage(BlockId blockId, Page page);
    
    /**
     * 分配新页
     * @param fileName 文件名
     * @return 新页的标识符
     */
    BlockId allocatePage(String fileName);
    
    /**
     * 刷新缓存到磁盘
     */
    void flushCache();
    
    /**
     * 将指定页刷新到磁盘 - 精确页刷新接口
     * @param blockId 要刷新的页标识符
     */
    void flushPage(BlockId blockId);
    
    /**
     * 取消固定页面 - 显式解pin接口
     * 与readPage/writePage配对使用，确保页面引用计数正确
     * @param blockId 要取消固定的页标识符
     */
    void unpinPage(BlockId blockId);
    
    /**
     * 获取缓存统计信息
     * @return 缓存统计
     */
    CacheStatistics getCacheStatistics();
    
    /**
     * 开始新事务
     * @return 事务对象
     */
    Transaction beginTransaction();
    
    /**
     * 提交事务
     * @param tx 事务对象
     */
    void commitTransaction(Transaction tx);
    
    /**
     * 回滚事务
     * @param tx 事务对象
     */
    void rollbackTransaction(Transaction tx);
}
