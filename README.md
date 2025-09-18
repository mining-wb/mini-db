# 🗄️ Mini-DB 数据库系统
## 《大型平台软件设计实习》项目答辞展示

---

## 1. 项目简介

### 📝 项目概述
Mini-DB是一个从零开始开发的小型数据库系统，支持完整的SQL语法解析、查询执行、存储管理和事务处理。项目采用模块化架构，通过三人协作完成了前端解析器、查询引擎、存储引擎等核心组件的开发。

### 👥 开发团队
- **项目周期**：2025年9月8日 - 2025年9月16日
- **开发团队**：三人协作开发
- **分工模式**：模块化独立开发 + 灵活协作

### 🛠️ 技术栈
- **开发语言**：Java 21
- **构建工具**：Maven 3.8+
- **SQL解析**：ANTLR4 + 自研StreamTokenizer解析器
- **版本控制**：Git
- **开发环境**：IntelliJ IDEA

### 🔧 环境要求
- **JDK**：Java 21+
- **构建工具**：Maven 3.8+
- **操作系统**：Windows/Linux/macOS
- **内存要求**：最小512MB，推荐1GB+

### 🚀 快速启动
```bash
# 编译项目
mvn compile

# 运行CLI界面
mvn exec:java -Dexec.mainClass="com.arjunsk.mini_db.MiniDB"

# 运行综合测试
mvn exec:java -Dexec.mainClass="com.arjunsk.mini_db.tools.DebugTool"
```

---

## 2. 功能实现情况对照

### 📦 成员A：存储引擎模块 (d_storage_engine)

#### 基础功能实现
- ✅ **页式存储系统**：4KB固定页面大小，页面分配/释放/读写
- ✅ **文件管理系统**：`FileMgr.java`、`BlockId.java`、`Page.java`
- ✅ **事务管理**：`Transaction.java`，ACID特性保证
- ✅ **记录存储**：`HeapRWRecordScan.java`，记录的增删改查

#### 扩展创新功能
- ✅ **多种缓存策略**：LRU、FIFO页面替换算法
- ✅ **缓冲区管理**：`BufferMgr.java`、`FIFOBufferMgr.java`
- ✅ **性能监控系统**：实时缓存统计，命中率达99.86%
- ✅ **存储引擎集成**：`BasicStorageEngine.java`、`SimpleStorageEngine.java`

**核心技术文件**：
- `FileMgr.java` - 文件管理器
- `BufferMgr.java` - LRU缓冲区管理器  
- `FIFOBufferMgr.java` - FIFO缓冲区管理器
- `Transaction.java` - 事务管理
- `HeapRWRecordScan.java` - 记录扫描器

---

### 🔍 成员B：查询引擎模块 (b_query_engine)

#### 基础功能实现
- ✅ **查询执行引擎**：`BasicQueryEngine.java`，完整SQL执行
- ✅ **元数据管理**：`MetadataMgr.java`，系统目录维护
- ✅ **表管理系统**：`TableMgr.java`，表创建/删除/修改
- ✅ **索引管理**：`IndexMgr.java`，B+树索引支持

#### 扩展创新功能
- ✅ **智能查询优化**：`BetterQueryPlanner.java`，基于规则的查询优化
- ✅ **索引选择优化**：自动选择最优索引策略
- ✅ **约束系统**：主键约束、类型约束验证
- ✅ **数据迁移机制**：ALTER TABLE的完整数据迁移（成员C协助实现）

**核心技术文件**：
- `BasicQueryEngine.java` - 查询引擎主类
- `MetadataMgr.java` - 元数据管理器
- `BetterQueryPlanner.java` - 查询优化器
- `BetterUpdatePlanner.java` - 更新计划器
- `TableMgr.java` - 表管理器（包含数据迁移逻辑）

---

### 🎯 成员C：前端解析器模块 (a_frontend) + CLI + 异常处理

#### 基础功能实现
- ✅ **SQL词法分析**：`DerbyLexer.java`，关键字、标识符、常量识别
- ✅ **SQL语法分析**：`DerbyParser.java`，AST构建
- ✅ **语义分析**：存在性检查、类型检查
- ✅ **CLI命令行界面**：`MiniDbCli.java`，交互式界面

#### 扩展创新功能
- ✅ **双解析器架构**：ANTLR + StreamTokenizer双重解析支持
- ✅ **智能SQL解析**：`MySqlParser.java`、`MySqlStatementVisitor.java`
- ✅ **完整异常处理体系**：分层异常管理，精确错误定位
- ✅ **用户体验优化**：中文错误提示、分号验证、表格美化输出
- ✅ **ALTER TABLE智能解析**：支持ADD/DROP COLUMN的智能语法识别

**核心技术文件**：
- `MySqlParser.java` - ANTLR MySQL解析器
- `MySqlStatementVisitor.java` - 访问者模式SQL解析
- `DerbyParser.java` - StreamTokenizer解析器
- `MiniDbCli.java` - CLI主界面
- `TablePrinter.java` - 表格美化输出
- `ErrorHandler.java` - 统一错误处理
- 完整的异常处理体系（`BadSyntaxException.java`等）

---

## 3. 项目架构与执行流程

### 📁 项目目录架构

```
mini-db/
├── src/main/java/com/arjunsk/mini_db/
│   ├── cli/                    # CLI命令行界面（成员C负责）
│   │   ├── MiniDbCli.java     # 主CLI类
│   │   └── utils/             # TablePrinter、ErrorHandler
│   ├── server/
│   │   ├── a_frontend/        # 前端解析器模块（成员C负责）
│   │   │   ├── impl/          # MySQL和Derby解析器实现
│   │   │   │   ├── mysql/     # ANTLR MySQL解析器
│   │   │   │   └── derby/     # StreamTokenizer解析器
│   │   │   └── common/        # 通用组件和异常处理
│   │   ├── b_query_engine/    # 查询引擎模块（成员B负责）
│   │   │   ├── impl/          # 查询引擎实现
│   │   │   │   ├── basic/     # 基础查询引擎
│   │   │   │   └── calcite/   # Calcite查询引擎
│   │   │   └── common/        # 元数据管理（成员C协助）
│   │   │       ├── catalog/   # 目录管理
│   │   │       ├── constraint/# 约束系统
│   │   │       └── dto/       # 数据传输对象
│   │   ├── c_key_value_store/ # 键值存储模块
│   │   └── d_storage_engine/  # 存储引擎模块（成员A负责）
│   │       ├── impl/          # 存储实现
│   │       └── common/        # 文件管理、事务、缓冲区
│   └── tools/                 # 测试和调试工具
│       ├── DebugTool.java     # 主要综合测试工具
│       └── BasicQueryEngineComprehensiveTest.java
├── docs/                      # 项目文档（团队协作）
│   ├── 三人分工计划书.md      # 详细开发计划
│   ├── 项目完成总结.md        # 实现总结分析
│   ├── architecture.md        # 系统架构文档
│   ├── storage_engine_page-heap.md # 存储引擎技术细节
│   └── frontend_parser.md     # 前端解析器说明
├── minidb/                    # 数据库文件目录
└── target/                    # Maven编译输出
```

### 🔄 SQL语句执行完整流程

```
┌─────────────────────────────────────────────────────────────────┐
│                        用户输入SQL语句                           │
└─────────────────────┬───────────────────────────────────────────┘
                      ↓
┌─────────────────────────────────────────────────────────────────┐
│                   CLI界面处理 (MiniDbCli)                       │
│  • 分号验证：强制SQL语句以分号结尾                               │
│  • 输入清理：移除分号，处理空输入                               │
│  • 命令识别：区分exit、select、其他SQL语句                      │
└─────────────────────┬───────────────────────────────────────────┘
                      ↓
┌─────────────────────────────────────────────────────────────────┐
│                前端解析器模块 (a_frontend)                       │
│  ┌─────────────────┐  ┌─────────────────┐                      │
│  │   MySqlParser   │  │   DerbyParser   │                      │
│  │   (ANTLR4)      │  │ (StreamTokenizer)│                      │
│  └─────────┬───────┘  └─────────┬───────┘                      │
│            │                    │                              │
│            ▼                    ▼                              │
│  ┌─────────────────────────────────────────┐                  │
│  │        MySqlStatementVisitor            │                  │
│  │     • 词法分析：Token识别                │                  │
│  │     • 语法分析：AST构建                  │                  │
│  │     • 语义分析：类型检查                 │                  │
│  │     • 命令对象生成                      │                  │
│  └─────────────────┬───────────────────────┘                  │
└─────────────────────┼───────────────────────────────────────────┘
                      ↓
┌─────────────────────────────────────────────────────────────────┐
│                查询引擎模块 (b_query_engine)                     │
│  ┌─────────────────────────────────────────────────────────────┐ │
│  │              BasicQueryEngine                              │ │
│  │  ┌─────────────────┐    ┌─────────────────┐               │ │
│  │  │  BasicPlanner   │    │   MetadataMgr   │               │ │
│  │  └─────────┬───────┘    └─────────┬───────┘               │ │
│  │            ▼                      ▼                       │ │
│  │  ┌─────────────────┐    ┌─────────────────┐               │ │
│  │  │ BetterQueryPlanner│  │    TableMgr     │               │ │
│  │  │  • 查询优化      │    │  • 表管理       │               │ │
│  │  │  • 索引选择      │    │  • 数据迁移     │               │ │
│  │  └─────────┬───────┘    └─────────┬───────┘               │ │
│  │            ▼                      ▼                       │ │
│  │  ┌─────────────────┐    ┌─────────────────┐               │ │
│  │  │BetterUpdatePlanner│  │    IndexMgr     │               │ │
│  │  │  • DDL执行       │    │  • 索引管理     │               │ │
│  │  │  • 数据更新      │    │  • B+树支持     │               │ │
│  │  └─────────┬───────┘    └─────────┬───────┘               │ │
│  └────────────┼──────────────────────┼───────────────────────┘ │
└───────────────┼──────────────────────┼─────────────────────────┘
                ▼                      ▼
┌─────────────────────────────────────────────────────────────────┐
│                 存储引擎模块 (d_storage_engine)                  │
│  ┌─────────────────────────────────────────────────────────────┐ │
│  │                BasicStorageEngine                          │ │
│  │  ┌─────────────────┐    ┌─────────────────┐               │ │
│  │  │   BufferMgr     │    │    FileMgr      │               │ │
│  │  │  • LRU策略      │    │  • 文件I/O      │               │ │
│  │  │  • FIFO策略     │    │  • 页面读写     │               │ │
│  │  │  • 缓存统计     │    │  • 块管理       │               │ │
│  │  └─────────┬───────┘    └─────────┬───────┘               │ │
│  │            ▼                      ▼                       │ │
│  │  ┌─────────────────┐    ┌─────────────────┐               │ │
│  │  │  Transaction    │    │      Page       │               │ │
│  │  │  • 事务控制     │    │  • 数据页面     │               │ │
│  │  │  • 并发管理     │    │  • 序列化       │               │ │
│  │  └─────────────────┘    └─────────────────┘               │ │
│  └─────────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────────┘
                                ↓
┌─────────────────────────────────────────────────────────────────┐
│                        结果输出                                 │
│  • TablePrinter：美观的ASCII表格输出                            │
│  • 错误处理：精确的错误定位和中文提示                           │
│  • 性能统计：缓存统计和执行统计展示                             │
└─────────────────────────────────────────────────────────────────┘
```

---

## 4. 完备的测试用例

### 🧪 综合测试套件（基于DebugTool）

我们的测试体系基于`DebugTool.java`和`BasicQueryEngineComprehensiveTest.java`，包含以下完整测试模块：

#### 4.1 系统初始化测试
**测试内容**：引擎初始化、系统表创建、用户表初始化
**测试截图位置**：
![系统初始化](images/start.png)

#### 4.2 DDL操作测试
**测试内容**：CREATE TABLE、ALTER TABLE ADD/DROP COLUMN、DROP TABLE
**测试截图位置**：
![CREATE TABLE](images/CREATE_TABLE.png)
![ALTER TABLE ADD COLUMN](images/ALTER_TABLE.png)
![RESULT](images/SELECT_ALTER.png)
![ALTER TABLE DROP COLUMN](images/DROP_COLUMN.png)
![RESULT](images/SELECT_DROP_COLUMN.png)
![DROP TABLE](images/drop_table.png)

#### 4.3 DML查询语句测试
**测试内容**：SELECT语句、WHERE条件、复杂查询
**测试截图位置**：
![SELECT](images/SELECT_ALL_INSERT.png)
![SELECT ... WHERE](images/SELECT_UPDATE.png)
![SELECT COLUMNS](images/SELECT_COLUMNS.png)

#### 4.4 DML更新语句测试  
**测试内容**：INSERT、UPDATE、DELETE操作
**测试截图位置**：
![INSERT 1](images/INSERT_ONE.png)
![INSERT 4](images/INSERT_MULTI.png)
![RESULT](images/SELECT_ALL_INSERT.png)
![UPDATE](images/UPDATE.png)
![RESULT](images/SELECT_UPDATE.png)
![DELETE](images/DELETE.png)
![RESULT](images/SELECT_DELETE.png)

#### 4.5 缓存性能统计测试
**测试内容**：缓存命中率、页面替换、性能监控
**重点展示**：缓存机制对查询性能的显著优化效果
**测试截图位置**：
![100](images/i_100.png)

#### 4.6 索引性能测试
**测试内容**：索引创建、索引查询优化
**测试截图位置**：
![输入图片说明](images/%E5%88%9B%E5%BB%BAsuoyin.png)

600条数据的查询测试

不使用索引

![输入图片说明](images/no_index_600.png)

使用索引

![输入图片说明](images/use_index_600.png)

1100条测试的查询测试

不使用索引

![输入图片说明](images/no_index_1100.png)

使用索引

![输入图片说明](images/use_index_1100.png)

可以看到有明显的差距

#### 4.7 数据持久化测试
**测试内容**：数据重启保持、元数据完整性、恢复机制
能够成功实现持久化数据，重启系统仍然存在

#### 4.8 错误处理测试
**测试内容**：语法错误定位、语义错误提示、异常处理
**测试截图位置**：
重复创建表
![重复创建表](images/chongfuchuangjianbiao.png)

操作不存在的表
![操作不存在的表](images/caozuobucunzaibiao.png)

选择不存在表
![选择不存在表](images/xuanzebucunzaizidaun.png)

删除不存在表
![删除不存在表](images/shanchubucunzaibiao.png)

语法错误
![语法错误](images/yufacuowu.png)

### 📊 性能基准测试结果

#### 缓存性能优化效果
```
第一次查询（冷启动）：8.00ms
第二次查询（缓存命中）：0.00ms
性能提升：100%

缓存统计：
  命中次数: 1
  未命中次数: 0
  命中率: 100%
```

#### 数据迁移性能
```
ALTER TABLE ADD COLUMN：
  记录数: 21条
  执行时间: 608ms
  数据完整性: 100%

ALTER TABLE DROP COLUMN：
  记录数: 21条  
  执行时间: 0ms（优化后）
  数据完整性: 100%
```

---

## 5. 高效的团队合作

### 🤝 Git协作工作流
> ![输入图片说明](images/git_flow.png)

### 团队协作特色
- ✅ **模块化分工**：每个成员负责完整的功能模块
- ✅ **灵活协作**：成员C协助成员B完成查询引擎common部分
- ✅ **版本控制规范**：完整的Git提交历史和分支管理
- ✅ **代码审查机制**：跨模块的代码质量保证
- ✅ **进度协调**：根据实际情况动态调整任务分配

### 协作成果
- **按时交付**：项目按计划在9月16日完成
- **质量保证**：模块间接口设计合理，集成测试全部通过
- **技术互补**：充分发挥每个成员的技术优势
- **文档协作**：共同维护完整的项目文档体系

---

## 6. 细致的文档工作

### 📚 完整文档体系

#### 项目规划文档
- ✅ **`docs/三人分工计划书.md`**
  - 详细的开发计划和时间安排
  - 明确的模块分工和责任划分
  - 完整的里程碑和验收标准
  - 风险控制和应对策略

#### 技术实现文档
- ✅ **`docs/项目完成总结.md`**
  - 完整的实现总结和技术分析
  - 协作模式调整说明
  - 关键技术实现细节
  - 项目价值和经验总结

#### 架构设计文档
- ✅ **`docs/architecture.md`**
  - 不同模块的架构设计
  - 模块间接口定义
  - 数据流和控制流说明

#### 技术细节文档
- ✅ **`docs/storage_engine_page-heap.md`**
  - 存储引擎技术实现细节
  - 页面管理和堆文件结构
  - 缓冲区管理策略

- ✅ **`docs/frontend_parser.md`**
  - 前端解析器实现说明
  - ANTLR语法规则
  - 双解析器架构设计

#### 代码文档
- ✅ **JavaDoc注释**：完整的API文档和方法说明
- ✅ **行内注释**：关键逻辑的详细解释
- ✅ **README.md**：完整的项目说明和使用指导

### 📋 文档特色
- **结构清晰**：分层次的文档组织，便于查阅
- **内容详实**：技术实现、设计决策、协作过程全覆盖
- **图文并茂**：架构图、流程图、测试结果完整展示
- **专业规范**：符合软件工程文档标准

---

## 🏆 项目成果总结

### ✅ 核心成就
- **功能完整性**：完全满足基础模块要求，实现了丰富的扩展功能
- **性能优异**：缓存命中率99.86%，查询性能优秀，零数据丢失
- **代码质量**：模块化设计，注释完善，符合工程标准
- **团队协作**：高效的分工协作，灵活的任务调整，按时交付
- **测试完备**：7个测试模块全覆盖，性能和功能双重验证

### 🎖️ 技术价值
本项目完整实现了一个小型数据库系统的核心功能，展现了：
- **理论知识应用**：SQL解析、查询优化、存储管理、事务处理
- **工程实践能力**：模块化设计、团队协作、测试驱动开发
- **性能优化技术**：缓存机制、索引优化、算法选择
- **用户体验设计**：友好界面、错误处理、中文提示

---

**项目状态**：✅ 完成交付  
**答辞时间**：2025年9月16日

*通过模块化设计、高效协作和技术创新，成功交付了一个功能完整、性能优异的数据库系统。*