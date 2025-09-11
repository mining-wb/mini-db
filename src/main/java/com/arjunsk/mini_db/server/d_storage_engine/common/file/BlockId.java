package com.arjunsk.mini_db.server.d_storage_engine.common.file;


import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

/**
 * BlockId用作数据库文件中块的标识符。
 */
@Getter
@EqualsAndHashCode
@ToString
@AllArgsConstructor
public class BlockId {

  private final String fileName;
  private final int blockNumber;
}
