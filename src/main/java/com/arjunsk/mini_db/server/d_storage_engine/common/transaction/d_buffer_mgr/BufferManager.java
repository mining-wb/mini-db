package com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr;

import com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;

/**
 * 缓冲区管理器接口
 * 统一LRU和FIFO缓存策略的接口，提供页缓存的基本操作
 */
public interface BufferManager {
    
    /**
     * 固定指定页到缓存中
     * @param blockId 页标识符
     * @return 页内容
     */
    Page pin(BlockId blockId);
    
    /**
     * 取消固定指定页
     * @param blockId 页标识符
     */
    void unpin(BlockId blockId);
    
    /**
     * 标记页为脏页
     * @param blockId 页标识符
     */
    void markDirty(BlockId blockId);
    
    /**
     * 将所有脏页刷新到磁盘
     */
    void flushAll();
    
    /**
     * 获取当前缓存大小
     * @return 缓存中的页数量
     */
    int getCacheSize();
    
    /**
     * 获取页接口 - 符合指导书要求的get_page(page_id)
     * @param blockId 页标识符
     * @return 页内容
     */
    Page getPage(BlockId blockId);
    
    /**
     * 刷新指定页接口 - 符合指导书要求的flush_page(page_id)
     * @param blockId 页标识符
     */
    void flushPage(BlockId blockId);
    
    /**
     * 获取缓存命中次数
     * @return 命中次数
     */
    long getHitCount();
    
    /**
     * 获取缓存未命中次数
     * @return 未命中次数
     */
    long getMissCount();
    
    /**
     * 获取页驱逐次数
     * @return 驱逐次数
     */
    long getEvictionCount();
    
    /**
     * 打印缓存统计信息
     */
    void printStatistics();
    
    /**
     * 打印页替换日志
     */
    void printReplacementLog();
}
