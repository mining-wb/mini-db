package com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr;

import com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.FileMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;

import java.util.*;

/**
 * FIFO (先进先出) 缓存管理器
 * 实现FIFO替换策略的页缓存管理
 */
public class FIFOBufferMgr implements BufferManager {
    
    private final FileMgr fileMgr;
    private final int maxBuffers;
    private final Map<BlockId, BufferEntry> bufferPool;
    private final Queue<BlockId> fifoQueue; // FIFO队列
    
    // 统计变量
    private long hitCount = 0;
    private long missCount = 0;
    private long evictionCount = 0;
    private final List<String> replacementLog = new ArrayList<>();
    
    public FIFOBufferMgr(FileMgr fileMgr, int maxBuffers) {
        this.fileMgr = fileMgr;
        this.maxBuffers = maxBuffers;
        this.bufferPool = new HashMap<>();
        this.fifoQueue = new LinkedList<>();
    }
    
    /**
     * 固定页到缓存中
     * 使用FIFO策略进行页替换
     */
    @Override
    public synchronized Page pin(BlockId blockId) {
        BufferEntry entry = bufferPool.get(blockId);
        if (entry == null) {
            // 缓存未命中
            missCount++;
            
            // 如果缓存已满，需要替换
            if (bufferPool.size() >= maxBuffers) {
                evictOldestPage();
            }
            
            // 加载新页
            Page page = new Page(fileMgr.blockSize());
            fileMgr.read(blockId, page);
            entry = new BufferEntry(page);
            bufferPool.put(blockId, entry);
            fifoQueue.offer(blockId); // 加入FIFO队列
        } else {
            // 缓存命中
            hitCount++;
        }
        entry.pin();
        return entry.getPage();
    }
    
    /**
     * 取消固定页
     */
    @Override
    public synchronized void unpin(BlockId blockId) {
        BufferEntry entry = bufferPool.get(blockId);
        if (entry != null) {
            entry.unpin();
        }
    }
    
    /**
     * 标记页为脏页
     */
    @Override
    public synchronized void markDirty(BlockId blockId) {
        BufferEntry entry = bufferPool.get(blockId);
        if (entry != null) {
            entry.setDirty(true);
        }
    }
    
    /**
     * 将所有脏页写入磁盘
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
     * 使用FIFO策略驱逐最旧的页
     */
    private void evictOldestPage() {
        BlockId toEvict = fifoQueue.poll();
        if (toEvict != null) {
            BufferEntry entry = bufferPool.get(toEvict);
            if (entry != null && !entry.isPinned()) {
                // 如果页是脏页，先写回磁盘
                if (entry.isDirty()) {
                    fileMgr.write(toEvict, entry.getPage());
                }
                bufferPool.remove(toEvict);
                evictionCount++;
                replacementLog.add("FIFO替换: " + toEvict + " (时间: " + System.currentTimeMillis() + ")");
            } else {
                // 如果页被固定，重新加入队列
                fifoQueue.offer(toEvict);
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
     * 获取驱逐次数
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
     * 打印缓存统计信息
     */
    @Override
    public void printStatistics() {
        System.out.println("FIFO缓存统计:");
        System.out.println("命中次数: " + hitCount);
        System.out.println("未命中次数: " + missCount);
        System.out.println("命中率: " + String.format("%.2f%%", getHitRate() * 100));
        System.out.println("替换次数: " + evictionCount);
    }
    
    /**
     * 打印页替换日志
     */
    @Override
    public void printReplacementLog() {
        System.out.println("FIFO页替换日志:");
        replacementLog.forEach(System.out::println);
    }
    
    /**
     * 缓冲区条目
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
