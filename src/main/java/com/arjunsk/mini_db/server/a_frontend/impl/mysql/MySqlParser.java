package com.arjunsk.mini_db.server.a_frontend.impl.mysql;

import com.arjunsk.mini_db.server.a_frontend.common.domain.commands.QueryData;
import com.arjunsk.mini_db.server.a_frontend.common.exception.BadSyntaxException;
import com.arjunsk.mini_db.server.a_frontend.IParser;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.misc.ParseCancellationException;
import org.apache.shardingsphere.sql.parser.autogen.MySQLStatementParser;
import org.apache.shardingsphere.sql.parser.mysql.parser.MySQLLexer;

/**
 * 支持增强错误处理的MySQL方言ANTLR解析器,语法分析器
 */
public class MySqlParser implements IParser {

    MySqlStatementVisitor sqlStatementVisitor;

    public MySqlParser(String sql) {
        try {
            // 验证输入SQL不为空
            if (sql == null || sql.trim().isEmpty()) {
                throw new BadSyntaxException("SQL语句不能为空");
            }
            
            // 验证SQL语句必须以分号结尾（在CLI层面已经验证，这里作为双重保险）
            if (!sql.trim().endsWith(";")) {
                throw new BadSyntaxException("SQL语句必须以分号(;)结尾");
            }

            MySQLLexer lexer = new MySQLLexer(CharStreams.fromString(sql));
            CommonTokenStream tokens = new CommonTokenStream(lexer);
            MySQLStatementParser parser = new MySQLStatementParser(tokens);

            // 添加错误监听器
            parser.removeErrorListeners();
            parser.addErrorListener(new ThrowingErrorListener());

            sqlStatementVisitor = new MySqlStatementVisitor(parser);
            sqlStatementVisitor.visit(parser.execute());
            
        } catch (ParseCancellationException e) {
            // 从错误消息中提取行号和列号信息
            String errorMsg = e.getMessage();
            int line = -1, column = -1;
            
            if (errorMsg != null) {
                // 尝试解析 "第X行第Y列" 格式
                java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("第(\\d+)行第(\\d+)列");
                java.util.regex.Matcher matcher = pattern.matcher(errorMsg);
                if (matcher.find()) {
                    line = Integer.parseInt(matcher.group(1));
                    column = Integer.parseInt(matcher.group(2));
                }
            }
            
            throw new BadSyntaxException("SQL语法错误: " + errorMsg, sql, line, column);
        } catch (Exception e) {
            throw new BadSyntaxException("解析SQL时发生错误: " + e.getMessage(), sql, -1, -1);
        }
    }

    /**
     * 自定义错误监听器，用于捕获语法错误
     */
    private static class ThrowingErrorListener extends BaseErrorListener {
        @Override
        public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol,
                              int line, int charPositionInLine, String msg, RecognitionException e) {
            String errorMsg = String.format("第%d行第%d列: %s", line, charPositionInLine, msg);
            throw new ParseCancellationException(errorMsg);
        }
    }

    @Override
    public QueryData queryCmd() {
        return (QueryData) sqlStatementVisitor.getValue();
    }

    @Override
    public Object updateCmd() {
        return sqlStatementVisitor.getValue();
    }

}
