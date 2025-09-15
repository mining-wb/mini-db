## 架构设计

我们将以模块化结构开发MiniDB，具体架构如下：

**Mini DB**：这是包含所有后续模块的父项目。这是最终的可执行交付物，我们将运行它来查看MiniDB的运行效果。如果时间允许，该模块还可以支持JDBC。

**查询前端**：这一层负责解析SQL，对输入进行分词，并将其发送到下一层，即查询引擎。该层目前支持SHOW、SELECT、CREATE、INSERT、DELETE、UPDATE、ALERT和DROP操作。对于本项目，我们将范围限制在MySQL语法。稍后，我们可以扩展查询前端以支持Postgres、MySQL或任何其他查询语言层。我们使用ANTLR进行SQL解析。

**查询引擎**：这一层负责计算JOIN成本并找到最优查询计划。我们使用基于规则的查询优化器，如果字段已建立索引，它将使用索引。我们还计划尝试Calcite作为查询优化器层，但没有足够的时间。

**存储引擎**：这是一个键值存储模块，可以与底层文件系统通信并对数据库文件执行CRUD（创建读取更新删除）操作。我们使用堆页组织方式，而不是传统的树页组织方式。由于我们在基于堆的数据块之上创建B+树索引，因此可以获得类似的性能。B+树将使用ColumnValue作为键，RecordId（包含BlockID和块内偏移量）作为值。

## 库和参考资料

- **ANTLR** (https://www.antlr.org/)
  ANTLR是一个用于解析SQL并提取查询计划器SQL详情的解析器。我们使用来自[Apache Shardingsphere](https://shardingsphere.apache.org/)的编译MySQL解析器。
- **Apache Calcite** (未完全实现)
  Calcite是一个生产就绪的查询计划器+查询解析器，可以与存储引擎集成以执行查询。
- **B+Tree库** (https://github.com/davidmoten/bplustree)
  用于创建磁盘上B树索引的B树库。
- **SimpleDB** (http://cs.bc.edu/~sciore/simpledb/)
  SimpleDB项目为大部分项目结构奠定了基础。
- **Lombok** (https://projectlombok.org/)
  用于为领域对象创建Getters和Setters。
