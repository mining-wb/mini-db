package com.arjunsk.mini_db.server.b_query_engine.common.catalog.table;


import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;

import java.util.HashMap;
import java.util.Map;

import static java.sql.Types.INTEGER;

/**
 * 表的物理存储布局管理器
 * 
 * 这个类负责管理表在物理存储层面的数据布局，将逻辑的表结构定义
 * 转换为具体的物理存储格式。它是连接逻辑表定义和物理存储的桥梁。
 * 
 * 核心职责：
 * - 计算每个字段在记录中的物理偏移量
 * - 管理记录的总大小（槽大小）
 * - 提供字段访问的物理地址映射
 * - 支持不同数据类型的存储空间计算
 * 
 * 物理布局设计：
 * [使用标志 4字节][字段1][字段2]...[字段N]
 * - 前4字节：记录使用标志（0=未使用，1=使用中）
 * - 后续字节：按字段定义顺序存储实际数据
 * - INTEGER字段：固定4字节
 * - VARCHAR字段：长度信息(4字节) + 实际字符串内容
 */
public class TablePhysicalLayout {
    /** 表的逻辑结构定义，包含字段信息和约束 */
    private TableDefinition tableDefinition;
    /** 字段名到物理偏移量的映射表 */
    private Map<String, Integer> offsets;
    /** 记录槽的总大小（字节数） */
    private int slotsize;

    /**
     * 从表定义创建物理布局（用于新建表）
     * 
     * 这是主要的构造函数，用于新建表时计算物理布局。它会：
     * 1. 为记录使用标志预留4字节空间
     * 2. 按字段定义顺序计算每个字段的偏移量
     * 3. 累计计算记录的总大小
     * 
     * 偏移量计算规则：
     * - 起始位置：4字节（记录使用标志）
     * - INTEGER字段：当前位置，占用4字节
     * - VARCHAR字段：当前位置，占用(长度+4)字节
     * - 字段按定义顺序连续排列，无内存对齐
     * 
     * 使用场景：
     * - CREATE TABLE语句执行时
     * - 表结构修改（ADD/DROP COLUMN）后的重新计算
     * - 临时表或视图的物理布局创建
     * 
     * @param tableDefinition 表的逻辑结构定义
     */
    public TablePhysicalLayout(TableDefinition tableDefinition) {
        this.tableDefinition = tableDefinition;
        offsets = new HashMap<>();
        
        // 起始位置：为记录使用标志预留4字节空间
        int pos = Integer.BYTES; // 4字节用于标识记录是否使用中
        
        // 按字段定义顺序计算每个字段的物理偏移量
        // 布局示例：[使用标志4字节][字段A][字段B][字段C]...
        for (String fldname : tableDefinition.fields()) {
            // 记录当前字段的起始偏移量
            offsets.put(fldname, pos);
            // 移动位置指针，为下一个字段腾出空间
            pos += lengthInBytes(fldname);
        }
        
        // 记录槽的总大小 = 使用标志 + 所有字段的存储空间
        slotsize = pos;
    }

    /**
     * 从已有元数据创建物理布局（用于加载现有表）
     * 
     * 这个构造函数用于从系统表中加载已存在的表的物理布局信息。
     * 与第一个构造函数不同，这里使用的是已经计算好的元数据，
     * 主要用于表的加载和恢复场景。
     * 
     * 数据来源：
     * - tableDefinition：从minidb_columns表重构的逻辑结构
     * - offsets：从minidb_columns表的offset字段加载
     * - slotsize：从minidb_tables表的slotsize字段加载
     * 
     * 使用场景：
     * - 数据库启动时加载现有表结构
     * - 查询执行时获取表的物理布局
     * - 索引操作时需要访问表的布局信息
     * - 数据迁移时的布局兼容性检查
     * 
     * 重要假设：
     * - 传入的元数据必须是一致和有效的
     * - offsets映射必须包含tableDefinition中所有字段
     * - slotsize必须与实际的字段布局匹配
     * 
     * @param tableDefinition 表的逻辑结构定义
     * @param offsets 字段名到偏移量的映射（从系统表加载）
     * @param slotsize 记录槽的总大小（从系统表加载）
     */
    public TablePhysicalLayout(TableDefinition tableDefinition, Map<String, Integer> offsets, int slotsize) {
        this.tableDefinition = tableDefinition;
        this.offsets = offsets;
        this.slotsize = slotsize;
    }

    /**
     * 获取表的逻辑结构定义
     * 
     * 返回与此物理布局关联的表的逻辑结构定义，包含字段信息、约束等。
     * 这个方法提供了从物理布局回溯到逻辑定义的途径。
     * 
     * 使用场景：
     * - 查询执行器需要字段类型信息进行数据转换
     * - 约束检查器需要获取主键和唯一键信息
     * - 索引管理器需要字段类型创建合适的索引结构
     * - DDL操作需要验证字段的存在性和类型
     * 
     * @return 表的逻辑结构定义对象
     */
    public TableDefinition schema() {
        return tableDefinition;
    }

    /**
     * 获取指定字段在记录中的物理偏移量
     * 
     * 这是物理布局的核心方法，返回字段数据在记录中的起始字节位置。
     * 偏移量用于直接定位字段数据，是存储引擎进行数据读写的基础。
     * 
     * 偏移量含义：
     * - 相对于记录起始位置的字节偏移量
     * - 包含了前面所有字段和使用标志的空间
     * - 可以直接用于内存或磁盘页面的数据访问
     * 
     * 使用场景：
     * - 存储引擎读写特定字段的数据
     * - 记录扫描器定位字段位置
     * - 索引构建时提取字段值
     * - 数据比较和排序操作
     * 
     * 错误处理：
     * - 如果字段不存在，抛出详细的运行时异常
     * - 异常信息包含可用字段列表，便于调试
     * 
     * @param fldname 要查询的字段名
     * @return 字段在记录中的字节偏移量（从记录开始位置计算）
     * @throws RuntimeException 如果指定的字段在布局中不存在
     */
    public int offset(String fldname) {
        Integer offset = offsets.get(fldname);
        if (offset == null) {
            throw new RuntimeException("字段 '" + fldname + "' 在表布局中不存在。可用字段: " + offsets.keySet());
        }
        return offset;
    }

    /**
     * 获取记录槽的总大小
     * 
     * 返回单个记录在物理存储中占用的总字节数，包括：
     * - 记录使用标志：4字节
     * - 所有字段的存储空间：根据字段类型和长度计算
     * 
     * 槽大小的重要性：
     * - 决定每个数据页能容纳多少条记录
     * - 影响存储空间的分配和管理
     * - 用于计算记录在页面中的位置
     * - 影响缓存和I/O性能
     * 
     * 计算公式：
     * slotSize = 4 + sum(每个字段的物理存储大小)
     * - INTEGER字段：4字节
     * - VARCHAR(n)字段：4字节(长度) + n字节(内容)
     * 
     * 使用场景：
     * - 存储引擎分配记录空间
     * - 页面管理器计算容量
     * - 性能优化时的存储空间估算
     * - 数据迁移时的空间规划
     * 
     * @return 记录槽的总字节数
     */
    public int slotSize() {
        return slotsize;
    }

    /**
     * 计算指定字段在物理存储中占用的字节数
     * 
     * 这是一个私有辅助方法，用于计算不同类型字段的实际存储空间需求。
     * 不同数据类型有不同的存储策略和空间要求。
     * 
     * 存储空间计算规则：
     * - INTEGER类型：固定4字节（Java int类型）
     * - VARCHAR类型：4字节（存储实际长度）+ 字段定义的最大长度
     * 
     * VARCHAR存储格式：
     * [实际长度4字节][字符串内容最大n字节]
     * - 前4字节存储实际字符串长度
     * - 后续字节存储字符串内容（UTF-8编码）
     * - 总是分配最大长度的空间，保证记录大小固定
     * 
     * 设计考虑：
     * - 固定长度记录便于随机访问和空间管理
     * - VARCHAR使用最大长度分配避免记录大小变化
     * - 委托给Page类处理字符串长度计算的复杂性
     * 
     * @param fldname 要计算存储空间的字段名
     * @return 该字段在物理存储中占用的字节数
     */
    private int lengthInBytes(String fldname) {
        int fldtype = tableDefinition.type(fldname);
        if (fldtype == INTEGER)
            // INTEGER类型固定占用4字节
            return Integer.BYTES; // 4字节
        else 
            // VARCHAR类型：长度信息(4字节) + 最大字符串长度
            // 委托给Page类计算字符串的实际存储空间需求
            return Page.maxBytesRequiredForString(tableDefinition.length(fldname));
    }
}

