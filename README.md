## MiniDB

一个支持B树索引、查询计划器和解析器的小型数据库。

## 示例查询

- 无索引查询

```shell
create table T1 ( A int, B varchar(9) );
insert into T1 (A, B) values (1, 'Alice');
insert into T1 (A, B) values (2, 'Bob');
select A,B from T1;
select A,B from T1 where A=1;
```

输出结果

```shell
>
+---+-------+
| a | b     |
+---+-------+
| 1 | Alice |
| 2 | Bob   |
+---+-------+
>
+---+-------+
| a | b     |
+---+-------+
| 1 | Alice |
+---+-------+
```

- 带索引查询

```shell
create table T2 ( A int, B varchar(9) );
create index A_IDX on T2(A);
insert into T2 (A, B) values (1, 'Alice');
insert into T2 (A, B) values (2, 'Bob');
select A,B from T2;
select A,B from T2 where A=1;
```

```shell
>
+---+-------+
| a | b     |
+---+-------+
| 1 | Alice |
| 2 | Bob   |
+---+-------+

> index on a used
+---+-------+
| a | b     |
+---+-------+
| 1 | Alice |
+---+-------+
```

**注意**：删除`minidb`数据目录以重新开始。

## 功能特性

- **前端**
    - 简单解析器
    - ANTLR MySQL解析器（[Apache ShardingSphere](https://shardingsphere.apache.org/)解析器库）

- **查询引擎**
    - 基础查询引擎（支持投影、选择等）
    - 基于规则的查询计划器（如果字段上有B树索引则使用）
    - Calcite支持的查询引擎（目前支持ScannableTable但不支持ModifiableTable）
    - Calcite优化器 [待办]

- **索引**
    - 简单B+树索引
    - 库支持的B+树索引（davidmoten bplustree库，库不支持删除）

- **存储引擎**
    - 文件管理器、块、页

- **CLI界面**

## 待办事项

- 恢复管理器（WAL）
- 事务
- 并发管理器
- 缓冲区管理器

## 说明

此工作衍生自[SimpleDB](http://cs.bc.edu/~sciore/simpledb/)

## 当前限制

- 未实现主键、唯一键等
- 如果在插入数据后创建索引，存在一些异常
- 目前仅支持Varchar、int类型
