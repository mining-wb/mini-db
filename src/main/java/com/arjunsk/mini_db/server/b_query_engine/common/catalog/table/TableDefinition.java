package com.arjunsk.mini_db.server.b_query_engine.common.catalog.table;

import lombok.ToString;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.sql.Types.INTEGER;
import static java.sql.Types.VARCHAR;

/**
 * 表的记录模式。
 * 模式包含表中每个字段的名称和类型，
 * 以及每个varchar字段的长度。
 */
@ToString
public class TableDefinition {
    private final List<String> fields = new ArrayList<>();
    private final Map<String, FieldInfo> info = new HashMap<>();
    private final List<String> primaryKeys = new ArrayList<>();
    private final Map<String, List<String>> uniqueKeys = new HashMap<>();

    /**
     * 向模式添加具有指定名称、类型和长度的字段。
     * 如果字段类型是"integer"，则长度值无关紧要。
     *
     * @param fldname 字段名称
     * @param type    字段类型，根据simpledb.sql.types中的常量
     * @param length  字符串字段的概念长度
     */
    public void addField(String fldname, int type, int length) {
        fields.add(fldname);
        info.put(fldname, new FieldInfo(type, length));
    }

    /**
     * Add an integer field to the schema.
     *
     * @param fldname the name of the field
     */
    public void addIntField(String fldname) {
        addField(fldname, INTEGER, 0);
    }

    /**
     * Add a string field to the schema.
     * The length is the conceptual length of the field.
     * For example, if the field is defined as varchar(8),
     * then its length is 8.
     *
     * @param fldname the name of the field
     * @param length  the number of chars in the varchar definition
     */
    public void addStringField(String fldname, int length) {
        addField(fldname, VARCHAR, length);
    }

    /**
     * 添加主键字段
     * @param fldname 主键字段名
     */
    public void addPrimaryKey(String fldname) {
        if (!fields.contains(fldname)) {
            throw new IllegalArgumentException("字段 '" + fldname + "' 不存在，无法设置为主键");
        }
        if (!primaryKeys.contains(fldname)) {
            primaryKeys.add(fldname);
        }
    }

    /**
     * 添加联合主键
     * @param fldnames 主键字段名列表
     */
    public void addPrimaryKeys(List<String> fldnames) {
        for (String fldname : fldnames) {
            if (!fields.contains(fldname)) {
                throw new IllegalArgumentException("字段 '" + fldname + "' 不存在，无法设置为主键");
            }
        }
        primaryKeys.clear();
        primaryKeys.addAll(fldnames);
    }

    /**
     * 添加唯一键约束
     * @param keyName 唯一键名称
     * @param fldnames 唯一键字段名列表
     */
    public void addUniqueKey(String keyName, List<String> fldnames) {
        for (String fldname : fldnames) {
            if (!fields.contains(fldname)) {
                throw new IllegalArgumentException("字段 '" + fldname + "' 不存在，无法设置为唯一键");
            }
        }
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
     * 获取唯一键约束
     * @return 唯一键约束映射
     */
    public Map<String, List<String>> getUniqueKeys() {
        return new HashMap<>(uniqueKeys);
    }

    /**
     * 检查字段是否为主键
     * @param fldname 字段名
     * @return 是否为主键
     */
    public boolean isPrimaryKey(String fldname) {
        return primaryKeys.contains(fldname);
    }

    /**
     * 检查是否有主键约束
     * @return 是否有主键
     */
    public boolean hasPrimaryKey() {
        return !primaryKeys.isEmpty();
    }

    /**
     * Add a field to the schema having the same
     * type and length as the corresponding field
     * in another schema.
     *
     * @param fldname the name of the field
     * @param sch     the other schema
     */
    public void add(String fldname, TableDefinition sch) {
        int type = sch.type(fldname);
        int length = sch.length(fldname);
        addField(fldname, type, length);
    }

    /**
     * Add all of the fields in the specified schema
     * to the current schema.
     *
     * @param sch the other schema
     */
    public void addAll(TableDefinition sch) {
        for (String fldname : sch.fields())
            add(fldname, sch);
    }

    /**
     * Return a collection containing the name of
     * each field in the schema.
     *
     * @return the collection of the schema's field names
     */
    public List<String> fields() {
        return fields;
    }

    /**
     * Return true if the specified field
     * is in the schema
     *
     * @param fldname the name of the field
     * @return true if the field is in the schema
     */
    public boolean hasField(String fldname) {
        return fields.contains(fldname);
    }

    /**
     * Return the type of the specified field, using the
     * constants in {@link java.sql.Types}.
     *
     * @param fldname the name of the field
     * @return the integer type of the field
     */
    public int type(String fldname) {
        return info.get(fldname).type;
    }

    /**
     * Return the conceptual length of the specified field.
     * If the field is not a string field, then
     * the return value is undefined.
     *
     * @param fldname the name of the field
     * @return the conceptual length of the field
     */
    public int length(String fldname) {
        return info.get(fldname).length;
    }

    @ToString
    class FieldInfo {
        int type, length;

        public FieldInfo(int type, int length) {
            this.type = type;
            this.length = length;
        }
    }
}
