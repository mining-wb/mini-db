package com.arjunsk.mini_db.server.a_frontend;

import com.arjunsk.mini_db.server.a_frontend.common.domain.commands.QueryData;

/**
 * 解析器接口，用于将SQL语句解析为查询引擎命令对象
 */
public interface IParser {

    public QueryData queryCmd();

    public Object updateCmd();
}
