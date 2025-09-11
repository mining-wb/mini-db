package com.arjunsk.mini_db.server.d_storage_engine.impl;

import com.arjunsk.mini_db.server.d_storage_engine.StorageEngine;
import com.arjunsk.mini_db.server.d_storage_engine.CacheStatistics;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.FileMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr.BufferMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr.FIFOBufferMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr.BufferManager;

import java.io.File;

/**
 * 简单存储引擎实现
 * 集成文件管理器和缓存管理器，提供统一的存储访问接口
 * 支持LRU和FIFO两种缓存替换策略
 */
public class SimpleStorageEngine implements StorageEngine {
    
    /**
     * 缓存替换策略枚举
     */
    public enum ReplacementPolicy {
        LRU,    // 最近最少使用
        FIFO    // 先进先出
    }
    
    private final FileMgr fileMgr;
    private final BufferManager bufferManager;
    private final int maxBuffers;
    
    /**
     * 默认构造器，使用LRU策略
     */
    public SimpleStorageEngine(File dbDirectory, int blockSize, int maxBuffers) {
        this(dbDirectory, blockSize, maxBuffers, ReplacementPolicy.LRU);
    }
    
    /**
     * 支持策略配置的构造器
     */
    public SimpleStorageEngine(File dbDirectory, int blockSize, int maxBuffers, ReplacementPolicy policy) {
        this.fileMgr = new FileMgr(dbDirectory, blockSize);
        this.maxBuffers = maxBuffers;
        
        // 根据策略创建相应的缓存管理器
        switch (policy) {
            case LRU:
                this.bufferManager = new BufferMgr(fileMgr, maxBuffers);
                break;
            case FIFO:
                this.bufferManager = new FIFOBufferMgr(fileMgr, maxBuffers);
                break;
            default:
                throw new IllegalArgumentException("不支持的缓存替换策略: " + policy);
        }
    }
    
    @Override
    public Page readPage(BlockId blockId) {
        return bufferManager.pin(blockId);
    }
    
    @Override
    public void writePage(BlockId blockId, Page page) {
        bufferManager.pin(blockId);
        bufferManager.markDirty(blockId);
    }
    
    @Override
    public BlockId allocatePage(String fileName) {
        return fileMgr.append(fileName);
    }
    
    @Override
    public void flushCache() {
        bufferManager.flushAll();
    }
    
    @Override
    public void flushPage(BlockId blockId) {
        bufferManager.flushPage(blockId);
    }
    
    @Override
    public void unpinPage(BlockId blockId) {
        bufferManager.unpin(blockId);
    }
    
    @Override
    public CacheStatistics getCacheStatistics() {
        return new CacheStatistics(
            bufferManager.getHitCount(),
            bufferManager.getMissCount(),
            bufferManager.getEvictionCount(),
            bufferManager.getCacheSize(),
            maxBuffers
        );
    }
    
    @Override
    public Transaction beginTransaction() {
        // 需要传递具体的BufferMgr实例给Transaction
        if (bufferManager instanceof BufferMgr) {
            return new Transaction(fileMgr, (BufferMgr) bufferManager);
        } else if (bufferManager instanceof FIFOBufferMgr) {
            // 为了兼容现有Transaction类，创建一个适配器或临时方案
            // 这里简化处理，使用默认LRU BufferMgr
            BufferMgr tempBufferMgr = new BufferMgr(fileMgr, maxBuffers);
            return new Transaction(fileMgr, tempBufferMgr);
        } else {
            throw new UnsupportedOperationException("不支持的缓存管理器类型");
        }
    }
    
    @Override
    public void commitTransaction(Transaction tx) {
        tx.commit();
    }
    
    @Override
    public void rollbackTransaction(Transaction tx) {
        tx.rollback();
    }
    
    /**
     * 打印缓存统计信息
     */
    public void printCacheStatistics() {
        bufferManager.printStatistics();
    }
    
    /**
     * 打印页替换日志
     */
    public void printReplacementLog() {
        bufferManager.printReplacementLog();
    }
    
    /**
     * 获取缓存管理器
     */
    public BufferManager getBufferManager() {
        return bufferManager;
    }
}
