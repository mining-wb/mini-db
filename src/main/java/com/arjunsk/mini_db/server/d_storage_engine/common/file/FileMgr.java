package com.arjunsk.mini_db.server.d_storage_engine.common.file;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;

/**
 * 文件管理器主要负责所有文件I/O操作。
 * <p>
 * 只接受块进行文件的读写操作。
 */
public class FileMgr {

  private final File dbDirectory;
  private final int blockSize;
  private final boolean isNew;

  public FileMgr(File dbDirectory, int blockSize) {
    this.dbDirectory = dbDirectory;
    this.blockSize = blockSize;

    isNew = !dbDirectory.exists();

    // 如果数据库是新的，创建目录
    if (isNew) {
      dbDirectory.mkdirs();
    }
  }

  //使用文件通道读取该块的内容到页中
  public synchronized void read(BlockId blk, Page p) {
    try {
      RandomAccessFile f = getRandomAccessFile(blk.getFileName());
      f.seek((long) blk.getBlockNumber() * blockSize);
      f.getChannel().read(p.contents());
      f.close();
    } catch (IOException e) {
      throw new RuntimeException("cannot read block " + blk);
    }
  }

  //使用文件通道将块的内容写到页中
  public synchronized void write(BlockId blk, Page p) {
    try {
      RandomAccessFile f = getRandomAccessFile(blk.getFileName());
      f.seek((long) blk.getBlockNumber() * blockSize);
      f.getChannel().write(p.contents());
      f.close();
    } catch (IOException e) {
      throw new RuntimeException("cannot write block" + blk);
    }
  }

  //定义新块，返回块ID
  public synchronized BlockId append(String filename) {
    int newBlockNumber = blockCount(filename);
    BlockId blk = new BlockId(filename, newBlockNumber);
    byte[] b = new byte[blockSize];
    try {
      RandomAccessFile f = getRandomAccessFile(blk.getFileName());
      f.seek((long) blk.getBlockNumber() * blockSize);
      f.write(b);
      f.close();
    } catch (IOException e) {
      throw new RuntimeException("cannot append block" + blk);
    }
    return blk;
  }

  //计算文件中的块数
  public int blockCount(String filename) {
    try {
      RandomAccessFile f = getRandomAccessFile(filename);
      int result = (int) (f.length() / blockSize);
      f.close();
      return result;
    } catch (IOException e) {
      throw new RuntimeException("cannot access " + filename);
    }
  }

  //是否是新创建的
  public boolean isNew() {
    return isNew;
  }

  //返回块大小
  public int blockSize() {
    return blockSize;
  }

  //返回新的RandomAccessFile
  private RandomAccessFile getRandomAccessFile(String fileName) throws FileNotFoundException {
    File dbTable = new File(dbDirectory, fileName);
    return new RandomAccessFile(dbTable, "rws");
  }

  /**
   * 页级读取接口 - 符合指导书要求的read_page(page_id)
   * @param blockId 页标识符
   * @return 读取的页内容
   */
  public synchronized Page readPage(BlockId blockId) {
    Page page = new Page(blockSize);
    read(blockId, page);
    return page;
  }
  
  /**
   * 页级写入接口 - 符合指导书要求的write_page(page_id, data)
   * @param blockId 页标识符
   * @param page 要写入的页内容
   */
  public synchronized void writePage(BlockId blockId, Page page) {
    write(blockId, page);
  }

}
