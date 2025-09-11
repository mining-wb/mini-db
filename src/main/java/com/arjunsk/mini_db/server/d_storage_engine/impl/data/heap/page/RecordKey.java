package com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

/**
 * 文件中记录的标识符。RID由文件中的块号和该块中记录的位置组成。
 */
@Getter
@EqualsAndHashCode
@ToString
@AllArgsConstructor
public class RecordKey implements Serializable {

  private static final long serialVersionUID = 1L;


  private int blockNumber;
  private int slotNumber;
}
