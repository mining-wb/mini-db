package com.arjunsk.mini_db.server.b_query_engine.common.catalog.table;

import com.arjunsk.mini_db.server.a_frontend.common.exception.TableAlreadyExistsException;
import com.arjunsk.mini_db.server.a_frontend.common.exception.TableNotFoundException;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.HeapRWRecordScan;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 表管理器。提供创建表、在目录中保存元数据，
 * 以及获取先前创建的表的元数据的方法。
 */
public class TableMgr {

  // 表名或字段名可以拥有的最大字符数。
  public static final int MAX_NAME = 16;
  private TablePhysicalLayout tcatRecordValueLayout, fcatRecordValueLayout;

  /**
   * 为数据库系统创建新的目录管理器。如果数据库是新的，
   * 则创建两个目录表。
   *
   * @param isNew 如果数据库是新的则值为true
   * @param tx    启动事务
   */
  public TableMgr(boolean isNew, Transaction tx) {
    TableDefinition tcatTableDefinition = new TableDefinition();
    tcatTableDefinition.addStringField("tblname", MAX_NAME);
    tcatTableDefinition.addIntField("slotsize");
    tcatTableDefinition.addPrimaryKey("tblname"); // 设置主键约束
    tcatRecordValueLayout = new TablePhysicalLayout(tcatTableDefinition);

    TableDefinition fcatTableDefinition = new TableDefinition();
    fcatTableDefinition.addStringField("tblname", MAX_NAME);
    fcatTableDefinition.addStringField("fldname", MAX_NAME);
    fcatTableDefinition.addIntField("type");
    fcatTableDefinition.addIntField("length");
    fcatTableDefinition.addIntField("offset");
    // 为列表设置联合主键
    fcatTableDefinition.addPrimaryKeys(java.util.Arrays.asList("tblname", "fldname"));
    fcatRecordValueLayout = new TablePhysicalLayout(fcatTableDefinition);

    // 统一处理：检查并创建缺失的系统表
    ensureSystemTableExists("minidb_tables", tcatTableDefinition, tx);
    ensureSystemTableExists("minidb_columns", fcatTableDefinition, tx);
  }

  /**
   * 确保系统表存在，如果不存在则创建
   * @param tblname 表名
   * @param sch 表结构
   * @param tx 事务
   */
  private void ensureSystemTableExists(String tblname, TableDefinition sch, Transaction tx) {
    String filename = tblname + ".tbl";
    
    // 如果表文件不存在，则创建
    if (tx.blockCount(filename) == 0) {
      TablePhysicalLayout recordValueLayout = new TablePhysicalLayout(sch);
      
      // 创建数据文件
      com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId blk = tx.append(filename);
      com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.HeapRecordPageImpl page = 
          new com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.HeapRecordPageImpl(tx, blk, recordValueLayout);
      page.format();
      tx.unpin(blk);
      
      System.out.println("已创建系统表: " + tblname);
    }
  }

  /**
   * Create a new table having the specified name and schema.
   *
   * @param tblname the name of the new table
   * @param sch     the table's schema
   * @param tx      the transaction creating the table
   */
  public void createTable(String tblname, TableDefinition sch, Transaction tx) {
    // 检查表是否已存在
    if (tableExists(tblname, tx)) {
      throw new TableAlreadyExistsException(tblname);
    }
    
    TablePhysicalLayout recordValueLayout = new TablePhysicalLayout(sch);

    // 1. 先创建实际的数据文件
    String filename = tblname + ".tbl";
    if (tx.blockCount(filename) == 0) {
      // 创建第一个数据块
      com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId blk = tx.append(filename);
      // 格式化第一个块
      com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.HeapRecordPageImpl page = 
          new com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.HeapRecordPageImpl(tx, blk, recordValueLayout);
      page.format();
      tx.unpin(blk);
      System.out.println("已创建表数据文件: " + filename);
    }

    // 2. 写入元数据到系统表
    HeapRWRecordScan tcat = new HeapRWRecordScan(tx, "minidb_tables", tcatRecordValueLayout);
    tcat.seekToInsertStart();
    tcat.setString("tblname", tblname);
    tcat.setInt("slotsize", recordValueLayout.slotSize());
    tcat.close();

    HeapRWRecordScan fcat = new HeapRWRecordScan(tx, "minidb_columns", fcatRecordValueLayout);
    for (String fldname : sch.fields()) {
      fcat.seekToInsertStart();
      fcat.setString("tblname", tblname);
      fcat.setString("fldname", fldname);
      fcat.setInt("type", sch.type(fldname));
      fcat.setInt("length", sch.length(fldname));
      fcat.setInt("offset", recordValueLayout.offset(fldname));
    }
    fcat.close();
    
    System.out.println("表 '" + tblname + "' 创建成功，包含字段: " + sch.fields());
  }

  /**
   * 检查表是否存在
   *
   * @param tblname 表名
   * @param tx      事务
   * @return 如果表存在返回true，否则返回false
   */
  public boolean tableExists(String tblname, Transaction tx) {
    HeapRWRecordScan tcat = new HeapRWRecordScan(tx, "minidb_tables", tcatRecordValueLayout);
    while (tcat.next()) {
      if (tcat.getString("tblname").equals(tblname)) {
        tcat.close();
        return true;
      }
    }
    tcat.close();
    return false;
  }

  /**
   * 删除指定的表
   *
   * @param tblname 要删除的表名
   * @param tx      事务
   */
  public void dropTable(String tblname, Transaction tx) {
    // 检查表是否存在
    if (!tableExists(tblname, tx)) {
      throw new TableNotFoundException(tblname);
    }

    // 从minidb_tables表中删除表记录
    HeapRWRecordScan tcat = new HeapRWRecordScan(tx, "minidb_tables", tcatRecordValueLayout);
    while (tcat.next()) {
      if (tcat.getString("tblname").equals(tblname)) {
        tcat.delete();
        break;
      }
    }
    tcat.close();

    // 从minidb_columns表中删除所有字段记录
    HeapRWRecordScan fcat = new HeapRWRecordScan(tx, "minidb_columns", fcatRecordValueLayout);
    while (fcat.next()) {
      if (fcat.getString("tblname").equals(tblname)) {
        fcat.delete();
      }
    }
    fcat.close();

    // 删除实际的数据文件
    try {
      java.io.File dataFile = new java.io.File("minidb/" + tblname + ".tbl");
      if (dataFile.exists()) {
        if (dataFile.delete()) {
          System.out.println("数据文件 '" + tblname + ".tbl' 已删除");
        } else {
          System.out.println("警告：无法删除数据文件 '" + tblname + ".tbl'");
        }
      }
    } catch (Exception e) {
      System.out.println("删除数据文件时发生错误: " + e.getMessage());
    }

    System.out.println("表 '" + tblname + "' 的元数据和数据文件已删除");
  }

  /**
   * Retrieve the layout of the specified table from the catalog.
   *
   * @param tblname the name of the table
   * @param tx      the transaction
   * @return the table's stored metadata
   */
  public TablePhysicalLayout getLayout(String tblname, Transaction tx) {
    int size = -1;
    HeapRWRecordScan tcat = new HeapRWRecordScan(tx, "minidb_tables", tcatRecordValueLayout);
    // [tableName1, slotsize1] | [tableName2, slotsize2] | [tableName3, slotsize3]
    while (tcat.next()) {
      if (tcat.getString("tblname").equals(tblname)) {
        size = tcat.getInt("slotsize");
        break;
      }
    }
    tcat.close();

    TableDefinition sch = new TableDefinition();
    Map<String, Integer> offsets = new HashMap<String, Integer>();
    HeapRWRecordScan fcat = new HeapRWRecordScan(tx, "minidb_columns", fcatRecordValueLayout);
    // [tableName1, A, int, 4, offset] | [tableName1, B, varchar, 9, offset] | [tableName3, fldname, type, length offset]
    while (fcat.next()) {
      if (fcat.getString("tblname").equals(tblname)) {
        String fldname = fcat.getString("fldname");
        int fldtype = fcat.getInt("type");
        int fldlen = fcat.getInt("length");
        int offset = fcat.getInt("offset");
        offsets.put(fldname, offset);
        sch.addField(fldname, fldtype, fldlen);
      }
    }
    fcat.close();
    
    return new TablePhysicalLayout(sch, offsets, size);
  }

  /**
   * 向现有表添加新列
   *
   * @param tblname     表名
   * @param columnName  新列名
   * @param columnType  新列类型 ("int" 或 "varchar")
   * @param columnLength 新列长度（仅对varchar有效）
   * @param tx          事务
   */
  public int addColumn(String tblname, String columnName, String columnType, int columnLength, Transaction tx) {
    // 检查表是否存在
    if (!tableExists(tblname, tx)) {
      throw new RuntimeException("表 '" + tblname + "' 不存在");
    }

    // 检查列是否已存在
    if (columnExists(tblname, columnName, tx)) {
      throw new RuntimeException("列 '" + columnName + "' 在表 '" + tblname + "' 中已存在");
    }

    // 获取当前表的布局
    TablePhysicalLayout currentLayout = getLayout(tblname, tx);
    
    // 计算新列的偏移量
    int newOffset = currentLayout.slotSize();
    
    // 确定列类型和长度
    int type;
    int length;
    if ("int".equalsIgnoreCase(columnType)) {
      type = 4; // 假设4表示int类型
      length = 4;
    } else if ("varchar".equalsIgnoreCase(columnType)) {
      type = 12; // 假设12表示varchar类型
      length = columnLength;
    } else {
      throw new RuntimeException("不支持的列类型: " + columnType);
    }

    // 在minidb_columns表中添加新列记录
    HeapRWRecordScan fcat = new HeapRWRecordScan(tx, "minidb_columns", fcatRecordValueLayout);
    fcat.seekToInsertStart();
    fcat.setString("tblname", tblname);
    fcat.setString("fldname", columnName);
    fcat.setInt("type", type);
    fcat.setInt("length", length);
    fcat.setInt("offset", newOffset);
    fcat.close();

    // 更新表的slot size
    int newSlotSize = newOffset + length;
    HeapRWRecordScan tcat = new HeapRWRecordScan(tx, "minidb_tables", tcatRecordValueLayout);
    while (tcat.next()) {
      if (tcat.getString("tblname").equals(tblname)) {
        tcat.setInt("slotsize", newSlotSize);
        break;
      }
    }
    tcat.close();

    // 重要：处理现有数据 - 将旧格式的记录转换为新格式
    // 实现数据迁移：备份现有数据，然后重新插入到新格式中
    return migrateExistingData(tblname, currentLayout, tx);
  }

  /**
   * 从现有表删除列
   *
   * @param tblname    表名
   * @param columnName 要删除的列名
   * @param tx         事务
   */
  public int dropColumn(String tblname, String columnName, Transaction tx) {
    // 检查表是否存在
    if (!tableExists(tblname, tx)) {
      throw new RuntimeException("表 '" + tblname + "' 不存在");
    }

    // 检查列是否存在
    if (!columnExists(tblname, columnName, tx)) {
      throw new RuntimeException("列 '" + columnName + "' 在表 '" + tblname + "' 中不存在");
    }

    // 检查是否为主键列（简化实现，这里暂时跳过主键检查）
    // TODO: 添加主键检查逻辑

    // 获取当前表的布局（删除列之前）
    TablePhysicalLayout currentLayout = getLayout(tblname, tx);
    
    // 重要：数据迁移（包含元数据删除和布局重新计算）
    int result = migrateDataForDropColumn(tblname, currentLayout, columnName, tx);

    System.out.println("列 '" + columnName + "' 已从表 '" + tblname + "' 中删除");
    return result;
  }

  /**
   * 重新计算表的布局和slot size
   * 使用TablePhysicalLayout的标准计算方法确保正确性
   */
  private void recalculateTableLayout(String tblname, Transaction tx) {
    // 重新构建表定义
    TableDefinition sch = new TableDefinition();
    Map<String, Integer> offsets = new HashMap<>();
    
    // 获取所有剩余的列信息
    HeapRWRecordScan fcat = new HeapRWRecordScan(tx, "minidb_columns", fcatRecordValueLayout);
    while (fcat.next()) {
      if (fcat.getString("tblname").equals(tblname)) {
        String fldname = fcat.getString("fldname");
        int fldtype = fcat.getInt("type");
        int fldlen = fcat.getInt("length");
        sch.addField(fldname, fldtype, fldlen);
      }
    }
    fcat.close();

    // 使用TablePhysicalLayout重新计算正确的布局
    TablePhysicalLayout newLayout = new TablePhysicalLayout(sch);
    
    // 更新每列的偏移量
    fcat = new HeapRWRecordScan(tx, "minidb_columns", fcatRecordValueLayout);
    while (fcat.next()) {
      if (fcat.getString("tblname").equals(tblname)) {
        String fldname = fcat.getString("fldname");
        int newOffset = newLayout.offset(fldname);
        fcat.setInt("offset", newOffset);
      }
    }
    fcat.close();

    // 更新表的slot size为正确计算的值
    HeapRWRecordScan tcat = new HeapRWRecordScan(tx, "minidb_tables", tcatRecordValueLayout);
    while (tcat.next()) {
      if (tcat.getString("tblname").equals(tblname)) {
        tcat.setInt("slotsize", newLayout.slotSize());
        System.out.println("更新表槽大小: " + newLayout.slotSize());
        break;
      }
    }
    tcat.close();
  }

  /**
   * 为DROP COLUMN操作迁移数据，移除被删除的列
   * 采用与ADD COLUMN相同的可靠数据迁移策略
   *
   * @param tblname      表名
   * @param oldLayout    删除列之前的表布局
   * @param droppedColumn 被删除的列名
   * @param tx           事务
   */
  private int migrateDataForDropColumn(String tblname, TablePhysicalLayout oldLayout, String droppedColumn, Transaction tx) {
    try {
      System.out.println("开始数据迁移：移除列 '" + droppedColumn + "' 的数据...");
      
      // 1. 备份现有数据（排除要删除的列）
      List<Map<String, Object>> backupData = new ArrayList<>();
      HeapRWRecordScan oldScan = new HeapRWRecordScan(tx, tblname, oldLayout);
      
      while (oldScan.next()) {
        Map<String, Object> record = new HashMap<>();
        for (String fieldName : oldLayout.schema().fields()) {
          if (!fieldName.equals(droppedColumn)) {
            // 使用与ADD COLUMN相同的类型判断逻辑
            if (oldLayout.schema().type(fieldName) == 4) { // INTEGER
              record.put(fieldName, oldScan.getInt(fieldName));
            } else { // VARCHAR
              record.put(fieldName, oldScan.getString(fieldName));
            }
          }
        }
        backupData.add(record);
      }
      oldScan.close();
      
      System.out.println("备份了 " + backupData.size() + " 条记录（排除列 '" + droppedColumn + "'）");
      
      // 2. 清空表（删除所有数据）
      if (!backupData.isEmpty()) {
        System.out.println("清空表以准备数据迁移...");
        HeapRWRecordScan clearScan = new HeapRWRecordScan(tx, tblname, oldLayout);
        while (clearScan.next()) {
          clearScan.delete();
        }
        clearScan.close();
      }
      
      // 3. 删除列元数据并重新计算布局
      deleteColumnMetadata(tblname, droppedColumn, tx);
      recalculateTableLayout(tblname, tx);
      
      // 4. 使用新布局重新插入数据
      if (!backupData.isEmpty()) {
        System.out.println("使用新布局重新插入数据...");
        TablePhysicalLayout newLayout = getLayout(tblname, tx);
        HeapRWRecordScan newScan = new HeapRWRecordScan(tx, tblname, newLayout);
        
        for (Map<String, Object> record : backupData) {
          newScan.seekToInsertStart();
          
          // 调试信息：显示正在插入的数据
          System.out.println("插入记录: " + record);
          
          for (String fieldName : newLayout.schema().fields()) {
            if (record.containsKey(fieldName)) {
              Object value = record.get(fieldName);
              System.out.println("设置字段 '" + fieldName + "' = " + value + " (类型: " + newLayout.schema().type(fieldName) + ")");
              
              // 使用与ADD COLUMN相同的类型判断和设置逻辑
              if (newLayout.schema().type(fieldName) == 4) { // INTEGER
                newScan.setInt(fieldName, (Integer) value);
              } else { // VARCHAR
                newScan.setString(fieldName, (String) value);
              }
            } else {
              System.out.println("警告：字段 '" + fieldName + "' 在备份数据中不存在");
            }
          }
        }
        newScan.close();
        System.out.println("数据迁移完成，重新插入了 " + backupData.size() + " 条记录");
        
        // 强制刷新缓冲区，确保数据写入磁盘
        // 注意：这里简化处理，依赖事务提交时的自动刷新
        
        return backupData.size();
      }
      
      return 0;
      
    } catch (Exception e) {
      System.err.println("DROP COLUMN数据迁移失败: " + e.getMessage());
      e.printStackTrace();
      throw new RuntimeException("DROP COLUMN数据迁移失败", e);
    }
  }
  
  /**
   * 删除列元数据（从migrateDataForDropColumn中分离出来）
   */
  private void deleteColumnMetadata(String tblname, String columnName, Transaction tx) {
    // 从minidb_columns表中删除列记录
    HeapRWRecordScan fcat = new HeapRWRecordScan(tx, "minidb_columns", fcatRecordValueLayout);
    while (fcat.next()) {
      if (fcat.getString("tblname").equals(tblname) && 
          fcat.getString("fldname").equals(columnName)) {
        fcat.delete();
        break;
      }
    }
    fcat.close();
  }

  /**
   * 检查列是否存在
   *
   * @param tblname    表名
   * @param columnName 列名
   * @param tx         事务
   * @return 如果列存在返回true，否则返回false
   */
  private boolean columnExists(String tblname, String columnName, Transaction tx) {
    HeapRWRecordScan fcat = new HeapRWRecordScan(tx, "minidb_columns", fcatRecordValueLayout);
    while (fcat.next()) {
      if (fcat.getString("tblname").equals(tblname) && 
          fcat.getString("fldname").equals(columnName)) {
        fcat.close();
        return true;
      }
    }
    fcat.close();
    return false;
  }

  /**
   * 迁移现有数据以适应新的表结构
   * 这是一个简化的实现：备份现有数据，清空表，然后重新插入
   *
   * @param tblname 表名
   * @param oldLayout 旧的表布局
   * @param tx 事务
   */
  private int migrateExistingData(String tblname, TablePhysicalLayout oldLayout, Transaction tx) {
    try {
      System.out.println("开始数据迁移：备份现有数据...");
      
      // 1. 备份现有数据
      java.util.List<java.util.Map<String, Object>> backupData = new java.util.ArrayList<>();
      HeapRWRecordScan oldScan = new HeapRWRecordScan(tx, tblname, oldLayout);
      
      while (oldScan.next()) {
        java.util.Map<String, Object> record = new java.util.HashMap<>();
        for (String fieldName : oldLayout.schema().fields()) {
          if (oldLayout.schema().type(fieldName) == 4) { // INTEGER
            record.put(fieldName, oldScan.getInt(fieldName));
          } else { // VARCHAR
            record.put(fieldName, oldScan.getString(fieldName));
          }
        }
        backupData.add(record);
      }
      oldScan.close();
      
      System.out.println("备份了 " + backupData.size() + " 条记录");
      
      // 2. 清空表（删除所有数据）
      if (!backupData.isEmpty()) {
        System.out.println("清空表以准备数据迁移...");
        HeapRWRecordScan clearScan = new HeapRWRecordScan(tx, tblname, oldLayout);
        while (clearScan.next()) {
          clearScan.delete();
        }
        clearScan.close();
      }
      
      // 3. 使用新布局重新插入数据
      if (!backupData.isEmpty()) {
        System.out.println("使用新布局重新插入数据...");
        TablePhysicalLayout newLayout = getLayout(tblname, tx);
        HeapRWRecordScan newScan = new HeapRWRecordScan(tx, tblname, newLayout);
        
        for (java.util.Map<String, Object> record : backupData) {
          newScan.seekToInsertStart();
          for (String fieldName : newLayout.schema().fields()) {
            if (record.containsKey(fieldName)) {
              if (newLayout.schema().type(fieldName) == 4) { // INTEGER
                newScan.setInt(fieldName, (Integer) record.get(fieldName));
              } else { // VARCHAR
                newScan.setString(fieldName, (String) record.get(fieldName));
              }
            }
            // 新添加的列会自动使用默认值（0 或 ""）
          }
        }
        newScan.close();
        System.out.println("数据迁移完成，重新插入了 " + backupData.size() + " 条记录");
        return backupData.size();
      }
      
    } catch (Exception e) {
      System.err.println("数据迁移失败: " + e.getMessage());
      e.printStackTrace();
      throw new RuntimeException("数据迁移失败", e);
    }
      return 0;
  }

}