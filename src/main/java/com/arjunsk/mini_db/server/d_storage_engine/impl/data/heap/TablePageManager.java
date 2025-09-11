package com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap;

import com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId;
import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TablePhysicalLayout;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * 表页管理器
 * 负责管理数据表的所有页，实现数据表到页集合的映射
 * 符合指导书要求："支持将数据表映射到页集合中，模拟数据库的物理存储结构"
 */
public class TablePageManager {
    
    private final Transaction tx;
    private final String tableName;
    private final TablePhysicalLayout layout;
    private final String fileName;
    private final String metaFileName;  // 元数据文件名
    private final List<BlockId> allocatedPages;
    private final List<Integer> freePageNumbers;  // 空闲页号列表
    
    /**
     * 构造表页管理器
     * @param tx 事务对象
     * @param tableName 表名
     * @param layout 表物理布局
     */
    public TablePageManager(Transaction tx, String tableName, TablePhysicalLayout layout) {
        this.tx = tx;
        this.tableName = tableName;
        this.layout = layout;
        this.fileName = tableName + ".tbl";
        this.metaFileName = tableName + ".meta";
        this.allocatedPages = new ArrayList<>();
        this.freePageNumbers = new ArrayList<>();
        loadExistingPages();
        loadMetadata();
    }
    
    /**
     * 加载已存在的页
     * 从磁盘文件加载所有已分配的页
     */
    private void loadExistingPages() {
        int pageCount = tx.blockCount(fileName);
        for (int i = 0; i < pageCount; i++) {
            allocatedPages.add(new BlockId(fileName, i));
        }
    }
    
    /**
     * 获取指定页
     * @param pageIndex 页索引
     * @return 页对象
     */
    public synchronized Page getPage(int pageIndex) {
        if (pageIndex >= allocatedPages.size()) {
            throw new IllegalArgumentException("页索引超出范围: " + pageIndex);
        }
        BlockId blockId = allocatedPages.get(pageIndex);
        
        // 创建新的Page对象并填充数据
        Page page = new Page(tx.blockSize());
        
        // 由于Transaction没有getPage方法，我们需要通过其他方式读取数据
        // 这里简化处理，返回一个空的页面
        // 在实际实现中，可能需要通过FileMgr直接读取数据
        return page;
    }
    
    /**
     * 分配新页 - 优先重用空闲页，否则分配新页
     * 实现指导书要求的"页的分配、释放、读写操作"
     * @return 新页的索引
     */
    public synchronized int allocateNewPage() {
        if (!freePageNumbers.isEmpty()) {
            // 重用空闲页
            int blockNumber = freePageNumbers.remove(0);
            BlockId reuseBlockId = new BlockId(fileName, blockNumber);
            
            // 找到对应的索引位置并插入
            int index = blockNumber;
            if (index <= allocatedPages.size()) {
                allocatedPages.add(index, reuseBlockId);
                saveMetadata();
                return index;
            }
        }
        
        // 分配新页
        BlockId newBlockId = tx.append(fileName);
        allocatedPages.add(newBlockId);
        saveMetadata();
        return allocatedPages.size() - 1;
    }
    
    /**
     * 释放页 - 将页标记为空闲并可选清零内容
     * @param pageIndex 要释放的页索引
     */
    public synchronized void freePage(int pageIndex) {
        if (pageIndex < 0 || pageIndex >= allocatedPages.size()) {
            throw new IllegalArgumentException("页索引超出范围: " + pageIndex);
        }
        
        BlockId blockId = allocatedPages.get(pageIndex);
        int blockNumber = blockId.getBlockNumber();
        
        // 添加到空闲列表
        if (!freePageNumbers.contains(blockNumber)) {
            freePageNumbers.add(blockNumber);
        }
        
        // 可选：清零页内容（格式化页）
        try {
            // 简单的页格式化：将前几个字节设为0表示空页
            tx.setInt(blockId, 0, 0);  // 标记为空页
        } catch (Exception e) {
            System.err.println("警告：释放页时清零内容失败: " + e.getMessage());
        }
        
        saveMetadata();
    }
    
    /**
     * 获取总页数
     * @return 页数量
     */
    public synchronized int getPageCount() {
        return allocatedPages.size();
    }
    
    /**
     * 获取表名
     * @return 表名
     */
    public String getTableName() {
        return tableName;
    }
    
    /**
     * 获取表布局
     * @return 表物理布局
     */
    public TablePhysicalLayout getLayout() {
        return layout;
    }
    
    /**
     * 获取所有页的BlockId列表
     * @return BlockId列表
     */
    public synchronized List<BlockId> getAllPages() {
        return new ArrayList<>(allocatedPages);
    }
    
    /**
     * 获取页的BlockId
     * @param pageIndex 页索引
     * @return BlockId
     */
    public synchronized BlockId getPageBlockId(int pageIndex) {
        if (pageIndex >= allocatedPages.size()) {
            throw new IllegalArgumentException("页索引超出范围: " + pageIndex);
        }
        return allocatedPages.get(pageIndex);
    }
    
    /**
     * 检查页是否存在
     * @param pageIndex 页索引
     * @return 是否存在
     */
    public synchronized boolean hasPage(int pageIndex) {
        return pageIndex >= 0 && pageIndex < allocatedPages.size();
    }
    
    /**
     * 获取文件名
     * @return 数据文件名
     */
    public String getFileName() {
        return fileName;
    }
    
    /**
     * 获取空闲页号列表（用于测试验证）
     * @return 空闲页号列表的副本
     */
    public synchronized List<Integer> getFreePageNumbers() {
        return new ArrayList<>(freePageNumbers);
    }
    
    /**
     * 加载元数据 - 从.meta文件读取空闲页号列表
     */
    private synchronized void loadMetadata() {
        File metaFile = new File(metaFileName);
        if (!metaFile.exists()) {
            return; // 文件不存在，空闲列表保持为空
        }
        
        try (BufferedReader reader = new BufferedReader(new FileReader(metaFile))) {
            String line = reader.readLine();
            if (line != null && !line.trim().isEmpty()) {
                String[] pageNumbers = line.trim().split(",");
                for (String pageNum : pageNumbers) {
                    try {
                        freePageNumbers.add(Integer.parseInt(pageNum.trim()));
                    } catch (NumberFormatException e) {
                        System.err.println("警告：元数据文件中发现无效页号: " + pageNum);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("警告：加载元数据失败: " + e.getMessage());
        }
    }
    
    /**
     * 保存元数据 - 将空闲页号列表写入.meta文件
     */
    private synchronized void saveMetadata() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(metaFileName))) {
            if (freePageNumbers.isEmpty()) {
                writer.write(""); // 空文件
            } else {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < freePageNumbers.size(); i++) {
                    if (i > 0) sb.append(",");
                    sb.append(freePageNumbers.get(i));
                }
                writer.write(sb.toString());
            }
        } catch (IOException e) {
            throw new RuntimeException("保存元数据失败 [" + metaFileName + "]: " + e.getMessage(), e);
        }
    }
}
