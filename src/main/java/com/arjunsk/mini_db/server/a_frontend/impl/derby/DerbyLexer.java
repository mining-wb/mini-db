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
    private StreamTokenizer tok;

    /**
     * 为SQL语句s创建新的词法分析器。
     *
     * @param s SQL语句
     */
    public DerbyLexer(String s) {
        initKeywords();
        tok = new StreamTokenizer(new StringReader(s));
        tok.ordinaryChar('.');   // 不允许标识符中的"."
        tok.wordChars('_', '_'); // 允许标识符中的"_"
        tok.lowerCaseMode(true); // 标识符和关键字被转换
        nextToken();
    }

// 检查当前令牌状态的方法

    /**
     * 如果当前令牌是指定的分隔符字符，则返回true。
     *
     * @param d 表示分隔符的字符
     * @return 如果分隔符是当前令牌则返回true
     */
    public boolean matchDelim(char d) {
        return d == (char) tok.ttype;
    }

    /**
     * 如果当前令牌是整数，则返回true。
     *
     * @return 如果当前令牌是整数则返回true
     */
    public boolean matchIntConstant() {
        return tok.ttype == StreamTokenizer.TT_NUMBER;
    }

    /**
     * Returns true if the current token is a string.
     *
     * @return true if the current token is a string
     */
    public boolean matchStringConstant() {
        return '\'' == (char) tok.ttype;
    }

    /**
     * Returns true if the current token is the specified keyword.
     *
     * @param w the keyword string
     * @return true if that keyword is the current token
     */
    public boolean matchKeyword(String w) {
        return tok.ttype == StreamTokenizer.TT_WORD && tok.sval.equals(w);
    }

    /**
     * Returns true if the current token is a legal identifier.
     *
     * @return true if the current token is an identifier
     */
    public boolean matchId() {
        return tok.ttype == StreamTokenizer.TT_WORD && !keywords.contains(tok.sval);
    }

//Methods to "eat" the current token

    /**
     * Throws an exception if the current token is not the
     * specified delimiter.
     * Otherwise, moves to the next token.
     *
     * @param d a character denoting the delimiter
     */
    public void eatDelim(char d) {
        if (!matchDelim(d))
            throw new BadSyntaxException();
        nextToken();
    }

    /**
     * Throws an exception if the current token is not
     * an integer.
     * Otherwise, returns that integer and moves to the next token.
     *
     * @return the integer value of the current token
     */
    public int eatIntConstant() {
        if (!matchIntConstant())
            throw new BadSyntaxException();
        int i = (int) tok.nval;
        nextToken();
        return i;
    }

    /**
     * Throws an exception if the current token is not
     * a string.
     * Otherwise, returns that string and moves to the next token.
     *
     * @return the string value of the current token
     */
    public String eatStringConstant() {
        if (!matchStringConstant())
            throw new BadSyntaxException();
        String s = tok.sval; //constants are not converted to lower case
        nextToken();
        return s;
    }

    /**
     * Throws an exception if the current token is not the
     * specified keyword.
     * Otherwise, moves to the next token.
     *
     * @param w the keyword string
     */
    public void eatKeyword(String w) {
        if (!matchKeyword(w))
            throw new BadSyntaxException();
        nextToken();
    }

    /**
     * Throws an exception if the current token is not
     * an identifier.
     * Otherwise, returns the identifier string
     * and moves to the next token.
     *
     * @return the string value of the current token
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