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
 * 表管理器 - 数据库表生命周期管理的核心组件
 * 
 * 这个类是数据库系统中表管理的核心，负责表的完整生命周期管理，包括创建、删除、
 * 结构修改等操作。它维护着数据库的表目录信息，确保元数据的一致性和完整性。
 * 
 * 主要职责：
 * - 表的创建和删除操作
 * - 表结构的动态修改（ADD/DROP COLUMN）
 * - 系统表的维护和管理
 * - 表元数据的存储和检索
 * - 数据迁移和布局重计算
 * 
 * 系统表管理：
 * - minidb_tables: 存储表的基本信息（表名、槽大小等）
 * - minidb_columns: 存储表的字段详细信息（字段名、类型、长度、偏移量等）
 * 
 * 设计特点：
 * - 事务性操作：所有表操作都在事务控制下进行
 * - 完整性保证：确保元数据和实际数据的一致性
 * - 容错性：提供完善的错误处理和回滚机制
 * - 扩展性：支持表结构的动态修改
 */
public class TableMgr {

  /** 表名或字段名的最大字符长度限制，用于控制标识符长度 */
  public static final int MAX_NAME = 16;
  
  /** 表目录(minidb_tables)的物理布局，用于存储表的基本信息 */
  private TablePhysicalLayout tcatRecordValueLayout;
  
  /** 字段目录(minidb_columns)的物理布局，用于存储表字段的详细信息 */
  private TablePhysicalLayout fcatRecordValueLayout;

  /**
   * 构造表管理器并初始化系统表
   * 
   * 这是表管理器的核心构造函数，负责初始化数据库的表目录系统。它会：
   * 1. 定义系统表的结构（minidb_tables 和 minidb_columns）
   * 2. 创建系统表的物理布局
   * 3. 确保系统表在磁盘上存在
   * 
   * 系统表结构设计：
   * 
   * minidb_tables（表目录）：
   * - tblname (VARCHAR(16)): 表名，主键
   * - slotsize (INTEGER): 记录槽大小，用于存储空间管理
   * 
   * minidb_columns（字段目录）：
   * - tblname (VARCHAR(16)): 表名
   * - fldname (VARCHAR(16)): 字段名
   * - type (INTEGER): 字段数据类型（来自java.sql.Types）
   * - length (INTEGER): 字段长度（仅对VARCHAR有意义）
   * - offset (INTEGER): 字段在记录中的物理偏移量
   * - 联合主键：(tblname, fldname)
   * 
   * 初始化策略：
   * - 使用ensureSystemTableExists()确保系统表存在
   * - 支持数据库的增量初始化（不会覆盖现有数据）
   * - 提供完整的错误处理和日志记录
   * 
   * @param isNew 是否为新建数据库（当前参数保留兼容性，实际使用表文件存在性判断）
   * @param tx 系统初始化事务，用于创建和访问系统表
   */
  public TableMgr(boolean isNew, Transaction tx) {
    // 定义表目录(minidb_tables)的结构
    TableDefinition tcatTableDefinition = new TableDefinition();
    tcatTableDefinition.addStringField("tblname", MAX_NAME);  // 表名字段
    tcatTableDefinition.addIntField("slotsize");              // 记录槽大小字段
    tcatTableDefinition.addPrimaryKey("tblname");             // 表名作为主键，确保唯一性
    tcatRecordValueLayout = new TablePhysicalLayout(tcatTableDefinition);

    // 定义字段目录(minidb_columns)的结构
    TableDefinition fcatTableDefinition = new TableDefinition();
    fcatTableDefinition.addStringField("tblname", MAX_NAME);  // 所属表名
    fcatTableDefinition.addStringField("fldname", MAX_NAME);  // 字段名
    fcatTableDefinition.addIntField("type");                  // 字段数据类型
    fcatTableDefinition.addIntField("length");                // 字段长度
    fcatTableDefinition.addIntField("offset");                // 字段偏移量
    // 设置联合主键(tblname, fldname)，确保同一表中字段名唯一
    fcatTableDefinition.addPrimaryKeys(java.util.Arrays.asList("tblname", "fldname"));
    fcatRecordValueLayout = new TablePhysicalLayout(fcatTableDefinition);

    // 确保系统表在磁盘上存在，支持增量初始化
    ensureSystemTableExists("minidb_tables", tcatTableDefinition, tx);
    ensureSystemTableExists("minidb_columns", fcatTableDefinition, tx);
  }

  /**
   * 确保指定的系统表在磁盘上存在
   * 
   * 这是一个私有辅助方法，用于确保关键的系统表（minidb_tables、minidb_columns）
   * 在数据库初始化时正确创建。它采用惰性创建策略，只有当表文件不存在时才创建。
   * 
   * 创建过程：
   * 1. 检查表文件是否存在（通过块数量判断）
   * 2. 如果不存在，创建表的物理布局
   * 3. 分配第一个数据块并格式化
   * 4. 释放块的内存引用
   * 
   * 设计特点：
   * - 幂等性：多次调用不会产生副作用
   * - 原子性：在事务控制下执行，确保一致性
   * - 容错性：创建失败会通过事务机制回滚
   * 
   * @param tblname 系统表名（如"minidb_tables"、"minidb_columns"）
   * @param sch 系统表的结构定义
   * @param tx 用于创建表的事务上下文
   */
  private void ensureSystemTableExists(String tblname, TableDefinition sch, Transaction tx) {
    String filename = tblname + ".tbl";
    
    // 通过检查文件的块数量来判断表是否已存在
    // blockCount() 返回0表示文件不存在或为空
    if (tx.blockCount(filename) == 0) {
      // 创建表的物理布局，用于后续的页面格式化
      TablePhysicalLayout recordValueLayout = new TablePhysicalLayout(sch);
      
      // 为表分配第一个数据块
      com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId blk = tx.append(filename);
      
      // 创建堆记录页面实现，并格式化为空页面
      com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.HeapRecordPageImpl page = 
          new com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.HeapRecordPageImpl(tx, blk, recordValueLayout);
      page.format();  // 初始化页面结构，清空所有记录槽
      
      // 释放页面的内存引用，允许缓冲区管理器回收
      tx.unpin(blk);
      
      System.out.println("已创建系统表: " + tblname);
    }
  }

  /**
   * 创建新的数据库表
   * 
   * 这是表管理器的核心功能之一，负责创建新表的完整流程。该方法执行以下步骤：
   * 1. 验证表名的唯一性
   * 2. 创建表的物理存储文件
   * 3. 在系统表中记录表的元数据
   * 4. 在系统表中记录表的字段信息
   * 
   * 创建流程详解：
   * 
   * 阶段1：预检查
   * - 检查表是否已存在，避免重复创建
   * - 计算表的物理布局，包括字段偏移量和记录大小
   * 
   * 阶段2：物理文件创建
   * - 创建以表名命名的.tbl文件
   * - 分配并格式化第一个数据块
   * - 初始化空的记录页面结构
   * 
   * 阶段3：元数据记录
   * - 在minidb_tables中记录表的基本信息（表名、槽大小）
   * - 在minidb_columns中记录每个字段的详细信息
   * 
   * 事务性保证：
   * - 所有操作都在同一事务中进行
   * - 任何步骤失败都会导致整个操作回滚
   * - 确保数据文件和元数据的一致性
   * 
   * @param tblname 要创建的表名，必须在数据库中唯一
   * @param sch 表的结构定义，包含字段信息和约束
   * @param tx 执行创建操作的事务上下文
   * @throws TableAlreadyExistsException 如果指定名称的表已存在
   */
  public void createTable(String tblname, TableDefinition sch, Transaction tx) {
    // 阶段1：预检查 - 验证表名唯一性
    if (tableExists(tblname, tx)) {
      throw new TableAlreadyExistsException(tblname);
    }
    
    // 计算表的物理布局（字段偏移量、记录大小等）
    TablePhysicalLayout recordValueLayout = new TablePhysicalLayout(sch);

    // 阶段2：创建物理存储文件
    String filename = tblname + ".tbl";
    if (tx.blockCount(filename) == 0) {
      // 为新表分配第一个数据块
      com.arjunsk.mini_db.server.d_storage_engine.common.file.BlockId blk = tx.append(filename);
      
      // 创建并格式化第一个数据页面
      com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.HeapRecordPageImpl page = 
          new com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.page.HeapRecordPageImpl(tx, blk, recordValueLayout);
      page.format();  // 初始化页面，标记所有记录槽为未使用
      tx.unpin(blk);  // 释放页面引用，允许缓冲区管理
      
      System.out.println("已创建表数据文件: " + filename);
    }

    // 阶段3：记录表的元数据信息
    // 3.1 在表目录中记录表的基本信息
    HeapRWRecordScan tcat = new HeapRWRecordScan(tx, "minidb_tables", tcatRecordValueLayout);
    tcat.seekToInsertStart();
    tcat.setString("tblname", tblname);                        // 表名
    tcat.setInt("slotsize", recordValueLayout.slotSize());     // 记录槽大小
    tcat.close();

    // 3.2 在字段目录中记录每个字段的详细信息
    HeapRWRecordScan fcat = new HeapRWRecordScan(tx, "minidb_columns", fcatRecordValueLayout);
    for (String fldname : sch.fields()) {
      fcat.seekToInsertStart();
      fcat.setString("tblname", tblname);                      // 所属表名
      fcat.setString("fldname", fldname);                      // 字段名
      fcat.setInt("type", sch.type(fldname));                  // 字段数据类型
      fcat.setInt("length", sch.length(fldname));              // 字段长度
      fcat.setInt("offset", recordValueLayout.offset(fldname)); // 字段在记录中的偏移量
    }
    fcat.close();
    
    System.out.println("表 '" + tblname + "' 创建成功，包含字段: " + sch.fields());
  }

  /**
   * 检查指定表是否存在于数据库中
   * 
   * 这是一个基础的查询方法，通过扫描系统表minidb_tables来判断指定的表是否存在。
   * 该方法被广泛用于各种表操作的前置检查，确保操作的合法性。
   * 
   * 查询机制：
   * - 顺序扫描minidb_tables系统表
   * - 比较表名字段，使用精确匹配
   * - 一旦找到匹配项立即返回，提高效率
   * 
   * 性能考虑：
   * - 对于小型数据库，全表扫描是可接受的
   * - 未来可考虑在表名上建立索引以提高查询性能
   * - 系统表通常较小，扫描开销相对较低
   * 
   * 使用场景：
   * - CREATE TABLE前的重复性检查
   * - DROP TABLE前的存在性验证
   * - SQL解析器验证表引用的合法性
   * - DDL操作的前置条件检查
   * 
   * @param tblname 要检查的表名
   * @param tx 执行查询的事务上下文
   * @return 如果表存在返回true，否则返回false
   */
  public boolean tableExists(String tblname, Transaction tx) {
    HeapRWRecordScan tcat = new HeapRWRecordScan(tx, "minidb_tables", tcatRecordValueLayout);
    try {
      // 顺序扫描表目录，查找匹配的表名
      while (tcat.next()) {
        if (tcat.getString("tblname").equals(tblname)) {
          return true;  // 找到匹配的表，立即返回
        }
      }
      return false;  // 扫描完毕未找到，表不存在
    } finally {
      // 确保扫描器资源被正确释放
      tcat.close();
    }
  }

  /**
   * 删除指定的数据库表
   * 
   * 这是一个复杂的DDL操作，需要完成表的完整清理工作。删除过程包括：
   * 1. 验证表的存在性
   * 2. 清理系统表中的元数据
   * 3. 删除物理数据文件
   * 
   * 删除流程详解：
   * 
   * 阶段1：预检查
   * - 验证表是否存在，避免删除不存在的表
   * - 为后续操作提供错误处理基础
   * 
   * 阶段2：元数据清理
   * - 从minidb_tables中删除表的基本信息记录
   * - 从minidb_columns中删除表的所有字段信息记录
   * - 确保系统表的一致性
   * 
   * 阶段3：物理文件清理
   * - 删除表的.tbl数据文件
   * - 处理文件系统层面的清理
   * - 提供详细的操作反馈
   * 
   * 事务性考虑：
   * - 元数据删除操作在事务控制下进行
   * - 如果事务回滚，元数据修改会被撤销
   * - 物理文件删除是不可回滚的操作（需要注意）
   * 
   * 错误处理：
   * - 表不存在时抛出专门的异常
   * - 文件删除失败时记录警告但不中断操作
   * - 提供详细的操作日志
   * 
   * @param tblname 要删除的表名
   * @param tx 执行删除操作的事务上下文
   * @throws TableNotFoundException 如果指定的表不存在
   */
  public void dropTable(String tblname, Transaction tx) {
    // 阶段1：预检查 - 验证表的存在性
    if (!tableExists(tblname, tx)) {
      throw new TableNotFoundException(tblname);
    }

    // 阶段2：清理系统表中的元数据
    // 2.1 从表目录中删除表的基本信息
    HeapRWRecordScan tcat = new HeapRWRecordScan(tx, "minidb_tables", tcatRecordValueLayout);
    try {
      while (tcat.next()) {
        if (tcat.getString("tblname").equals(tblname)) {
          tcat.delete();  // 删除匹配的表记录
          break;          // 表名唯一，找到后即可退出
        }
      }
    } finally {
      tcat.close();
    }

    // 2.2 从字段目录中删除表的所有字段信息
    HeapRWRecordScan fcat = new HeapRWRecordScan(tx, "minidb_columns", fcatRecordValueLayout);
    try {
      while (fcat.next()) {
        if (fcat.getString("tblname").equals(tblname)) {
          fcat.delete();  // 删除属于该表的字段记录
          // 注意：不能break，因为一个表可能有多个字段记录
        }
      }
    } finally {
      fcat.close();
    }

    // 阶段3：删除物理数据文件
    // 注意：这个操作不在事务控制范围内，是不可回滚的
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
      // 文件删除失败不应该中断整个删除操作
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
          
          for (String fieldName : newLayout.schema().fields()) {
            if (record.containsKey(fieldName)) {
              Object value = record.get(fieldName);
              
              // 使用与ADD COLUMN相同的类型判断和设置逻辑
              if (newLayout.schema().type(fieldName) == 4) { // INTEGER
                newScan.setInt(fieldName, (Integer) value);
              } else { // VARCHAR
                newScan.setString(fieldName, (String) value);
              }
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