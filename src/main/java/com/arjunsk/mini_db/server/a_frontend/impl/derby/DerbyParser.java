package com.arjunsk.mini_db.server.a_frontend.impl.derby;

import com.arjunsk.mini_db.server.a_frontend.IParser;
import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.A_Predicate;
import com.arjunsk.mini_db.server.a_frontend.common.exception.BadSyntaxException;
import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.B_Term;
import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.C_Expression;
import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import com.arjunsk.mini_db.server.a_frontend.common.domain.commands.*;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;

import java.util.ArrayList;
import java.util.List;

/**
 * SimpleDB解析器。
 * 语法分析，按照 SQL 的语法规则把 token 组合成 语法树/命令对象。
 */
public class DerbyParser implements IParser {
    private DerbyLexer lex;

    public DerbyParser(String s) {
        // 验证SQL语句不为空
        if (s == null || s.trim().isEmpty()) {
            throw new BadSyntaxException("SQL语句不能为空");
        }
        // 注意：分号在CLI层面已经被移除，这里不需要再次验证
        lex = new DerbyLexer(s);
    }

    //判断单词为标识符
    public String field() {
        return lex.eatId();  //如果当前令牌是标识符，则返回标识符。
    }

    //判断单词为常量
    public D_Constant constant() {
        if (lex.matchStringConstant()) return new D_Constant(lex.eatStringConstant());  //如果当前令牌是字符串，则返回字符串常量。
        else return new D_Constant(lex.eatIntConstant());  //如果当前令牌是整数，则返回整数常量。
    }

    //单词（常量或标识符）拼装表达式
    public C_Expression expression() {
        if (lex.matchId()) return new C_Expression(field());    //如果当前令牌是标识符，则返回标识符表达式。
        else return new C_Expression(constant());  //如果当前令牌是整数或字符串，则返回常量表达式。
    }

    //表达式拼装条件项
    public B_Term term() {
        C_Expression lhs = expression();
        lex.eatDelim('=');
        C_Expression rhs = expression();
        return new B_Term(lhs, rhs);
    }

    // 条件项拼装条件句
    public A_Predicate predicate() {
        A_Predicate pred = new A_Predicate(term());
        if (lex.matchKeyword("and")) {
            lex.eatKeyword("and");
            pred.conjoinWith(predicate());
        }
        return pred;
    }


    // 当此句为查询语句时，拼装查询语句。
    public QueryData queryCmd() {
        lex.eatKeyword("select");
        List<String> fields = selectList();
        lex.eatKeyword("from");
        String table = lex.eatId();
        A_Predicate pred = new A_Predicate();
        if (lex.matchKeyword("where")) {
            lex.eatKeyword("where");
            pred = predicate();
        }
        return new QueryData(fields, table, pred);
    }

    // 查询字段列表
    private List<String> selectList() {
        List<String> L = new ArrayList<String>();
        L.add(field());
        if (lex.matchDelim(',')) {
            lex.eatDelim(',');
            L.addAll(selectList());
        }
        return L;
    }

    // 当此句为表更新语句时，拼装更新语句。
    public Object updateCmd() {
        if (lex.matchKeyword("insert")) return insert();
        else if (lex.matchKeyword("delete")) return delete();
        else if (lex.matchKeyword("update")) return modify();
        else return create();
    }

    // 当此句为创建语句时，拼装创建语句。
    private Object create() {
        lex.eatKeyword("create");
        if (lex.matchKeyword("table")) return createTable();
        else return createIndex();
    }

    // 当此句为删除语句时，拼装删除语句。
    public DeleteData delete() {
        lex.eatKeyword("delete");
        lex.eatKeyword("from");
        String tblname = lex.eatId();
        A_Predicate pred = new A_Predicate();
        if (lex.matchKeyword("where")) {
            lex.eatKeyword("where");
            pred = predicate();
        }
        return new DeleteData(tblname, pred);
    }

    // 当此句为插入语句时，拼装插入语句。
    public InsertData insert() {
        lex.eatKeyword("insert");
        lex.eatKeyword("into");
        String tblname = lex.eatId();
        lex.eatDelim('(');
        List<String> flds = fieldList();
        lex.eatDelim(')');
        lex.eatKeyword("values");
        lex.eatDelim('(');
        List<D_Constant> vals = constList();
        lex.eatDelim(')');
        return new InsertData(tblname, flds, vals);
    }

    // 插入字段列表
    private List<String> fieldList() {
        List<String> L = new ArrayList<String>();
        L.add(field());
        if (lex.matchDelim(',')) {
            lex.eatDelim(',');
            L.addAll(fieldList());
        }
        return L;
    }

    // 插入常量值列表(与上方对应)
    private List<D_Constant> constList() {
        List<D_Constant> L = new ArrayList<D_Constant>();
        L.add(constant());
        if (lex.matchDelim(',')) {
            lex.eatDelim(',');
            L.addAll(constList());
        }
        return L;
    }

    // 当此句为修改语句时，拼装修改语句。
    public ModifyData modify() {
        lex.eatKeyword("update");
        String tblname = lex.eatId();
        lex.eatKeyword("set");
        String fldname = field();
        lex.eatDelim('=');
        C_Expression newval = expression();
        A_Predicate pred = new A_Predicate();
        if (lex.matchKeyword("where")) {
            lex.eatKeyword("where");
            pred = predicate();
        }
        return new ModifyData(tblname, fldname, newval, pred);
    }


    // 当此句为创建表语句时，拼装创建表语句。
    public CreateTableData createTable() {
        lex.eatKeyword("table");
        String tblname = lex.eatId();
        lex.eatDelim('(');
        TableDefinition sch = fieldDefs();  //属性（字段、列名）列表
        lex.eatDelim(')');
        return new CreateTableData(tblname, sch);
    }

    // 创建表字段列表(与上方对应)。
    private TableDefinition fieldDefs() {
        TableDefinition tableDefinition = fieldDef();
        if (lex.matchDelim(',')) {
            lex.eatDelim(',');
            TableDefinition tableDefinition2 = fieldDefs();
            tableDefinition.addAll(tableDefinition2);
        }
        
        // 检查是否有主键约束
        if (lex.matchKeyword("primary")) {
            lex.eatKeyword("primary");
            lex.eatKeyword("key");
            lex.eatDelim('(');
            String pkField = lex.eatId();
            lex.eatDelim(')');
            tableDefinition.addPrimaryKey(pkField);
        }
        
        return tableDefinition;
    }

    // 创建单个字段。
    private TableDefinition fieldDef() {
        String fldname = field();
        return fieldType(fldname);
    }

    // 创建单个字段类型。
    private TableDefinition fieldType(String fldname) {
        TableDefinition tableDefinition = new TableDefinition();
        if (lex.matchKeyword("int")) {
            lex.eatKeyword("int");
            tableDefinition.addIntField(fldname);
        } else {
            lex.eatKeyword("varchar");
            lex.eatDelim('(');
            int strLen = lex.eatIntConstant();
            lex.eatDelim(')');
            tableDefinition.addStringField(fldname, strLen);
        }
        return tableDefinition;
    }

    // 当此句为创建索引语句时，拼装创建索引语句。
    public CreateIndexData createIndex() {
        lex.eatKeyword("index");
        String idxname = lex.eatId();
        lex.eatKeyword("on");
        String tblname = lex.eatId();
        lex.eatDelim('(');
        String fldname = field();
        lex.eatDelim(')');
        return new CreateIndexData(idxname, tblname, fldname);
    }
}

