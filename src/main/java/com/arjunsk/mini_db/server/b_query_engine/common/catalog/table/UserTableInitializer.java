package com.arjunsk.mini_db.server.b_query_engine.common.catalog.table;

import com.arjunsk.mini_db.server.d_storage_engine.common.transaction.Transaction;
import com.arjunsk.mini_db.server.d_storage_engine.impl.data.heap.HeapRWRecordScan;

/**
 * 用户表初始化器 - 数据库系统的示例数据初始化工具
 * 
 * 这个工具类专门用于在数据库系统初始化时创建默认的用户表和示例数据。
 * 它为系统提供了一个标准的用户管理基础结构和测试数据。
 * 
 * 主要功能：
 * - 创建标准的users表结构
 * - 提供默认的管理员和测试用户账户
 * - 支持系统的快速部署和测试
 * - 作为用户管理功能的示例实现
 * 
 * 表结构设计：
 * - id (INTEGER): 用户唯一标识符，主键
 * - username (VARCHAR(50)): 用户名，用于登录
 * - email (VARCHAR(100)): 用户邮箱地址
 * - password (VARCHAR(128)): 用户密码（实际应用中应加密存储）
 * 
 * 使用场景：
 * - 新数据库的初始化
 * - 开发和测试环境的数据准备
 * - 用户管理功能的演示
 * - 系统功能测试的基础数据
 */
public class UserTableInitializer {
    
    /**
     * 初始化用户表结构
     * 
     * 这个方法负责创建数据库系统的标准用户表。它采用幂等设计，
     * 多次调用不会产生副作用。只有当users表不存在时才会创建。
     * 
     * 表结构设计原则：
     * - id字段作为主键，保证用户的唯一性
     * - username字段用于用户登录和显示
     * - email字段支持用户通信和找回密码
     * - password字段存储用户凭证（实际应用中应进行哈希加密）
     * 
     * 字段长度考虑：
     * - username: 50字符，满足大部分用户名需求
     * - email: 100字符，支持常见的邮箱地址长度
     * - password: 128字符，支持哈希后的密码存储
     * 
     * 事务性保证：
     * - 在传入的事务上下文中执行
     * - 如果创建失败，事务会回滚
     * - 与其他初始化操作保持一致性
     * 
     * @param tableMgr 表管理器实例，用于执行表创建操作
     * @param tx 事务上下文，确保操作的原子性和一致性
     */
    public static void initializeUserTable(TableMgr tableMgr, Transaction tx) {
        String userTableName = "users";
        
        // 检查用户表是否已存在，实现幂等性
        if (tableMgr.tableExists(userTableName, tx)) {
            return;  // 表已存在，无需重复创建
        }
        
        // 构建用户表的结构定义
        TableDefinition userSchema = new TableDefinition();
        userSchema.addIntField("id");                      // 用户ID，主键
        userSchema.addStringField("username", 50);         // 用户名
        userSchema.addStringField("email", 100);           // 邮箱地址
        userSchema.addStringField("password", 128);        // 用户密码
        userSchema.addPrimaryKey("id");                    // 设置id为主键，保证唯一性
        
        // 使用表管理器创建用户表
        tableMgr.createTable(userTableName, userSchema, tx);
    }
    
    /**
     * 插入默认用户数据
     * 
     * 这个方法为系统提供初始的用户数据，包括管理员账户和测试账户。
     * 这些默认账户为系统的初始配置和功能测试提供便利。
     * 
     * 默认用户账户：
     * 
     * 1. 管理员账户：
     *    - ID: 1
     *    - 用户名: admin
     *    - 邮箱: admin@minidb.com
     *    - 密码: admin123
     *    - 用途: 系统管理和初始配置
     * 
     * 2. 测试用户账户：
     *    - ID: 2
     *    - 用户名: testuser
     *    - 邮箱: test@minidb.com
     *    - 密码: test123
     *    - 用途: 功能测试和演示
     * 
     * 安全注意事项：
     * - 这些是默认密码，生产环境中应立即修改
     * - 实际应用中密码应进行哈希加密存储
     * - 建议在系统部署后删除或禁用测试账户
     * 
     * 错误处理：
     * - 如果用户表不存在，静默返回
     * - 插入失败时记录错误但不中断系统初始化
     * - 使用try-catch保证资源的正确释放
     * 
     * @param tableMgr 表管理器实例，用于获取表的物理布局
     * @param tx 事务上下文，确保数据插入的一致性
     */
    public static void insertDefaultUsers(TableMgr tableMgr, Transaction tx) {
        String userTableName = "users";
        
        // 检查用户表是否存在
        if (!tableMgr.tableExists(userTableName, tx)) {
            return;  // 表不存在，无法插入数据
        }
        
        try {
            // 获取用户表的物理布局信息
            TablePhysicalLayout layout = tableMgr.getLayout(userTableName, tx);
            HeapRWRecordScan scan = new HeapRWRecordScan(tx, userTableName, layout);
            
            // 插入默认管理员用户
            scan.seekToInsertStart();
            scan.setInt("id", 1);
            scan.setString("username", "admin");
            scan.setString("email", "admin@minidb.com");
            scan.setString("password", "admin123");  // 注意：生产环境中应加密存储
            
            // 插入默认测试用户
            scan.seekToInsertStart();
            scan.setInt("id", 2);
            scan.setString("username", "testuser");
            scan.setString("email", "test@minidb.com");
            scan.setString("password", "test123");   // 注意：生产环境中应加密存储
            
            scan.close();
            
        } catch (Exception e) {
            // 插入失败不应中断系统初始化，只记录错误
            System.err.println("插入默认用户数据失败: " + e.getMessage());
        }
    }
}
