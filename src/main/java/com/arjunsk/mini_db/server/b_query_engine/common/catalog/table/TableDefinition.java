package com.arjunsk.mini_db.server.b_query_engine.common.catalog.table;

import lombok.ToString;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.sql.Types.INTEGER;
import static java.sql.Types.VARCHAR;

/**
 * 表结构定义类 - 定义表的字段信息和约束
 */
@ToString
public class TableDefinition {
    private final List<String> fields = new ArrayList<>();
    private final Map<String, FieldInfo> info = new HashMap<>();
    private final List<String> primaryKeys = new ArrayList<>();
    private final Map<String, List<String>> uniqueKeys = new HashMap<>();

    /**
     * 添加字段到表定义
     * @param fldname 字段名
     * @param type 字段类型
     * @param length 字段长度
     */
    public void addField(String fldname, int type, int length) {
        // 按顺序添加字段名，保持字段定义的顺序
        fields.add(fldname);
        // 存储字段的详细信息（类型和长度）
        info.put(fldname, new FieldInfo(type, length));
    }

    /**
     * 添加整数类型字段
     * @param fldname 字段名
     */
    public void addIntField(String fldname) {
        // 调用通用方法，类型为INTEGER，长度为0（INTEGER类型长度固定为4字节）
        addField(fldname, INTEGER, 0);
    }

    /**
     * 添加字符串类型字段
     * @param fldname 字段名
     * @param length 字符串最大长度
     */
    public void addStringField(String fldname, int length) {
        // 调用通用方法，类型为VARCHAR，指定最大字符长度
        addField(fldname, VARCHAR, length);
    }

    /**
     * 设置单个字段为主键
     * @param fldname 主键字段名
     */
    public void addPrimaryKey(String fldname) {
        // 验证字段是否已存在于表定义中
        if (!fields.contains(fldname)) {
            throw new IllegalArgumentException("字段 '" + fldname + "' 不存在，无法设置为主键");
        }
        // 避免重复添加同一字段（幂等操作）
        if (!primaryKeys.contains(fldname)) {
            primaryKeys.add(fldname);
        }
    }

    /**
     * 设置联合主键（多字段组合）
     * @param fldnames 主键字段名列表
     */
    public void addPrimaryKeys(List<String> fldnames) {
        // 首先验证所有字段都存在，避免部分设置后出错
        for (String fldname : fldnames) {
            if (!fields.contains(fldname)) {
                throw new IllegalArgumentException("字段 '" + fldname + "' 不存在，无法设置为主键");
            }
        }
        // 清除现有主键设置，设置新的联合主键
        primaryKeys.clear();
        primaryKeys.addAll(fldnames);
    }

    /**
     * 添加唯一键约束
     * @param keyName 唯一键名称
     * @param fldnames 唯一键字段名列表
     */
    public void addUniqueKey(String keyName, List<String> fldnames) {
        // 验证所有字段都存在于表定义中
        for (String fldname : fldnames) {
            if (!fields.contains(fldname)) {
                throw new IllegalArgumentException("字段 '" + fldname + "' 不存在，无法设置为唯一键");
            }
        }
        // 存储唯一键约束，创建字段列表的副本避免外部修改
        uniqueKeys.put(keyName, new ArrayList<>(fldnames));
    }

    /**
     * 获取主键字段列表
     * @return 主键字段列表
     */
    public List<String> getPrimaryKeys() {
        return new ArrayList<>(primaryKeys);
    }

    /**
     * 获取所有唯一键约束
     * @return 唯一键约束映射
     */
    public Map<String, List<String>> getUniqueKeys() {
        return new HashMap<>(uniqueKeys);
    }

    /**
     * 检查指定字段是否为主键字段
     * 
     * 这是一个快速检查方法，用于判断指定字段是否参与了主键约束。
     * 对于联合主键，只要字段是主键组合中的一部分就返回true。
     * 
     * 使用场景：
     * - 插入数据时的非空检查
     * - 更新数据时的约束验证
     * - 索引创建时的特殊处理
     * - 查询优化器的索引选择
     * 
     * @param fldname 要检查的字段名
     * @return 如果该字段是主键字段返回true，否则返回false
     */
    public boolean isPrimaryKey(String fldname) {
        return primaryKeys.contains(fldname);
    }

    /**
     * 检查表是否定义了主键约束
     * 
     * 返回表是否有主键约束定义，用于：
     * - 约束检查器决定是否需要进行主键验证
     * - DDL操作时的合法性检查
     * - 查询优化器的索引选择策略
     * - 表结构导出时的元数据显示
     * 
     * 设计原则：
     * - 遵循关系型数据库的设计原则，推荐每个表都有主键
     * - 但系统允许创建没有主键的表（临时表、日志表等）
     * 
     * @return 如果表定义了主键返回true，否则返回false
     */
    public boolean hasPrimaryKey() {
        return !primaryKeys.isEmpty();
    }

    /**
     * 从另一个表定义中复制字段定义
     * 
     * 这个方法允许从已有的表定义中复制字段的类型和长度信息，
     * 主要用于：
     * - 表的继承或扩展操作
     * - 视图或临时表的创建
     * - 数据迁移时的结构复制
     * - 表连接操作中的字段合并
     * 
     * 注意事项：
     * - 源字段必须在源表定义中存在
     * - 只复制字段的类型和长度信息，不复制约束信息
     * - 目标表中不能已存在同名字段
     * 
     * @param fldname 要复制的字段名
     * @param sch 源表定义，包含要复制的字段信息
     */
    public void add(String fldname, TableDefinition sch) {
        // 从源表定义中获取字段的类型和长度信息
        int type = sch.type(fldname);
        int length = sch.length(fldname);
        // 使用获取的信息在当前表中添加同样的字段
        addField(fldname, type, length);
    }

    /**
     * 从另一个表定义中复制所有字段
     * 
     * 这是add()方法的批量版本，一次性复制源表的所有字段定义。
     * 主要用于：
     * - 表结构的完整复制
     * - 创建基于现有表的新表
     * - 数据仓库中ETL过程的中间表创建
     * - 备份表或历史表的结构创建
     * 
     * 执行特点：
     * - 按照源表字段的定义顺序进行复制
     * - 保持字段的类型和长度信息不变
     * - 不复制约束信息（主键、唯一键等）
     * 
     * @param sch 源表定义，其所有字段都将被复制到当前表
     */
    public void addAll(TableDefinition sch) {
        // 遍历源表的所有字段，一个个地复制到当前表
        for (String fldname : sch.fields())
            add(fldname, sch);
    }

    /**
     * 获取表中所有字段的名称列表
     * 
     * 返回表中定义的所有字段名称，按照添加时的顺序排列。
     * 这个顺序在物理存储布局中非常重要，影响字段的偏移量计算。
     * 
     * 使用场景：
     * - 物理布局计算字段偏移量
     * - SQL查询的SELECT *操作
     * - 表结构的元数据显示
     * - 数据导出时的列顺序控制
     * 
     * 注意：返回的是内部列表的直接引用，请勿修改
     * 
     * @return 字段名称列表，按定义顺序排列
     */
    public List<String> fields() {
        return fields;
    }

    /**
     * 检查指定字段是否存在于表定义中
     * 
     * 这是一个基础的存在性检查方法，广泛用于各种验证场景。
     * 字段名称的匹配是精确匹配（区分大小写）。
     * 
     * 使用场景：
     * - SQL解析器验证字段引用的合法性
     * - 索引创建时验证目标字段的存在性
     * - DDL操作（ADD/DROP COLUMN）的前置检查
     * - 约束定义时的字段验证
     * 
     * @param fldname 要检查的字段名
     * @return 如果字段存在于表定义中返回true，否则返回false
     */
    public boolean hasField(String fldname) {
        return fields.contains(fldname);
    }

    /**
     * 获取指定字段的数据类型
     * 
     * 返回字段的数据类型标识符，使用java.sql.Types中定义的常量。
     * 当前系统支持的类型：
     * - INTEGER (4): 整数类型，固定4字节存储
     * - VARCHAR (12): 变长字符串类型，根据长度动态分配空间
     * 
     * 使用场景：
     * - 物理布局计算字段存储空间
     * - 数据验证和类型转换
     * - 索引结构的创建和维护
     * - SQL执行引擎的类型匹配
     * 
     * @param fldname 字段名
     * @return 字段的数据类型常量（来自java.sql.Types）
     * @throws NullPointerException 如果指定的字段不存在
     */
    public int type(String fldname) {
        return info.get(fldname).type;
    }

    /**
     * 获取指定字段的概念长度
     * 
     * 返回字段的最大长度定义，不同类型的字段含义不同：
     * - VARCHAR类型：表示最大字符数限制，实际存储空间 = length + 4字节
     * - INTEGER类型：返回值无意义（通常为0），实际占用4字节
     * 
     * 重要区分：
     * - 概念长度：用户定义的逻辑长度（如VARCHAR(50)中的50）
     * - 物理长度：实际在磁盘上占用的字节数
     * 
     * 使用场景：
     * - 物理布局计算存储空间分配
     * - 数据验证时的长度检查
     * - 索引键的最大长度计算
     * 
     * @param fldname 字段名
     * @return 字段的概念长度，对INTEGER类型无意义
     * @throws NullPointerException 如果指定的字段不存在
     */
    public int length(String fldname) {
        return info.get(fldname).length;
    }

    /**
     * 字段信息内部类
     * 
     * 封装字段的类型和长度信息，作为字段元数据的基本存储单元。
     * 这个类的设计遵循简单性原则，只存储必要的字段属性。
     * 
     * 设计特点：
     * - 使用包可见性，仅对TableDefinition类内部可见
     * - 使用@ToString注解支持调试时的对象信息显示
     * - 不可变设计：创建后不允许修改属性值
     */
    @ToString
    class FieldInfo {
        /** 字段数据类型，使用java.sql.Types常量 */
        int type;
        /** 字段最大长度，仅对VARCHAR类型有意义 */
        int length;

        /**
         * 构造字段信息对象
         * 
         * @param type 字段数据类型
         * @param length 字段最大长度
         */
        public FieldInfo(int type, int length) {
            this.type = type;
            this.length = length;
        }
    }
}
