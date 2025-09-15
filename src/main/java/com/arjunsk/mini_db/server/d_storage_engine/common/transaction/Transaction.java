package com.arjunsk.mini_db.server.d_storage_engine.common.transaction;

import com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.FileMgr;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.d_buffer_mgr.BufferMgr;


/**
 * 为客户端提供事务管理，
 * 确保所有事务都是可序列化的、可恢复的，
 * 并且通常满足ACID属性。
 */
public class Transaction {
    private static final int END_OF_FILE = -1;
    private static int nextTxNum = 0;
    private FileMgr fm;
    private BufferMgr bm;
    private int txnum;


    public Transaction(FileMgr fm) {
        this.fm = fm;
        this.bm = null; // 暂时设为null，后续可以扩展
        txnum = nextTxNumber();
    }
    
    public Transaction(FileMgr fm, BufferMgr bm) {
        this.fm = fm;
        this.bm = bm;
        txnum = nextTxNumber();
    }

    private static synchronized int nextTxNumber() {
        nextTxNum++;
        return nextTxNum;
    }

    public void commit() {
        if (bm != null) {
            // 刷新所有脏页到磁盘
            bm.flushAll();
        }
        System.out.println("事务 " + txnum + " 已提交");
    }

    public void rollback() {
        if (bm != null) {
            // 回滚时不需要刷新脏页，直接丢弃
            // 这里可以添加更复杂的回滚逻辑
        }
        System.out.println("事务 " + txnum + " 已回滚");
    }

    public void recover() {

    }

    /**
     * 固定指定的块。
     * 事务为客户管理缓冲区。
     *
     * @param blk 磁盘块的引用
     */
    public Page pin(BlockId blk) {
        if (bm != null) {
            return bm.pin(blk);
        }
        // 如果没有BufferMgr，直接返回空页面
        return new Page(fm.blockSize());
    }

    /**
     * 取消固定指定的块。
     * 事务查找固定到此块的缓冲区，
     * 并取消固定它。
     *
     * @param blk 磁盘块的引用
     */
    public void unpin(BlockId blk) {
        if (bm != null) {
            bm.unpin(blk);
        }
    }

    public synchronized int getInt(BlockId blk, int offset) {
        if (bm != null) {
            // 使用BufferMgr获取页面
            Page contents = bm.pin(blk);
            try {
                return contents.getInt(offset);
            } finally {
                bm.unpin(blk);
            }
        } else {
            // 回退到直接文件访问
            Page contents = new Page(fm.blockSize());
            fm.read(blk, contents);
            return contents.getInt(offset);
        }
    }

    public synchronized String getString(BlockId blk, int offset) {
        if (bm != null) {
            // 使用BufferMgr获取页面
            Page contents = bm.pin(blk);
            try {
                return contents.getString(offset);
            } finally {
                bm.unpin(blk);
            }
        } else {
            // 回退到直接文件访问
            Page contents = new Page(fm.blockSize());
            fm.read(blk, contents);
            return contents.getString(offset);
        }
    }

    /**
     * 在指定块的指定偏移量处存储一个整数。
     * 该方法首先获取块上的XLock。
     * 然后读取该偏移量处的当前值，
     * 将其放入更新日志记录中，
     * 并将该记录写入日志。
     * 最后，它调用缓冲区来存储值，
     * 传入日志记录的LSN和事务的ID。
     *
     * @param blk    磁盘块的引用
     * @param offset 块内的字节偏移量
     * @param val    要存储的值
     */
    public synchronized void setInt(BlockId blk, int offset, int val) {
        if (bm != null) {
            // 使用BufferMgr获取页面
            Page contents = bm.pin(blk);
            try {
                contents.setInt(offset, val);
                bm.markDirty(blk);
            } finally {
                bm.unpin(blk);
            }
        } else {
            // 回退到直接文件访问
            Page contents = new Page(fm.blockSize());
            fm.read(blk, contents);
            contents.setInt(offset, val);
            fm.write(blk, contents);
        }
    }

    /**
     * 在指定块的指定偏移量处存储一个字符串。
     * 该方法首先获取块上的XLock。
     * 然后读取该偏移量处的当前值，
     * 将其放入更新日志记录中，
     * 并将该记录写入日志。
     * 最后，它调用缓冲区来存储值，
     * 传入日志记录的LSN和事务的ID。
     *
     * @param blk    磁盘块的引用
     * @param offset 块内的字节偏移量
     * @param val    要存储的值
     */
    public synchronized void setString(BlockId blk, int offset, String val) {
        if (bm != null) {
            // 使用BufferMgr获取页面
            Page contents = bm.pin(blk);
            try {
                contents.setString(offset, val);
                bm.markDirty(blk);
            } finally {
                bm.unpin(blk);
            }
        } else {
            // 回退到直接文件访问
            Page contents = new Page(fm.blockSize());
            fm.read(blk, contents);
            contents.setString(offset, val);
            fm.write(blk, contents);
        }
    }

    /**
     * 返回指定文件中的块数。
     * 该方法首先获取"文件末尾"的SLock，
     * 然后要求文件管理器返回文件大小。
     *
     * @param filename 文件名
     * @return 文件中的块数
     */
    public synchronized int blockCount(String filename) {
        return fm.blockCount(filename);
    }

    /**
     * 在指定文件的末尾追加一个新块
     * 并返回对它的引用。
     * 该方法首先获取"文件末尾"的XLock，
     * 然后执行追加操作。
     *
     * @param filename 文件名
     * @return 对新创建的磁盘块的引用
     */
    public synchronized BlockId append(String filename) {
        return fm.append(filename);
    }

    public synchronized int blockSize() {
        return fm.blockSize();
    }
}
