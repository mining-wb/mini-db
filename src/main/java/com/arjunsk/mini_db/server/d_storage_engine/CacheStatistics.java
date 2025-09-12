package com.arjunsk.mini_db.server.d_storage_engine;

/**
 * 缓存统计信息类
 * 记录缓存命中率、替换次数等统计信息
 */
public class CacheStatistics {
    
    private final long hitCount;
    private final long missCount;
    private final long evictionCount;
    private final double hitRate;
    private final int cacheSize;
    private final int maxCacheSize;
    
    public CacheStatistics(long hitCount, long missCount, long evictionCount, 
                          int cacheSize, int maxCacheSize) {
        this.hitCount = hitCount;
        this.missCount = missCount;
        this.evictionCount = evictionCount;
        this.cacheSize = cacheSize;
        this.maxCacheSize = maxCacheSize;
        
        long total = hitCount + missCount;
        this.hitRate = total > 0 ? (double) hitCount / total : 0.0;
    }
    
    public long getHitCount() {
        return hitCount;
    }
    
    public long getMissCount() {
        return missCount;
    }
    
    public long getEvictionCount() {
        return evictionCount;
    }
    
    public double getHitRate() {
        return hitRate;
    }
    
    public int getCacheSize() {
        return cacheSize;
    }
    
    public int getMaxCacheSize() {
        return maxCacheSize;
    }
    
    @Override
    public String toString() {
        return String.format(
            "缓存统计信息:\n" +
            "  命中次数: %d\n" +
            "  未命中次数: %d\n" +
            "  命中率: %.2f%%\n" +
            "  替换次数: %d\n" +
            "  当前缓存大小: %d/%d",
            hitCount, missCount, hitRate * 100, evictionCount, cacheSize, maxCacheSize
        );
    }
}
