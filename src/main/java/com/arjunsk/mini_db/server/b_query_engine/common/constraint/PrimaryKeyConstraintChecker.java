package com.arjunsk.mini_db.server.b_query_engine.common.constraint;

import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TablePhysicalLayout;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.HeapRWRecordScan;

import java.util.List;
import java.util.Map;

/**
 * 主键约束检查器
 * 负责检查插入数据时是否违反主键唯一性约束
 */
public class PrimaryKeyConstraintChecker {
    
    /**
     * 检查主键约束是否被违反
     * @param tableName 表名
     * @param schema 表结构
     * @param layout 表物理布局
     * @param newValues 新插入的值映射
     * @param tx 事务
     * @throws PrimaryKeyViolationException 如果主键约束被违反
     */
    public static void checkPrimaryKeyConstraint(String tableName, 
                                               TableDefinition schema, 
                                               TablePhysicalLayout layout,
                                               Map<String, Object> newValues, 
                                               Transaction tx) {
        if (!schema.hasPrimaryKey()) {
            return; // 没有主键约束，无需检查
        }
        
        List<String> primaryKeys = schema.getPrimaryKeys();
        
        // 检查主键字段是否都有值
        for (String pkField : primaryKeys) {
            if (!newValues.containsKey(pkField) || newValues.get(pkField) == null) {
                throw new PrimaryKeyViolationException("主键字段 '" + pkField + "' 不能为空");
            }
        }
        
        // 检查主键值是否已存在
        if (isPrimaryKeyExists(tableName, layout, primaryKeys, newValues, tx)) {
            StringBuilder pkValues = new StringBuilder();
            for (int i = 0; i < primaryKeys.size(); i++) {
                if (i > 0) pkValues.append(", ");
                pkValues.append(primaryKeys.get(i)).append("=").append(newValues.get(primaryKeys.get(i)));
            }
            throw new PrimaryKeyViolationException("主键值 (" + pkValues + ") 已存在，违反唯一性约束");
        }
    }
    
    /**
     * 检查主键值是否已存在
     * @param tableName 表名
     * @param layout 表物理布局
     * @param primaryKeys 主键字段列表
     * @param newValues 新值映射
     * @param tx 事务
     * @return 如果主键值已存在返回true
     */
    private static boolean isPrimaryKeyExists(String tableName, 
                                            TablePhysicalLayout layout,
                                            List<String> primaryKeys, 
                                            Map<String, Object> newValues, 
                                            Transaction tx) {
        HeapRWRecordScan scan = new HeapRWRecordScan(tx, tableName, layout);
        
        try {
            while (scan.next()) {
                boolean match = true;
                
                // 检查所有主键字段是否匹配
                for (String pkField : primaryKeys) {
                    Object existingValue = getFieldValue(scan, pkField, layout);
                    Object newValue = newValues.get(pkField);
                    
                    if (!valuesEqual(existingValue, newValue)) {
                        match = false;
                        break;
                    }
                }
                
                if (match) {
                    return true; // 找到重复的主键值
                }
            }
        } finally {
            scan.close();
        }
        
        return false; // 没有找到重复的主键值
    }
    
    /**
     * 从扫描器中获取字段值
     * @param scan 记录扫描器
     * @param fieldName 字段名
     * @param layout 表布局
     * @return 字段值
     */
    private static Object getFieldValue(HeapRWRecordScan scan, String fieldName, TablePhysicalLayout layout) {
        int fieldType = layout.schema().type(fieldName);
        
        if (fieldType == java.sql.Types.INTEGER) {
            return scan.getInt(fieldName);
        } else if (fieldType == java.sql.Types.VARCHAR) {
            return scan.getString(fieldName);
        } else {
            throw new IllegalArgumentException("不支持的字段类型: " + fieldType);
        }
    }
    
    /**
     * 比较两个值是否相等
     * @param value1 值1
     * @param value2 值2
     * @return 是否相等
     */
    private static boolean valuesEqual(Object value1, Object value2) {
        if (value1 == null && value2 == null) {
            return true;
        }
        if (value1 == null || value2 == null) {
            return false;
        }
        return value1.equals(value2);
    }
}
