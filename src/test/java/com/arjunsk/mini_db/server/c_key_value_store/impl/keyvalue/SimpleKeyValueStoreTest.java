package com.arjunsk.mini_db.server.c_key_value_store.impl.keyvalue;

import com.arjunsk.mini_db.server.d_storage_engine.common.file.FileMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr.BufferMgr;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

import java.io.File;

/**
 * SimpleKeyValueStore 的单元测试
 * 测试基本 CRUD 操作和持久化功能
 */
public class SimpleKeyValueStoreTest {
    
    private SimpleKeyValueStore kvStore;
    private Transaction tx;
    private FileMgr fileMgr;
    private BufferMgr bufferMgr;
    private static final int BLOCK_SIZE = 4096;
    private static final int MAX_BUFFERS = 10;
    
    @TempDir
    File tempDir;
    
    @BeforeEach
    void setUp() {
        fileMgr = new FileMgr(tempDir, BLOCK_SIZE);
        bufferMgr = new BufferMgr(fileMgr, MAX_BUFFERS);
        tx = new Transaction(fileMgr, bufferMgr);
        kvStore = new SimpleKeyValueStore(tx, "test_store");
    }
    
    @Test
    void testBasicPutAndGet() {
        // 测试基本的存储和获取
        kvStore.put("key1", "value1");
        kvStore.put("key2", "value2");
        
        assertEquals("value1", kvStore.get("key1"));
        assertEquals("value2", kvStore.get("key2"));
        assertNull(kvStore.get("nonexistent"));
    }
    
    @Test
    void testContainsKey() {
        kvStore.put("existingKey", "value");
        
        assertTrue(kvStore.containsKey("existingKey"));
        assertFalse(kvStore.containsKey("nonExistentKey"));
    }
    
    @Test
    void testDelete() {
        kvStore.put("key1", "value1");
        kvStore.put("key2", "value2");
        
        assertTrue(kvStore.containsKey("key1"));
        kvStore.delete("key1");
        assertFalse(kvStore.containsKey("key1"));
        assertNull(kvStore.get("key1"));
        
        // key2 应该仍然存在
        assertEquals("value2", kvStore.get("key2"));
    }
    
    @Test
    void testSize() {
        assertEquals(0, kvStore.size());
        
        kvStore.put("key1", "value1");
        assertEquals(1, kvStore.size());
        
        kvStore.put("key2", "value2");
        assertEquals(2, kvStore.size());
        
        kvStore.delete("key1");
        assertEquals(1, kvStore.size());
        
        kvStore.delete("key2");
        assertEquals(0, kvStore.size());
    }
    
    @Test
    void testUpdateExistingKey() {
        kvStore.put("key1", "originalValue");
        assertEquals("originalValue", kvStore.get("key1"));
        
        kvStore.put("key1", "updatedValue");
        assertEquals("updatedValue", kvStore.get("key1"));
        assertEquals(1, kvStore.size()); // 大小不应该改变
    }
    
    @Test
    void testEmptyValues() {
        kvStore.put("emptyKey", "");
        assertEquals("", kvStore.get("emptyKey"));
        assertTrue(kvStore.containsKey("emptyKey"));
    }
    
    @Test
    void testSpecialCharacters() {
        String specialKey = "key!@#$%^&*()";
        String specialValue = "value with spaces and 特殊字符";
        
        kvStore.put(specialKey, specialValue);
        assertEquals(specialValue, kvStore.get(specialKey));
    }
    
    @Test
    void testLargeValues() {
        StringBuilder largeValue = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            largeValue.append("This is a long string to test large values. ");
        }
        
        kvStore.put("largeKey", largeValue.toString());
        assertEquals(largeValue.toString(), kvStore.get("largeKey"));
    }
    
    @Test
    void testPersistenceAfterRestart() {
        // 写入数据
        kvStore.put("persistentKey1", "persistentValue1");
        kvStore.put("persistentKey2", "persistentValue2");
        tx.commit(); // 确保数据写入磁盘
        
        // 模拟重启 - 创建新的存储实例
        Transaction newTx = new Transaction(fileMgr, bufferMgr);
        SimpleKeyValueStore newKvStore = new SimpleKeyValueStore(newTx, "test_store");
        
        // 验证数据仍然存在
        assertEquals("persistentValue1", newKvStore.get("persistentKey1"));
        assertEquals("persistentValue2", newKvStore.get("persistentKey2"));
        assertEquals(2, newKvStore.size());
    }
    
    @Test
    void testPersistenceWithUpdatesAndDeletes() {
        // 初始数据
        kvStore.put("key1", "value1");
        kvStore.put("key2", "value2");
        kvStore.put("key3", "value3");
        tx.commit();
        
        // 更新和删除
        kvStore.put("key1", "updatedValue1");
        kvStore.delete("key2");
        kvStore.put("key4", "value4");
        tx.commit();
        
        // 重启后验证
        Transaction newTx = new Transaction(fileMgr, bufferMgr);
        SimpleKeyValueStore newKvStore = new SimpleKeyValueStore(newTx, "test_store");
        
        assertEquals("updatedValue1", newKvStore.get("key1"));
        assertNull(newKvStore.get("key2"));
        assertEquals("value3", newKvStore.get("key3"));
        assertEquals("value4", newKvStore.get("key4"));
        assertEquals(3, newKvStore.size());
    }
    
    @Test
    void testConcurrentAccess() {
        // 测试基本的并发安全性
        kvStore.put("concurrentKey", "initialValue");
        
        // 模拟并发访问
        Thread writer = new Thread(() -> {
            for (int i = 0; i < 10; i++) {
                kvStore.put("concurrentKey", "value" + i);
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        
        Thread reader = new Thread(() -> {
            for (int i = 0; i < 10; i++) {
                String value = kvStore.get("concurrentKey");
                assertNotNull(value);
                try {
                    Thread.sleep(1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        
        assertDoesNotThrow(() -> {
            writer.start();
            reader.start();
            writer.join();
            reader.join();
        });
    }
}
