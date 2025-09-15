package com.arjunsk.mini_db.server.b_query_engine.common.catalog.table;


import com.arjunsk.mini_db.server.d_storage_engine.common.file.Page;

import java.util.HashMap;
import java.util.Map;

import static java.sql.Types.INTEGER;

/**
 * 记录结构的描述。
 * 它包含表中每个字段的名称、类型、长度和偏移量。
 */
public class TablePhysicalLayout {
    private TableDefinition tableDefinition;
    private Map<String, Integer> offsets;
    private int slotsize;

    /**
     * 此构造函数从模式创建布局对象。
     * 此构造函数在创建表时使用。它确定记录中每个字段的物理偏移量。
     *
     * @param tableDefinition 表记录的模式
     */
    public TablePhysicalLayout(TableDefinition tableDefinition) {
        this.tableDefinition = tableDefinition;
        offsets = new HashMap<>();
        int pos = Integer.BYTES; // 为空/使用中标志留出空间
        // [使用中 [0], A [1 字节], B [5 字节]
        for (String fldname : tableDefinition.fields()) {
            offsets.put(fldname, pos);
            pos += lengthInBytes(fldname);
        }
        slotsize = pos;
    }

    /**
     * 从指定的元数据创建布局对象。
     * 此构造函数在从目录检索元数据时使用。
     *
     * @param tableDefinition 表记录的模式
     * @param offsets         记录中字段的已计算偏移量
     * @param slotsize        每个记录的已计算长度
     */
    public TablePhysicalLayout(TableDefinition tableDefinition, Map<String, Integer> offsets, int slotsize) {
        this.tableDefinition = tableDefinition;
        this.offsets = offsets;
        this.slotsize = slotsize;
    }

    /**
     * 返回表记录的模式
     *
     * @return 表的记录模式
     */
    public TableDefinition schema() {
        return tableDefinition;
    }

    /**
     * 返回记录中指定字段的偏移量
     *
     * @param fldname 字段名
     * @return 该字段在记录中的偏移量
     */
    public int offset(String fldname) {
        Integer offset = offsets.get(fldname);
        if (offset == null) {
            throw new RuntimeException("字段 '" + fldname + "' 在表布局中不存在。可用字段: " + offsets.keySet());
        }
        return offset;
    }

    /**
     * 返回槽的大小，以字节为单位。
     *
     * @return 槽的大小
     */
    public int slotSize() {
        return slotsize;
    }

    private int lengthInBytes(String fldname) {
        int fldtype = tableDefinition.type(fldname);
        if (fldtype == INTEGER)
            return Integer.BYTES; // 4
        else // VARCHAR(-->9)
            return Page.maxBytesRequiredForString(tableDefinition.length(fldname));
    }
}

