package com.arjunsk.mini_db.server.b_query_engine.common.catalog.table;

import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.HeapRWRecordScan;

/**
 * 用户表初始化器
 * 负责在系统启动时创建用户表
 */
public class UserTableInitializer {
    
    /**
     * 初始化用户表
     * @param tableMgr 表管理器
     * @param tx 事务
     */
    public static void initializeUserTable(TableMgr tableMgr, Transaction tx) {
        String userTableName = "users";
        
        // 检查用户表是否已存在
        if (tableMgr.tableExists(userTableName, tx)) {
            System.out.println("用户表已存在，跳过初始化");
            return;
        }
        
        // 创建用户表结构
        TableDefinition userSchema = new TableDefinition();
        userSchema.addIntField("id");
        userSchema.addStringField("username", 50);
        userSchema.addStringField("email", 100);
        userSchema.addStringField("password", 128);
        userSchema.addPrimaryKey("id"); // 设置主键约束
        
        // 创建用户表
        tableMgr.createTable(userTableName, userSchema, tx);
        
        System.out.println("用户表初始化完成");
    }
    
    /**
     * 插入默认用户数据
     * @param tableMgr 表管理器
     * @param tx 事务
     */
    public static void insertDefaultUsers(TableMgr tableMgr, Transaction tx) {
        String userTableName = "users";
        
        if (!tableMgr.tableExists(userTableName, tx)) {
            System.out.println("用户表不存在，无法插入默认数据");
            return;
        }
        
        try {
            TablePhysicalLayout layout = tableMgr.getLayout(userTableName, tx);
            HeapRWRecordScan scan = new HeapRWRecordScan(tx, userTableName, layout);
            
            // 插入默认管理员用户
            scan.seekToInsertStart();
            scan.setInt("id", 1);
            scan.setString("username", "admin");
            scan.setString("email", "admin@minidb.com");
            scan.setString("password", "admin123");
            
            // 插入默认测试用户
            scan.seekToInsertStart();
            scan.setInt("id", 2);
            scan.setString("username", "testuser");
            scan.setString("email", "test@minidb.com");
            scan.setString("password", "test123");
            
            scan.close();
            System.out.println("默认用户数据插入完成");
            
        } catch (Exception e) {
            System.err.println("插入默认用户数据失败: " + e.getMessage());
        }
    }
}
