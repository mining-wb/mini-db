package com.arjunsk.mini_db.server.d_storage_engine.common.file;

import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * 页面是内存中的块（保存在存储中）
 * <p>
 * 页面包含ByteBuffer，即块中的数据。
 */
public class Page {

  public static Charset CHARSET = StandardCharsets.US_ASCII;
  private ByteBuffer bb;
  private boolean isReleased = false; // 页释放状态标记

  // 用于创建数据缓冲区
  public Page(int blocksize) {
    bb = ByteBuffer.allocateDirect(blocksize);
  }
  
  // 创建默认4KB页
  public Page() {
    this(4096); // 4KB页大小
  }

  //计算存储给定长度的字符串所需的最大字节数
  public static int maxBytesRequiredForString(int strlen) {
    float bytesPerChar = CHARSET.newEncoder().maxBytesPerChar();
    return Integer.BYTES + (strlen * (int) bytesPerChar);
  }

  //从指定偏移量返回4字节的整数
  public int getInt(int offset) {
    checkReleased();
    return bb.getInt(offset);
  }

  //在指定偏移量写入4字节整数n
  public void setInt(int offset, int n) {
    checkReleased();
    bb.putInt(offset, n);
  }

  //从指定偏移量读取字节数组
  public byte[] getBytes(int offset) {
    checkReleased();
    bb.position(offset);
    int length = bb.getInt();
    byte[] b = new byte[length];
    bb.get(b);
    return b;
  }

  //从指定偏移量写入字节数组
  public void setBytes(int offset, byte[] b) {
    checkReleased();
    bb.position(offset);
    bb.putInt(b.length);
    bb.put(b);
  }

  //从指定偏移量获取字符串
  public String getString(int offset) {
    byte[] b = getBytes(offset);
    return new String(b, CHARSET);
  }

  //从指定偏移量写入字符串
  public void setString(int offset, String s) {
    byte[] b = s.getBytes(CHARSET);
    setBytes(offset, b);
  }

  // 包私有方法，FileMgr需要
  ByteBuffer contents() {
    bb.position(0);
    return bb;
  }
  
  /**
   * 获取页大小
   * @return 页大小（字节）
   */
  public int getSize() {
    return bb.capacity();
  }
  
    /**
     * 页释放接口 - 实现DirectByteBuffer的内存回收
     * 清理页内容并标记为已释放，避免长期占用内存
     */
    public void release() {
        if (bb != null && !isReleased) {
            // 1. 清理页内容 - 将所有字节设为0
            bb.clear();
            for (int i = 0; i < bb.capacity(); i++) {
                bb.put(i, (byte) 0);
            }
            
            // 2. 尝试回收DirectByteBuffer内存
            // Java 9+可以使用Cleaner，这里使用反射方式兼容
            try {
                if (bb.isDirect()) {
                    // 使用反射调用cleaner清理DirectByteBuffer
                    java.lang.reflect.Method cleanerMethod = bb.getClass().getMethod("cleaner");
                    cleanerMethod.setAccessible(true);
                    Object cleaner = cleanerMethod.invoke(bb);
                    if (cleaner != null) {
                        java.lang.reflect.Method cleanMethod = cleaner.getClass().getMethod("clean");
                        cleanMethod.invoke(cleaner);
                    }
                }
            } catch (Exception e) {
                // 如果反射失败，使用JVM垃圾回收机制
                System.gc(); // 建议垃圾回收
            }
            
            // 3. 标记页状态为已释放
            isReleased = true;
            bb = null; // 移除引用，帮助GC
        }
    }
    
    /**
     * 检查页是否已释放
     * @return 如果页已释放返回true
     */
    public boolean isReleased() {
        return isReleased;
    }
    
    /**
     * 在访问页内容前检查页状态
     * @throws IllegalStateException 如果页已释放
     */
    private void checkReleased() {
        if (isReleased) {
            throw new IllegalStateException("页已释放，无法访问内容");
        }
    }

  /**
   * 复制页内容到另一个页
   * @param targetPage 目标页
   */
  public void copyTo(Page targetPage) {
    if (targetPage == null) {
      throw new IllegalArgumentException("Target page cannot be null");
    }
    
    // 保存当前位置
    int originalPosition = bb.position();
    int targetOriginalPosition = targetPage.bb.position();
    
    try {
      // 重置到开始位置
      bb.position(0);
      targetPage.bb.position(0);
      
      // 复制整个缓冲区内容
      byte[] data = new byte[bb.capacity()];
      bb.get(data);
      targetPage.bb.put(data);
    } finally {
      // 恢复原始位置
      bb.position(originalPosition);
      targetPage.bb.position(targetOriginalPosition);
    }
  }

  /**
   * 获取页的容量大小
   * @return 页容量（字节）
   */
  public int capacity() {
    return bb.capacity();
  }
  
  /**
   * 从另一个页复制内容到当前页
   * @param sourcePage 源页
   */
  public void copyFrom(Page sourcePage) {
    checkReleased();
    if (sourcePage == null) {
      throw new IllegalArgumentException("Source page cannot be null");
    }
    
    // 保存当前位置
    int originalPosition = bb.position();
    int sourceOriginalPosition = sourcePage.bb.position();
    
    try {
      // 重置到开始位置
      bb.position(0);
      sourcePage.bb.position(0);
      
      // 复制内容
      bb.put(sourcePage.bb);
    } finally {
      // 恢复原始位置
      bb.position(originalPosition);
      sourcePage.bb.position(sourceOriginalPosition);
    }
  }
}
