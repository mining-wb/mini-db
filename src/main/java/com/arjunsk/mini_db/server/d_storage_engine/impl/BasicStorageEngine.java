package com.arjunsk.mini_db.server.d_storage_engine.impl;

import com.arjunsk.mini_db.server.d_storage_engine.StorageEngine;
import com.arjunsk.mini_db.server.d_storage_engine.CacheStatistics;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.FileMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr.BufferMgr;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.TablePageManager;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TablePhysicalLayout;

import java.io.File;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/**
 * 基础存储引擎实现
 * 封装存储层（基于 FileMgr + BufferMgr），提供对 KV 存储的持久化支持
 */
public class BasicStorageEngine implements StorageEngine {
    
    private final FileMgr fileMgr;
    private final BufferMgr bufferMgr;
    private final int blockSize;
    
    // 表页管理器缓存 - 管理每个表的页释放
    private final Map<String, TablePageManager> tablePageManagers = new ConcurrentHashMap<>();
    
    /**
     * 构造函数
     * @param dbDirectory 数据库目录
     * @param blockSize 块大小
     * @param maxBuffers 最大缓冲区数量
     */
    public BasicStorageEngine(File dbDirectory, int blockSize, int maxBuffers) {
        this.blockSize = blockSize;
        this.fileMgr = new FileMgr(dbDirectory, blockSize);
        this.bufferMgr = new BufferMgr(fileMgr, maxBuffers);
    }
    
    @Override
    public Page readPage(BlockId blockId) {
        return fileMgr.readPage(blockId);
    }
    
    @Override
    public void writePage(BlockId blockId, Page page) {
        fileMgr.writePage(blockId, page);
    }
    
    @Override
    public BlockId allocatePage(String fileName) {
        return fileMgr.append(fileName);
    }
    
    /**
     * 释放页面 - 统一页面释放接口
     * 通过TablePageManager实现页面的逻辑释放和重用管理
     * @param blockId 要释放的页面标识符
     */
    public void deallocatePage(BlockId blockId) {
        String fileName = blockId.getFileName();
        String tableName = extractTableName(fileName);
        
        // 获取或创建表页管理器
        TablePageManager pageManager = getOrCreateTablePageManager(tableName);
        
        // 找到页在表中的索引并释放
        int pageIndex = findPageIndex(pageManager, blockId);
        if (pageIndex >= 0) {
            pageManager.freePage(pageIndex);
            System.out.println("页面已释放: " + blockId + " (表: " + tableName + ", 索引: " + pageIndex + ")");
        } else {
            System.err.println("警告：未找到要释放的页面: " + blockId);
        }
    }
    
    @Override
    public void flushCache() {
        bufferMgr.flushAll();
    }
    
    @Override
    public void flushPage(BlockId blockId) {
        bufferMgr.flushPage(blockId);
    }
    
    @Override
    public void unpinPage(BlockId blockId) {
        bufferMgr.unpin(blockId);
    }
    
    @Override
    public CacheStatistics getCacheStatistics() {
        return new CacheStatistics(
            bufferMgr.getHitCount(),
            bufferMgr.getMissCount(),
            bufferMgr.getEvictionCount(),
            bufferMgr.getCacheSize(),
            getMaxBuffers()
        );
    }
    
    @Override
    public Transaction beginTransaction() {
        return new Transaction(fileMgr, bufferMgr);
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
     * 获取块大小
     * @return 块大小
     */
    public int getBlockSize() {
        return blockSize;
    }
    
    /**
     * 获取文件管理器
     * @return 文件管理器
     */
    public FileMgr getFileMgr() {
        return fileMgr;
    }
    
    /**
     * 获取缓冲区管理器
     * @return 缓冲区管理器
     */
    public BufferMgr getBufferMgr() {
        return bufferMgr;
    }
    
    /**
     * 获取最大缓冲区数量（通过反射或其他方式获取，这里简化实现）
     * @return 最大缓冲区数量
     */
    private int getMaxBuffers() {
        // 简化实现，实际应该从BufferMgr获取
        return 100; // 默认值
    }
    
    /**
     * 检查数据库是否为新创建的
     * @return 如果是新数据库返回true
     */
    public boolean isNew() {
        return fileMgr.isNew();
    }
    
    /**
     * 获取指定文件的块数量
     * @param fileName 文件名
     * @return 块数量
     */
    public int getBlockCount(String fileName) {
        Transaction tx = beginTransaction();
        try {
            return tx.blockCount(fileName);
        } finally {
            commitTransaction(tx);
        }
    }
    
    /**
     * 打印缓存统计信息
     */
    public void printCacheStatistics() {
        System.out.println(getCacheStatistics().toString());
    }
    
    /**
     * 从文件名提取表名
     * @param fileName 文件名（如 "students.tbl"）
     * @return 表名（如 "students"）
     */
    private String extractTableName(String fileName) {
        if (fileName.endsWith(".tbl")) {
            return fileName.substring(0, fileName.length() - 4);
        }
        return fileName;
    }
    
    /**
     * 获取或创建表页管理器
     * @param tableName 表名
     * @return 表页管理器
     */
    private TablePageManager getOrCreateTablePageManager(String tableName) {
        return tablePageManagers.computeIfAbsent(tableName, name -> {
            // 创建默认的表定义和布局
            TableDefinition tableDef = new TableDefinition();
            tableDef.addIntField("id");
            tableDef.addStringField("data", 100);
            TablePhysicalLayout layout = new TablePhysicalLayout(tableDef);
            
            Transaction tx = beginTransaction();
            try {
                return new TablePageManager(tx, name, layout);
            } finally {
                commitTransaction(tx);
            }
        });
    }
    
    /**
     * 在表页管理器中查找页的索引
     * @param pageManager 表页管理器
     * @param blockId 块标识符
     * @return 页索引，如果未找到返回-1
     */
    private int findPageIndex(TablePageManager pageManager, BlockId blockId) {
        var allPages = pageManager.getAllPages();
        for (int i = 0; i < allPages.size(); i++) {
            if (allPages.get(i).equals(blockId)) {
                return i;
            }
        }
        return -1;
    }
}
