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

  // 用于创建数据缓冲区
  public Page(int blocksize) {
    bb = ByteBuffer.allocateDirect(blocksize);
  }

  public static int maxBytesRequiredForString(int strlen) {
    float bytesPerChar = CHARSET.newEncoder().maxBytesPerChar();
    return Integer.BYTES + (strlen * (int) bytesPerChar);
  }

  public int getInt(int offset) {
    return bb.getInt(offset);
  }

  public void setInt(int offset, int n) {
    bb.putInt(offset, n);
  }

  public byte[] getBytes(int offset) {
    bb.position(offset);
    int length = bb.getInt();
    byte[] b = new byte[length];
    bb.get(b);
    return b;
  }

  public void setBytes(int offset, byte[] b) {
    bb.position(offset);
    bb.putInt(b.length);
    bb.put(b);
  }

  public String getString(int offset) {
    byte[] b = getBytes(offset);
    return new String(b, CHARSET);
  }

  public void setString(int offset, String s) {
    byte[] b = s.getBytes(CHARSET);
    setBytes(offset, b);
  }

  // 包私有方法，FileMgr需要
  ByteBuffer contents() {
    bb.position(0);
    return bb;
  }
}
