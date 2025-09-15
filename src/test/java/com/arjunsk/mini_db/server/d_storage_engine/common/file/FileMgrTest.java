//package com.arjunsk.mini_db.server.d_storage_engine.common.file;
//
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.io.TempDir;
//import static org.junit.jupiter.api.Assertions.*;
//
//import java.io.File;
//
///**
// * FileMgr 的单元测试
// * 测试页面分配、释放和重用功能
// */
//public class FileMgrTest {
//
//    private FileMgr fileMgr;
//    private static final int BLOCK_SIZE = 4096;
//
//    @TempDir
//    File tempDir;
//
//    @BeforeEach
//    void setUp() {
//        fileMgr = new FileMgr(tempDir, BLOCK_SIZE);
//    }
//
//    @Test
//    void testBasicPageAllocation() {
//        String filename = "test.tbl";
//
//        // 分配新页面
//        BlockId block1 = fileMgr.append(filename);
//        assertNotNull(block1);
//        assertEquals(filename, block1.getFileName());
//        assertEquals(0, block1.getBlockNumber());
//
//        // 分配第二个页面
//        BlockId block2 = fileMgr.append(filename);
//        assertNotNull(block2);
//        assertEquals(1, block2.getBlockNumber());
//    }
//
//    @Test
//    void testDeallocateAndReusePage() {
//        String filename = "test.tbl";
//
//        // 分配页面
//        BlockId block1 = fileMgr.append(filename);
//        BlockId block2 = fileMgr.append(filename);
//        BlockId block3 = fileMgr.append(filename);
//
//        assertEquals(0, block1.getBlockNumber());
//        assertEquals(1, block2.getBlockNumber());
//        assertEquals(2, block3.getBlockNumber());
//
//        // 释放中间的页面
//        fileMgr.deallocatePage(block2);
//
//        // 再次分配，应该重用释放的页面
//        BlockId reusedBlock = fileMgr.append(filename);
//        assertEquals(1, reusedBlock.getBlockNumber()); // 应该重用block2的编号
//        assertEquals(filename, reusedBlock.getFileName());
//    }
//
//    @Test
//    void testMultipleDeallocationAndReuse() {
//        String filename = "test.tbl";
//
//        // 分配多个页面
//        BlockId[] blocks = new BlockId[5];
//        for (int i = 0; i < 5; i++) {
//            blocks[i] = fileMgr.append(filename);
//            assertEquals(i, blocks[i].getBlockNumber());
//        }
//
//        // 释放多个页面
//        fileMgr.deallocatePage(blocks[1]); // 释放块1
//        fileMgr.deallocatePage(blocks[3]); // 释放块3
//
//        // 重新分配，应该按FIFO顺序重用
//        BlockId reused1 = fileMgr.append(filename);
//        BlockId reused2 = fileMgr.append(filename);
//
//        // 由于使用队列，应该先重用块1，再重用块3
//        assertEquals(1, reused1.getBlockNumber());
//        assertEquals(3, reused2.getBlockNumber());
//    }
//
//    @Test
//    void testDeallocateNonExistentPage() {
//        String filename = "test.tbl";
//
//        // 尝试释放不存在的页面，应该不抛出异常
//        BlockId nonExistentBlock = new BlockId(filename, 999);
//        assertDoesNotThrow(() -> fileMgr.deallocatePage(nonExistentBlock));
//    }
//
//    @Test
//    void testDuplicateDeallocation() {
//        String filename = "test.tbl";
//
//        // 分配页面
//        BlockId block = fileMgr.append(filename);
//
//        // 多次释放同一页面，应该不会重复添加到空闲列表
//        fileMgr.deallocatePage(block);
//        fileMgr.deallocatePage(block);
//
//        // 只应该重用一次
//        BlockId reused1 = fileMgr.append(filename);
//        BlockId reused2 = fileMgr.append(filename);
//
//        assertEquals(0, reused1.getBlockNumber()); // 重用原来的块
//        assertEquals(1, reused2.getBlockNumber()); // 分配新块
//    }
//
//    @Test
//    void testPageReadWrite() {
//        String filename = "test.tbl";
//        BlockId blockId = fileMgr.append(filename);
//
//        // 创建测试页面并写入数据
//        Page originalPage = new Page(BLOCK_SIZE);
//        originalPage.setInt(0, 12345);
//        originalPage.setString(4, "Hello World");
//
//        // 写入页面
//        fileMgr.writePage(blockId, originalPage);
//
//        // 读取页面
//        Page readPage = fileMgr.readPage(blockId);
//
//        // 验证数据一致性
//        assertEquals(12345, readPage.getInt(0));
//        assertEquals("Hello World", readPage.getString(4));
//    }
//
//    @Test
//    void testBlockCount() {
//        String filename = "test.tbl";
//
//        // 初始应该没有块
//        assertEquals(0, fileMgr.blockCount(filename));
//
//        // 分配几个块
//        fileMgr.append(filename);
//        assertEquals(1, fileMgr.blockCount(filename));
//
//        fileMgr.append(filename);
//        assertEquals(2, fileMgr.blockCount(filename));
//
//        fileMgr.append(filename);
//        assertEquals(3, fileMgr.blockCount(filename));
//    }
//}
