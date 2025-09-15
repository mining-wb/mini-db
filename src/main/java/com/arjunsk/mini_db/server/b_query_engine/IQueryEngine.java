package com.arjunsk.mini_db.server.b_query_engine;

import com.arjunsk.mini_db.server.b_query_engine.common.dto.TableDto;

/**
 * 查询引擎接口。我们可以使用Calcite或自定义实现。
 */
public interface IQueryEngine {

    Object execute(String sql);

    public TableDto doQuery(String sql);

    public TableDto doUpdate(String sql);

    public void close();
}
