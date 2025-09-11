package com.arjunsk.mini_db.server.d_storage_engine.common.transaction;

import com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.FileMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr.BufferMgr;

import java.util.*;
import java.io.*;


public class Transaction {
    //文件最后
    private static final int END_OF_FILE = -1;
    //下一个事务编号
    private static int nextTxNum = 0;
    private FileMgr fm;
    private BufferMgr bm;
    //事务唯一编号
    private int txnum;
    
    // 事务日志记录 - 用于回滚和恢复
    private List<LogRecord> transactionLog = new ArrayList<>();
    private Map<BlockId, Page> originalPages = new HashMap<>(); // 保存原始页内容


    public Transaction(FileMgr fm, BufferMgr bm) {
        this.fm = fm;
        this.bm = bm;
        txnum = nextTxNumber();
    }

    //下一个事务编号
    private static synchronized int nextTxNumber() {
        nextTxNum++;
        return nextTxNum;
    }

    //提交事务：写入磁盘
    public void commit() {
        bm.flushAll();
    }

    /**
     * 回滚事务 - 撤销所有未提交的修改
     * 基于事务日志恢复页面的原始状态
     */
    public void rollback() {
        // 按逆序回滚操作（LIFO - Last In First Out）
        for (int i = transactionLog.size() - 1; i >= 0; i--) {
            LogRecord record = transactionLog.get(i);
            rollbackLogRecord(record);
        }
        
        // 清理事务状态
        transactionLog.clear();
        originalPages.clear();
        
        System.out.println("事务 " + txnum + " 已回滚");
    }

    /**
     * 恢复机制 - 从持久化日志中恢复事务状态
     * 实现基本的Redo/Undo恢复算法
     */
    public void recover() {
        try {
            // 1. 读取持久化的事务日志
            List<LogRecord> persistedLog = loadPersistedLog();
            
            // 2. Redo阶段：重做已提交事务的操作
            for (LogRecord record : persistedLog) {
                if (record.isCommitted()) {
                    redoLogRecord(record);
                }
            }
            
            // 3. Undo阶段：撤销未提交事务的操作
            for (int i = persistedLog.size() - 1; i >= 0; i--) {
                LogRecord record = persistedLog.get(i);
                if (!record.isCommitted()) {
                    rollbackLogRecord(record);
                }
            }
            
            System.out.println("事务恢复完成");
            
        } catch (IOException e) {
            System.err.println("事务恢复失败: " + e.getMessage());
            throw new RuntimeException("事务恢复失败", e);
        }
    }

    /**
     * 增加块的pin计数，固定块
     */
    public void pin(BlockId blk) {
        bm.pin(blk);
    }

    /**
     * 解固块
     */
    public void unpin(BlockId blk) {
        bm.unpin(blk);
    }

    /**
     * 固定块并返回页内容
     */
    public synchronized Page getPage(BlockId blk) {
        return bm.pin(blk);
    }

    //固定块，获取页内容，返回指定偏移量的整数
    public synchronized int getInt(BlockId blk, int offset) {
        Page contents = bm.pin(blk);
        return contents.getInt(offset);
    }

    //固定块，获取页内容，返回指定偏移量的字符串
    public synchronized String getString(BlockId blk, int offset) {
        Page contents = bm.pin(blk);
        return contents.getString(offset);
    }

    /**
     * 在指定块的指定偏移量处存储一个整数。
     * 该方法首先获取该块的 X锁。
     * 然后，它读取该偏移量的当前值，
     * 将其放入更新日志记录中，并
     * 将该记录写入日志。
     * 最后，它调用缓冲区来存储该值，
     * 并传入日志记录的 LSN 和事务 ID。
     */
    public synchronized void setInt(BlockId blk, int offset, int val) {
        Page contents = bm.pin(blk);
        
        // 记录原始值用于回滚
        int oldValue = contents.getInt(offset);
        saveOriginalPageIfNeeded(blk, contents);
        
        // 创建日志记录
        LogRecord logRecord = new LogRecord(txnum, blk, offset, 
                                          LogRecord.Type.INTEGER, oldValue, val);
        transactionLog.add(logRecord);
        
        // 执行修改
        contents.setInt(offset, val);
        bm.markDirty(blk);
    }

    /**
     * 将字符串存储在指定块的指定偏移量处。
     * 该方法首先获取该块的 X锁。
     * 然后，它读取该偏移量的当前值，
     * 将其放入更新日志记录中，并
     * 将该记录写入日志。
     * 最后，它调用缓冲区来存储该值，
     * 并传入日志记录的 LSN 和事务 ID。
     */
    public synchronized void setString(BlockId blk, int offset, String val) {
        Page contents = bm.pin(blk);
        
        // 记录原始值用于回滚
        String oldValue = contents.getString(offset);
        saveOriginalPageIfNeeded(blk, contents);
        
        // 创建日志记录
        LogRecord logRecord = new LogRecord(txnum, blk, offset, 
                                          LogRecord.Type.STRING, oldValue, val);
        transactionLog.add(logRecord);
        
        // 执行修改
        contents.setString(offset, val);
        bm.markDirty(blk);
    }

    /**
     * 返回指定文件中的块数。
     * 此方法首先获取文件末尾的 S锁，然后请求文件管理器返回文件大小。
     */
    public synchronized int blockCount(String filename) {
        return fm.blockCount(filename);
    }

    /**
     * 将新块附加到指定文件的末尾
     * 并返回对它的引用。
     * 此方法首先在
     * “文件末尾”获取 XLock，然后执行附加操作。
     */
    public synchronized BlockId append(String filename) {
        return fm.append(filename);
    }

    public synchronized int blockSize() {
        return fm.blockSize();
    }
    
    /**
     * 保存页面的原始内容（如果还未保存）
     */
    private void saveOriginalPageIfNeeded(BlockId blockId, Page currentPage) {
        if (!originalPages.containsKey(blockId)) {
            // 创建页面副本
            Page originalPage = new Page(currentPage.getSize());
            // 复制内容
            originalPage.copyFrom(currentPage);
            originalPages.put(blockId, originalPage);
        }
    }
    
    /**
     * 回滚单个日志记录
     */
    private void rollbackLogRecord(LogRecord record) {
        try {
            Page contents = bm.pin(record.getBlockId());
            
            if (record.getType() == LogRecord.Type.INTEGER) {
                contents.setInt(record.getOffset(), (Integer) record.getOldValue());
            } else if (record.getType() == LogRecord.Type.STRING) {
                contents.setString(record.getOffset(), (String) record.getOldValue());
            }
            
            bm.markDirty(record.getBlockId());
        } catch (Exception e) {
            System.err.println("回滚日志记录失败: " + e.getMessage());
        }
    }
    
    /**
     * 重做单个日志记录
     */
    private void redoLogRecord(LogRecord record) {
        try {
            Page contents = bm.pin(record.getBlockId());
            
            if (record.getType() == LogRecord.Type.INTEGER) {
                contents.setInt(record.getOffset(), (Integer) record.getNewValue());
            } else if (record.getType() == LogRecord.Type.STRING) {
                contents.setString(record.getOffset(), (String) record.getNewValue());
            }
            
            bm.markDirty(record.getBlockId());
        } catch (Exception e) {
            System.err.println("重做日志记录失败: " + e.getMessage());
        }
    }
    
    /**
     * 从磁盘加载持久化的事务日志
     */
    private List<LogRecord> loadPersistedLog() throws IOException {
        List<LogRecord> log = new ArrayList<>();
        File logFile = new File("transaction_" + txnum + ".log");
        
        if (!logFile.exists()) {
            return log; // 返回空日志
        }
        
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(logFile))) {
            while (true) {
                try {
                    LogRecord record = (LogRecord) ois.readObject();
                    log.add(record);
                } catch (EOFException e) {
                    break; // 到达文件末尾
                }
            }
        } catch (ClassNotFoundException e) {
            throw new IOException("无法读取日志记录", e);
        }
        
        return log;
    }
    
    /**
     * 将事务日志持久化到磁盘
     */
    public void persistLog() throws IOException {
        File logFile = new File("transaction_" + txnum + ".log");
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(logFile))) {
            for (LogRecord record : transactionLog) {
                oos.writeObject(record);
            }
        }
    }
    
    /**
     * 日志记录内部类 - 记录事务的所有修改操作
     */
    public static class LogRecord implements Serializable {
        private static final long serialVersionUID = 1L;
        
        public enum Type {
            INTEGER, STRING
        }
        
        private final int transactionId;
        private final BlockId blockId;
        private final int offset;
        private final Type type;
        private final Object oldValue;
        private final Object newValue;
        private boolean committed = false;
        private final long timestamp;
        
        public LogRecord(int transactionId, BlockId blockId, int offset, 
                        Type type, Object oldValue, Object newValue) {
            this.transactionId = transactionId;
            this.blockId = blockId;
            this.offset = offset;
            this.type = type;
            this.oldValue = oldValue;
            this.newValue = newValue;
            this.timestamp = System.currentTimeMillis();
        }
        
        // Getters
        public int getTransactionId() { return transactionId; }
        public BlockId getBlockId() { return blockId; }
        public int getOffset() { return offset; }
        public Type getType() { return type; }
        public Object getOldValue() { return oldValue; }
        public Object getNewValue() { return newValue; }
        public boolean isCommitted() { return committed; }
        public long getTimestamp() { return timestamp; }
        
        public void setCommitted(boolean committed) {
            this.committed = committed;
        }
        
        @Override
        public String toString() {
            return String.format("LogRecord[tx=%d, block=%s, offset=%d, type=%s, old=%s, new=%s, committed=%s]",
                    transactionId, blockId, offset, type, oldValue, newValue, committed);
        }
    }
}
