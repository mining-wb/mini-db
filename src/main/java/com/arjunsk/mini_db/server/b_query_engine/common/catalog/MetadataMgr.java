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
 * 索引和目录的复合管理器
 */
public class MetadataMgr {
    private static TableMgr tblmgr;
    private static IndexMgr idxmgr;
    private static StatMgr statmgr;

    public MetadataMgr(boolean isnew, Transaction tx) {
        tblmgr = new TableMgr(isnew, tx);
        statmgr = new StatMgr(tblmgr, tx);
        idxmgr = new IndexMgr(isnew, tblmgr, statmgr, tx);
    }

    public void createTable(String tblname, TableDefinition sch, Transaction tx) {
        tblmgr.createTable(tblname, sch, tx);
    }

    public void dropTable(String tblname, Transaction tx) {
        tblmgr.dropTable(tblname, tx);
    }

    public TablePhysicalLayout getLayout(String tblname, Transaction tx) {
        return tblmgr.getLayout(tblname, tx);
    }


    public int createIndex(String idxname, String tblname, String fldname, Transaction tx) {
        return idxmgr.createIndex(idxname, tblname, fldname, tx);
    }

    public Map<String, IndexInfo> getIndexInfo(String tblname, Transaction tx) {
        return idxmgr.getIndexInfo(tblname, tx);
    }

    public StatInfo getStatInfo(String tblname, TablePhysicalLayout layout, Transaction tx) {
        return statmgr.getStatInfo(tblname, layout, tx);
    }

    public int addColumn(String tblname, String columnName, String columnType, int columnLength, Transaction tx) {
        return tblmgr.addColumn(tblname, columnName, columnType, columnLength, tx);
    }

    public int dropColumn(String tblname, String columnName, Transaction tx) {
        return tblmgr.dropColumn(tblname, columnName, tx);
    }

    public TableMgr getTableMgr() {
        return tblmgr;
    }
}
