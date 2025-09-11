package com.arjunsk.mini_db.server.c_key_value_store.impl.keyvalue;

import com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/**
 * 简单的键值存储实现
 * 使用内存HashMap作为主要存储，支持持久化到磁盘
 */
public class SimpleKeyValueStore implements KeyValueStore {
    
    private final Map<String, String> cache;
    private final Transaction tx;
    private final String storeName;
    private final String fileName;
    
    public SimpleKeyValueStore(Transaction tx, String storeName) {
        this.cache = new ConcurrentHashMap<>();
        this.tx = tx;
        this.storeName = storeName;
        this.fileName = storeName + "_kv.tbl";
        loadFromDisk();
    }
    
    @Override
    public void put(String key, String value) {
        cache.put(key, value);
        // 可以在这里添加持久化逻辑
        persistToDisk();
    }
    
    @Override
    public String get(String key) {
        return cache.get(key);
    }
    
    @Override
    public void delete(String key) {
        cache.remove(key);
        persistToDisk();
    }
    
    @Override
    public boolean containsKey(String key) {
        return cache.containsKey(key);
    }
    
    @Override
    public int size() {
        return cache.size();
    }
    
    /**
     * 从磁盘加载数据到内存缓存
     */
    private void loadFromDisk() {
        try {
            int blockCount = tx.blockCount(fileName);
            for (int i = 0; i < blockCount; i++) {
                BlockId blockId = new BlockId(fileName, i);
                
                // 使用Transaction的方法读取页面中的键值对数量
                int pairCount = tx.getInt(blockId, 0);
                int offset = 4;
                
                for (int j = 0; j < pairCount && offset < tx.blockSize() - 8; j++) {
                    try {
                        // 读取键的长度
                        int keyLength = tx.getInt(blockId, offset);
                        offset += 4;
                        
                        // 读取键的值
                        String key = tx.getString(blockId, offset);
                        offset += Page.maxBytesRequiredForString(key.length());
                        
                        if (offset < tx.blockSize() - 4) {
                            // 读取值的长度
                            int valueLength = tx.getInt(blockId, offset);
                            offset += 4;
                            
                            // 读取值的值
                            String value = tx.getString(blockId, offset);
                            offset += Page.maxBytesRequiredForString(value.length());
                            cache.put(key, value);
                        }
                    } catch (Exception e) {
                        // 如果读取出错，跳过这个键值对
                        break;
                    }
                }
            }
        } catch (Exception e) {
            // 如果文件不存在或读取失败，从空缓存开始
        }
    }
    
    /**
     * 将内存缓存持久化到磁盘
     */
    private synchronized void persistToDisk() {
        try {
            // 确保块存在
            if (tx.blockCount(fileName) == 0) {
                tx.append(fileName);
            }
            
            BlockId blockId = new BlockId(fileName, 0);
            int offset = 4; // 预留4字节存储键值对数量
            int pairCount = 0;
            
            // 先写入键值对数量（初始为0）
            tx.setInt(blockId, 0, 0);
            
            for (Map.Entry<String, String> entry : cache.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue();
                
                int keySize = Page.maxBytesRequiredForString(key.length());
                int valueSize = Page.maxBytesRequiredForString(value.length());
                
                // 检查是否有足够空间
                if (offset + keySize + valueSize > tx.blockSize()) {
                    break; // 页面空间不足，简化处理
                }
                
                // 写入键的长度
                tx.setInt(blockId, offset, key.length());
                offset += 4;
                
                // 写入键的值
                tx.setString(blockId, offset, key);
                offset += keySize;
                
                // 写入值的长度
                tx.setInt(blockId, offset, value.length());
                offset += 4;
                
                // 写入值的值
                tx.setString(blockId, offset, value);
                offset += valueSize;
                pairCount++;
            }
            
            // 更新键值对数量
            tx.setInt(blockId, 0, pairCount);
            
        } catch (Exception e) {
            // 持久化失败，但不影响内存操作
            System.err.println("Failed to persist KV store: " + e.getMessage());
        }
    }
}
