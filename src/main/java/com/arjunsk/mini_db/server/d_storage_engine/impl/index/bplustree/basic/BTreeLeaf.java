package com.arjunsk.mini_db.server.d_storage_engine.impl.index.bplustree.basic;

import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId;
import com.arjunsk.mini_db.server.d_storage_engine.impl.index.bplustree.basic.common.BTPage;
import com.arjunsk.mini_db.server.d_storage_engine.impl.index.bplustree.basic.common.DirEntry;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.RecordKey;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TablePhysicalLayout;

/**
 * 保存B树叶子块内容的对象。
 */
public class BTreeLeaf {
    private Transaction tx;
    private TablePhysicalLayout recordValueLayout;
    private D_Constant searchkey;
    private BTPage contents;
    private int currentslot;
    private String filename;

    /**
     * 打开一个缓冲区来保存指定的叶子块。
     * 缓冲区定位在具有指定搜索键的第一个记录之前（如果有的话）。
     *
     * @param blk             磁盘块的引用
     * @param recordValueLayout B树叶子文件的元数据
     * @param searchkey       搜索键值
     * @param tx              调用事务
     */
    public BTreeLeaf(Transaction tx, BlockId blk, TablePhysicalLayout recordValueLayout, D_Constant searchkey) {
        this.tx = tx;
        this.recordValueLayout = recordValueLayout;
        this.searchkey = searchkey;
        contents = new BTPage(tx, blk, recordValueLayout);
        currentslot = contents.findSlotBefore(searchkey);
        filename = blk.getFileName();
    }

    /**
     * Closes the leaf page.
     */
    public void close() {
        contents.close();
    }

    /**
     * Moves to the next leaf record having the
     * previously-specified search key.
     * Returns false if there is no more such records.
     *
     * @return false if there are no more leaf records for the search key
     */
    public boolean next() {
        currentslot++;
        if (currentslot >= contents.getNumRecs()) {
            return tryOverflow();
        } else if (contents.getDataVal(currentslot).equals(searchkey)) {
            return true;
        } else {
            // 如果当前记录的值不等于搜索键，检查是否应该停止
            D_Constant currentVal = contents.getDataVal(currentslot);
            if (currentVal.compareTo(searchkey) > 0) {
                // 当前值大于搜索键，说明没有更多匹配的记录
                return false;
            }
            return tryOverflow();
        }
    }

    /**
     * Returns the dataRID value of the current leaf record.
     *
     * @return the dataRID of the current record
     */
    public RecordKey getDataRid() {
        return contents.getDataRid(currentslot);
    }

    /**
     * Deletes the leaf record having the specified dataRID
     *
     * @param value the dataRId whose record is to be deleted
     */
    public void delete(RecordKey value) {
        while (next())
            if (getDataRid().equals(value)) {
                contents.delete(currentslot);
                return;
            }
    }

    /**
     * Inserts a new leaf record having the specified dataRID
     * and the previously-specified search key.
     *
     * DONE: If the record does not fit in the page, then
     * the page splits and the method returns the
     * directory entry for the new page;
     * otherwise, the method returns null.
     *
     * DONE: If all of the records in the page have the same dataval,
     * then the block does not split; instead, all but one of the
     * records are placed into an overflow block.
     *
     * @param value the dataRID value of the new record
     * @return the directory entry of the newly-split page, if one exists.
     */
    public DirEntry insert(RecordKey value) {
        if (contents.getFlag() >= 0 && contents.getDataVal(0).compareTo(searchkey) > 0) {
            D_Constant firstval = contents.getDataVal(0);
            BlockId newblk = contents.split(0, contents.getFlag());
            currentslot = 0;
            contents.setFlag(-1);
            contents.insertLeaf(currentslot, searchkey, value);
            return new DirEntry(firstval, newblk.getBlockNumber());
        }

        currentslot++;
        contents.insertLeaf(currentslot, searchkey, value);
        if (!contents.isFull())
            return null;
        // else page is full, so split it
        D_Constant firstkey = contents.getDataVal(0);
        D_Constant lastkey = contents.getDataVal(contents.getNumRecs() - 1);
        if (lastkey.equals(firstkey)) {
            // create an overflow block to hold all but the first record
            BlockId newblk = contents.split(1, contents.getFlag());
            contents.setFlag(newblk.getBlockNumber());
            return null;
        } else {
            int splitpos = contents.getNumRecs() / 2;
            D_Constant splitkey = contents.getDataVal(splitpos);
            if (splitkey.equals(firstkey)) {
                // move right, looking for the next key
                while (contents.getDataVal(splitpos).equals(splitkey))
                    splitpos++;
                splitkey = contents.getDataVal(splitpos);
            } else {
                // move left, looking for first entry having that key
                while (contents.getDataVal(splitpos - 1).equals(splitkey))
                    splitpos--;
            }
            BlockId newblk = contents.split(splitpos, -1);
            return new DirEntry(splitkey, newblk.getBlockNumber());
        }
    }

    private boolean tryOverflow() {
        D_Constant firstkey = contents.getDataVal(0);
        int flag = contents.getFlag();
        if (!searchkey.equals(firstkey) || flag < 0)
            return false;
        contents.close();
        BlockId nextblk = new BlockId(filename, flag);
        contents = new BTPage(tx, nextblk, recordValueLayout);
        currentslot = 0;
        
        // 检查新块中是否有匹配的记录
        if (contents.getNumRecs() > 0 && contents.getDataVal(0).equals(searchkey)) {
            return true;
        }
        return false;
    }
}
