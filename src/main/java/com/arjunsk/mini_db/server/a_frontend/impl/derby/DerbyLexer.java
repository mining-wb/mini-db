package com.arjunsk.mini_db.server.a_frontend.impl.derby;


import com.arjunsk.mini_db.server.a_frontend.common.exception.BadSyntaxException;

import java.io.IOException;
import java.io.StreamTokenizer;
import java.io.StringReader;
import java.util.Arrays;
import java.util.Collection;

/**
 * SimpleDB词法分析器
 */
public class DerbyLexer {
    private Collection<String> keywords;
    private StreamTokenizer tok;    //分词器

    /**
     * 为SQL语句s创建新的词法分析器。
     *
     * @param s SQL语句
     */
    public DerbyLexer(String s) {
        initKeywords();
        tok = new StreamTokenizer(new StringReader(s));
        // 默认情况下，StreamTokenizer 会把 . 当作数字的一部分（比如识别 3.14）。在 SQL 里，
        //. 通常表示表名.字段名（比如 student.name）。这里的意思是：不要把 . 当作数字里的小数点，而是单独当作一个分隔符。
        tok.ordinaryChar('.');   
        tok.wordChars('_', '_'); // 允许标识符中的"_"
        tok.lowerCaseMode(true); // 标识符和关键字被转换
        nextToken();
    }

// 检查当前令牌状态的方法

    /**
     * 如果当前令牌是指定的分隔符字符，则返回true。
     *
     * @param d 表示分隔符的字符（.或,或括号或空格或=）
     * @return 如果分隔符是当前令牌则返回true
     */
    public boolean matchDelim(char d) {
        return d == (char) tok.ttype;   //token type
    }

    /**
     * 如果当前令牌是整数，则返回true。
     *
     * @return 如果当前令牌是整数则返回true
     */
    public boolean matchIntConstant() {
        return tok.ttype == StreamTokenizer.TT_NUMBER;  //含义：StreamTokenizer 类中定义的常量。值：通常是 -2。表示：当前令牌是一个数字。
    }

    /**
     * 如果当前令牌是字符串，则返回true。
     *
     * @return 如果当前令牌是字符串则返回true
     */
    public boolean matchStringConstant() {
        return '\'' == (char) tok.ttype;    //sql字符串以单引号开头
    }

    /**
     * 如果当前令牌是指定的关键字，则返回true。
     *
     * @param w 关键字字符串
     * @return 如果该关键字是当前令牌则返回true
     */
    public boolean matchKeyword(String w) {
        return tok.ttype == StreamTokenizer.TT_WORD && tok.sval.equals(w);   //token type是单词，并且单词等于w。
    }

    /**
     * 如果当前令牌是合法的标识符，则返回true。
     *
     * @return 如果当前令牌是标识符（如字段名、表名）则返回true
     */
    public boolean matchId() {
        return tok.ttype == StreamTokenizer.TT_WORD && !keywords.contains(tok.sval);
    }
    

// 消费当前令牌的方法

    /**
     * 如果当前令牌不是指定的分隔符，则抛出异常。
     * 否则，移动到下一个令牌。
     *
     * @param d 表示分隔符的字符
     */
    public void eatDelim(char d) {
        if (!matchDelim(d))
            throw new BadSyntaxException();
        nextToken();
    }

    /**
     * 如果当前令牌不是整数，则抛出异常。
     * 否则，返回该整数并移动到下一个令牌。
     *
     * @return 当前令牌的整数值
     */
    public int eatIntConstant() {
        if (!matchIntConstant())
            throw new BadSyntaxException();
        int i = (int) tok.nval;
        nextToken();
        return i;
    }

    /**
     * 如果当前令牌不是字符串，则抛出异常。
     * 否则，返回该字符串并移动到下一个令牌。
     *
     * @return 当前令牌的字符串值
     */
    public String eatStringConstant() {
        if (!matchStringConstant())
            throw new BadSyntaxException();
        String s = tok.sval; // 常量不会转换为小写
        nextToken();
        return s;
    }

    /**
     * 如果当前令牌不是指定的关键字，则抛出异常。
     * 否则，移动到下一个令牌。
     *
     * @param w 关键字字符串
     */
    public void eatKeyword(String w) {
        if (!matchKeyword(w))
            throw new BadSyntaxException();
        nextToken();
    }

    /**
     * 如果当前令牌不是标识符，则抛出异常。
     * 否则，返回标识符字符串并移动到下一个令牌。
     *
     * @return 当前令牌的字符串值
     */
    public String eatId() {
        if (!matchId())
            throw new BadSyntaxException();
        String s = tok.sval;
        nextToken();
        return s;
    }

    private void nextToken() {
        try {
            tok.nextToken();
        } catch (IOException e) {
            throw new BadSyntaxException();
        }
    }

    private void initKeywords() {
        keywords = Arrays.asList("select", "from", "where", "and",
                "insert", "into", "values", "delete", "update", "set",
                "create", "table", "int", "varchar", "view", "as", "index", "on");
    }
}