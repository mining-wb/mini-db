package com.arjunsk.mini_db.server.c_key_value_store.impl.keyvalue;

/**
 * 键值存储接口
 * 提供基本的键值对操作功能
 */
public interface KeyValueStore {
    
    /**
     * 存储键值对
     * @param key 键
     * @param value 值
     */
    void put(String key, String value);
    
    /**
     * 根据键获取值
     * @param key 键
     * @return 对应的值，如果不存在返回null
     */
    String get(String key);
    
    /**
     * 删除键值对
     * @param key 要删除的键
     */
    void delete(String key);
    
    /**
     * 检查键是否存在
     * @param key 键
     * @return 如果存在返回true，否则返回false
     */
    boolean containsKey(String key);
    
    /**
     * 获取存储的键值对数量
     * @return 键值对数量
     */
    int size();
}
