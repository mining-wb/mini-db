package com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr;

import com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.FileMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


public class BufferMgr implements BufferManager {
    // 添加统计变量
    private long hitCount = 0;
    private long missCount = 0;
    private long evictionCount = 0;
    private final List<String> replacementLog = new ArrayList<>();
    private final FileMgr fileMgr;
    private final int maxBuffers;
    private final Map<BlockId, BufferEntry> bufferPool;
    
    public BufferMgr(FileMgr fileMgr, int maxBuffers) {
        this.fileMgr = fileMgr;
        this.maxBuffers = maxBuffers;
        // LinkedHashMap with access-order for LRU implementation
        // 移除自动淘汰，改为手动控制以避免误驱逐pinned页
        this.bufferPool = new LinkedHashMap<BlockId, BufferEntry>(maxBuffers + 1, 0.75f, true);
    }
    
    /**
     * 固定页到缓存中，如果缓存满则手动执行LRU淘汰
     * 淘汰时会跳过所有被pinned的页，避免误驱逐
     */
    @Override
    public synchronized Page pin(BlockId blockId) {
        BufferEntry entry = bufferPool.get(blockId);
        if (entry == null) {
            // 缓存未命中
            missCount++;
            
            // 检查是否需要淘汰
            if (bufferPool.size() >= maxBuffers) {
                evictVictim();
            }
            
            Page page = new Page(fileMgr.blockSize());
            fileMgr.read(blockId, page);
            entry = new BufferEntry(page);
            bufferPool.put(blockId, entry);
        } else {
            // 缓存命中
            hitCount++;
        }
        entry.pin();
        return entry.getPage();
    }
    
    /**
     * LRU淘汰算法：从最不常用开始遍历，跳过被pinned的页
     * 只淘汰未被pinned的页，如果没有可淘汰的页则抛出异常
     */
    private void evictVictim() {
        // LinkedHashMap的迭代顺序是LRU顺序（最不常用的在前）
        for (Map.Entry<BlockId, BufferEntry> entry : bufferPool.entrySet()) {
            BufferEntry bufferEntry = entry.getValue();
            if (!bufferEntry.isPinned()) {
                BlockId victimBlockId = entry.getKey();
                
                // 如果是脏页，先写回磁盘
                if (bufferEntry.isDirty()) {
                    fileMgr.write(victimBlockId, bufferEntry.getPage());
                }
                
                // 从缓存中移除
                bufferPool.remove(victimBlockId);
                
                // 更新统计
                evictionCount++;
                replacementLog.add("LRU替换: " + victimBlockId + " (时间: " + System.currentTimeMillis() + ")");
                return;
            }
        }
        
        // 没有找到可淘汰的页
        throw new RuntimeException("缓存已满且所有页都被固定(pinned)，无法分配新页。当前缓存大小: " + 
                                 bufferPool.size() + ", 最大容量: " + maxBuffers);
    }

    /**
     * 获取缓存条目，减少pin计数
     */
    @Override
    public synchronized void unpin(BlockId blockId) {
        BufferEntry entry = bufferPool.get(blockId);
        if (entry != null) {
            entry.unpin();
        }
    }
    
    /**
     * 标注一个页为脏页
     */
    @Override
    public synchronized void markDirty(BlockId blockId) {
        BufferEntry entry = bufferPool.get(blockId);
        if (entry != null) {
            entry.setDirty(true);
        }
    }
    
    /**
     * 将脏页写入磁盘，并将脏页的标记去除
     */
    @Override
    public synchronized void flushAll() {
        for (Map.Entry<BlockId, BufferEntry> entry : bufferPool.entrySet()) {
            BufferEntry bufferEntry = entry.getValue();
            if (bufferEntry.isDirty()) {
                fileMgr.write(entry.getKey(), bufferEntry.getPage());
                bufferEntry.setDirty(false);
            }
        }
    }
    
    /**
     * 获取缓存大小
     */
    @Override
    public synchronized int getCacheSize() {
        return bufferPool.size();
    }
    
    /**
     * 获取页接口 - 符合指导书要求的get_page(page_id)
     * @param blockId 页标识符
     * @return 页内容
     */
    @Override
    public synchronized Page getPage(BlockId blockId) {
        return pin(blockId);
    }
    
    /**
     * 刷新指定页接口 - 符合指导书要求的flush_page(page_id)
     * @param blockId 页标识符
     */
    @Override
    public synchronized void flushPage(BlockId blockId) {
        BufferEntry entry = bufferPool.get(blockId);
        if (entry != null && entry.isDirty()) {
            fileMgr.write(blockId, entry.getPage());
            entry.setDirty(false);
        }
    }

    /**
     * 获取命中次数
     */
    @Override
    public long getHitCount() {
        return hitCount;
    }
    
    /**
     * 获取未命中次数
     */
    @Override
    public long getMissCount() {
        return missCount;
    }
    
    /**
     * 获取替换次数
     */
    @Override
    public long getEvictionCount() {
        return evictionCount;
    }
    
    /**
     * 获取命中率
     */
    public double getHitRate() {
        long total = hitCount + missCount;
        return total > 0 ? (double) hitCount / total : 0.0;
    }

    /**
     * 统计日志
     */
    @Override
    public void printStatistics() {
        System.out.println("缓存统计:");
        System.out.println("命中次数: " + hitCount);
        System.out.println("未命中次数: " + missCount);
        System.out.println("命中率: " + String.format("%.2f%%", getHitRate() * 100));
        System.out.println("替换次数: " + evictionCount);
    }

    /**
     * 页替换日志
     */
    @Override
    public void printReplacementLog() {
        System.out.println("页替换日志:");
        replacementLog.forEach(System.out::println);
    }
    
    /**
     * 管理缓冲区资料的
     */
    private static class BufferEntry {
        private final Page page;
        private int pinCount;
        private boolean dirty;
        
        public BufferEntry(Page page) {
            this.page = page;
            this.pinCount = 0;
            this.dirty = false;
        }

        public Page getPage() {
            return page;
        }

        public void pin() {
            pinCount++;
        }
        
        public void unpin() {
            if (pinCount > 0) {
                pinCount--;
            }
        }
        
        public boolean isPinned() {
            return pinCount > 0;
        }
        
        public boolean isDirty() {
            return dirty;
        }
        
        public void setDirty(boolean dirty) {
            this.dirty = dirty;
        }
    }
}
