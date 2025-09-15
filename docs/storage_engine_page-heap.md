# 页面存储架构

不同的数据库管理系统以不同的方式管理磁盘文件中的页面。

## 类型

- **堆文件组织**（我们的方法）
- **树文件组织**（排序树）
- **排序文件组织**（SST）
- **哈希文件组织**

## 说明

迭代器将使用Page在数据文件中读写值。

## 流程

- 从`HeapRecordScan`（可迭代API）开始
- 如果存储以页面方式访问，我们将使用`HeapRecordPageImpl`
- HeapRecordPageImpl将调用`Transactions`从缓冲区缓存获取数据
- Transactions将使用包含ByteBuffer的`Page`调用`FileManager`
- `Page`的ByteBuffer已经被Transaction修改。FileManager将持久化它。

## 记录存储

- 我们不使用槽页（间接寻址）
- 我们使用固定记录大小。即使是VARCHAR(len)，我们也使用len作为固定大小（基于maxBytesRequiredForString()）