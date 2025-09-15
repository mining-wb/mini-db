package com.arjunsk.mini_db.tools;

import java.io.File;

/**
 * 数据库清理工具
 * 专门用于清理Mini-DB的数据库文件
 */
public class DatabaseCleaner {
    
    /**
     * 清理指定目录下的用户数据表文件（保留系统表）
     * @param dbDirectory 数据库目录路径
     */
    public static void cleanDatabase(String dbDirectory) {
        try {
            File dbDir = new File(dbDirectory);
            if (dbDir.exists()) {
                System.out.println("开始清理用户数据表: " + dbDir.getAbsolutePath());
                cleanUserTables(dbDir);
                System.out.println("✅ 用户数据表清理完成");
            } else {
                System.out.println("数据库目录不存在: " + dbDir.getAbsolutePath());
            }
        } catch (Exception e) {
            System.err.println("❌ 清理数据库时出错: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 完全清理数据库目录（包括系统表）
     * @param dbDirectory 数据库目录路径
     */
    public static void cleanDatabaseCompletely(String dbDirectory) {
        try {
            File dbDir = new File(dbDirectory);
            if (dbDir.exists()) {
                System.out.println("⚠️  警告: 即将删除整个数据库目录（包括系统表）");
                System.out.println("开始完全清理数据库目录: " + dbDir.getAbsolutePath());
                deleteDirectory(dbDir);
                System.out.println("✅ 数据库完全清理完成");
            } else {
                System.out.println("数据库目录不存在: " + dbDir.getAbsolutePath());
            }
        } catch (Exception e) {
            System.err.println("❌ 清理数据库时出错: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * 清理默认的minidb目录
     */
    public static void cleanDefaultDatabase() {
        cleanDatabase("minidb");
    }
    
    /**
     * 清理用户数据表（保留系统表）
     * @param dbDir 数据库目录
     */
    private static void cleanUserTables(File dbDir) {
        File[] files = dbDir.listFiles();
        if (files != null) {
            for (File file : files) {
                String fileName = file.getName();
                // 保留系统表文件
                if (isSystemTable(fileName)) {
                    System.out.println("保留系统表: " + fileName);
                } else {
                    // 删除用户表文件
                    boolean deleted = file.delete();
                    if (deleted) {
                        System.out.println("删除用户表: " + fileName);
                    } else {
                        System.err.println("无法删除: " + fileName);
                    }
                }
            }
        }
    }
    
    /**
     * 判断是否为系统表文件
     * @param fileName 文件名
     * @return 如果是系统表返回true
     */
    private static boolean isSystemTable(String fileName) {
        // 系统表文件列表
        String[] systemTables = {
            "minidb_tables.tbl",      // 表目录
            "minidb_columns.tbl",     // 列目录
            "idxcat.tbl",             // 索引目录
            "minidb_tablesleaf",      // 表目录叶子节点
            "minidb_tablesdir",       // 表目录节点
            "minidb_columnsleaf",     // 列目录叶子节点
            "minidb_columnsdir",      // 列目录节点
            "idxcatleaf",             // 索引目录叶子节点
            "idxcatdir"               // 索引目录节点
        };
        
        for (String systemTable : systemTables) {
            if (fileName.equals(systemTable)) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * 递归删除目录及其所有内容
     * @param dir 要删除的目录
     */
    private static void deleteDirectory(File dir) {
        if (dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    deleteDirectory(file);
                }
            }
        }
        
        boolean deleted = dir.delete();
        if (deleted) {
            System.out.println("删除: " + dir.getAbsolutePath());
        } else {
            System.err.println("无法删除: " + dir.getAbsolutePath());
        }
    }
    
    /**
     * 获取数据库目录大小
     * @param dbDirectory 数据库目录路径
     * @return 目录大小（字节）
     */
    public static long getDatabaseSize(String dbDirectory) {
        File dbDir = new File(dbDirectory);
        if (!dbDir.exists()) {
            return 0;
        }
        return getDirectorySize(dbDir);
    }
    
    /**
     * 递归计算目录大小
     * @param dir 目录
     * @return 目录大小（字节）
     */
    private static long getDirectorySize(File dir) {
        long size = 0;
        if (dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    size += getDirectorySize(file);
                }
            }
        } else {
            size = dir.length();
        }
        return size;
    }
    
    /**
     * 格式化文件大小显示
     * @param bytes 字节数
     * @return 格式化的大小字符串
     */
    public static String formatFileSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        } else if (bytes < 1024 * 1024) {
            return String.format("%.2f KB", bytes / 1024.0);
        } else {
            return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
        }
    }
    
    /**
     * 显示数据库状态信息
     * @param dbDirectory 数据库目录路径
     */
    public static void showDatabaseStatus(String dbDirectory) {
        File dbDir = new File(dbDirectory);
        if (!dbDir.exists()) {
            System.out.println("数据库目录不存在: " + dbDir.getAbsolutePath());
            return;
        }
        
        long size = getDatabaseSize(dbDirectory);
        System.out.println("数据库目录: " + dbDir.getAbsolutePath());
        System.out.println("目录大小: " + formatFileSize(size));
        
        // 列出所有文件
        File[] files = dbDir.listFiles();
        if (files != null && files.length > 0) {
            System.out.println("包含文件:");
            for (File file : files) {
                System.out.println("  - " + file.getName() + " (" + formatFileSize(file.length()) + ")");
            }
        } else {
            System.out.println("目录为空");
        }
    }
    
    /**
     * 主方法 - 命令行工具
     */
    public static void main(String[] args) {
        System.out.println("=== Mini-DB 数据库清理工具 ===");
        
        if (args.length == 0) {
            // 默认清理minidb目录（只清理用户表）
            showDatabaseStatus("minidb");
            System.out.println();
            cleanDefaultDatabase();
        } else if (args.length == 1) {
            String command = args[0].toLowerCase();
            switch (command) {
                case "clean":
                case "clear":
                    showDatabaseStatus("minidb");
                    System.out.println();
                    cleanDefaultDatabase();
                    break;
                case "clean-all":
                case "clear-all":
                    showDatabaseStatus("minidb");
                    System.out.println();
                    cleanDatabaseCompletely("minidb");
                    break;
                case "status":
                case "info":
                    showDatabaseStatus("minidb");
                    break;
                case "help":
                case "-h":
                case "--help":
                    showHelp();
                    break;
                default:
                    System.err.println("未知命令: " + command);
                    showHelp();
            }
        } else if (args.length == 2) {
            String command = args[0].toLowerCase();
            String directory = args[1];
            
            switch (command) {
                case "clean":
                case "clear":
                    showDatabaseStatus(directory);
                    System.out.println();
                    cleanDatabase(directory);
                    break;
                case "clean-all":
                case "clear-all":
                    showDatabaseStatus(directory);
                    System.out.println();
                    cleanDatabaseCompletely(directory);
                    break;
                case "status":
                case "info":
                    showDatabaseStatus(directory);
                    break;
                default:
                    System.err.println("未知命令: " + command);
                    showHelp();
            }
        } else {
            System.err.println("参数过多");
            showHelp();
        }
    }
    
    /**
     * 显示帮助信息
     */
    private static void showHelp() {
        System.out.println("用法:");
        System.out.println("  java DatabaseCleaner                    # 清理默认minidb目录的用户表");
        System.out.println("  java DatabaseCleaner clean              # 清理默认minidb目录的用户表");
        System.out.println("  java DatabaseCleaner clean-all          # 完全清理默认minidb目录（包括系统表）");
        System.out.println("  java DatabaseCleaner status             # 显示默认minidb目录状态");
        System.out.println("  java DatabaseCleaner clean <目录>       # 清理指定目录的用户表");
        System.out.println("  java DatabaseCleaner clean-all <目录>   # 完全清理指定目录（包括系统表）");
        System.out.println("  java DatabaseCleaner status <目录>      # 显示指定目录状态");
        System.out.println("  java DatabaseCleaner help               # 显示此帮助信息");
        System.out.println();
        System.out.println("说明:");
        System.out.println("  clean      - 只删除用户创建的表，保留系统表（推荐）");
        System.out.println("  clean-all  - 删除所有文件，包括系统表（谨慎使用）");
        System.out.println();
        System.out.println("示例:");
        System.out.println("  java DatabaseCleaner clean minidb       # 清理用户表");
        System.out.println("  java DatabaseCleaner clean-all minidb   # 完全清理");
        System.out.println("  java DatabaseCleaner status testdb      # 查看状态");
    }
}
