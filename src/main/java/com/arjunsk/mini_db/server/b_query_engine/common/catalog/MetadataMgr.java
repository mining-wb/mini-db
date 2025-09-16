package com.arjunsk.mini_db.server.b_query_engine.common.catalog;

import com.arjunsk.mini_db.server.b_query_engine.common.catalog.index.IndexMgr;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.stats.StatMgr;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.stats.domain.StatInfo;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableMgr;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TablePhysicalLayout;
import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.index.IndexInfo;

import java.util.Map;

/**
 * 元数据管理器 - 统一管理表、索引、统计信息的门面类
 */
public class MetadataMgr {
    /** 表管理器 - 负责表的创建、删除、结构修改等操作 */
    private static TableMgr tblmgr;
    /** 索引管理器 - 负责索引的创建和管理 */
    private static IndexMgr idxmgr;
    /** 统计信息管理器 - 负责表统计信息的收集和管理 */
    private static StatMgr statmgr;

    /**
     * 构造元数据管理器，初始化表、索引、统计管理器
     * @param isnew 是否为新建数据库
     * @param tx 系统启动事务
     */
    public MetadataMgr(boolean isnew, Transaction tx) {
        tblmgr = new TableMgr(isnew, tx);
        statmgr = new StatMgr(tblmgr, tx);
        idxmgr = new IndexMgr(isnew, tblmgr, statmgr, tx);
    }

    /**
     * 创建新表
     * @param tblname 表名
     * @param sch 表结构定义
     * @param tx 事务
     */
    public void createTable(String tblname, TableDefinition sch, Transaction tx) {
        tblmgr.createTable(tblname, sch, tx);
    }

    /**
     * 删除表
     * @param tblname 表名
     * @param tx 事务
     */
    public void dropTable(String tblname, Transaction tx) {
        tblmgr.dropTable(tblname, tx);
    }

    /**
     * 获取表的物理布局
     * @param tblname 表名
     * @param tx 事务
     * @return 表的物理布局
     */
    public TablePhysicalLayout getLayout(String tblname, Transaction tx) {
        return tblmgr.getLayout(tblname, tx);
    }

    /**
     * 创建索引
     * @param idxname 索引名
     * @param tblname 表名
     * @param fldname 字段名
     * @param tx 事务
     * @return 处理的记录数
     */
    public int createIndex(String idxname, String tblname, String fldname, Transaction tx) {
        return idxmgr.createIndex(idxname, tblname, fldname, tx);
    }

    /**
     * 获取表的所有索引信息
     * @param tblname 表名
     * @param tx 事务
     * @return 索引信息映射
     */
    public Map<String, IndexInfo> getIndexInfo(String tblname, Transaction tx) {
        return idxmgr.getIndexInfo(tblname, tx);
    }

    /**
     * 获取表的统计信息
     * @param tblname 表名
     * @param layout 表布局
     * @param tx 事务
     * @return 统计信息
     */
    public StatInfo getStatInfo(String tblname, TablePhysicalLayout layout, Transaction tx) {
        return statmgr.getStatInfo(tblname, layout, tx);
    }

    /**
     * 向表添加新列
     * @param tblname 表名
     * @param columnName 新列名
     * @param columnType 新列类型
     * @param columnLength 新列长度
     * @param tx 事务
     * @return 迁移的记录数
     */
    public int addColumn(String tblname, String columnName, String columnType, int columnLength, Transaction tx) {
        return tblmgr.addColumn(tblname, columnName, columnType, columnLength, tx);
    }

    /**
     * 从表删除列
     * @param tblname 表名
     * @param columnName 列名
     * @param tx 事务
     * @return 迁移的记录数
     */
    public int dropColumn(String tblname, String columnName, Transaction tx) {
        return tblmgr.dropColumn(tblname, columnName, tx);
    }

    /**
     * 获取表管理器
     * @return 表管理器实例
     */
    public TableMgr getTableMgr() {
        return tblmgr;
    }
}
