package com.arjunsk.mini_db.server.a_frontend.impl.mysql;


import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.A_Predicate;
import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.ArithmeticExpression;
import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.B_Term;
import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.C_Expression;
import com.arjunsk.mini_db.server.a_frontend.common.domain.clause.D_Constant;
import com.arjunsk.mini_db.server.a_frontend.common.domain.commands.*;
import com.arjunsk.mini_db.server.b_query_engine.common.catalog.table.TableDefinition;
import org.apache.shardingsphere.sql.parser.autogen.MySQLStatementBaseVisitor;
import org.apache.shardingsphere.sql.parser.autogen.MySQLStatementParser;

import java.util.ArrayList;
import java.util.List;

/**
 * 用于解析SQL语句的ANTLR访问者类
 */
public class MySqlStatementVisitor extends MySQLStatementBaseVisitor {
    private final MySQLStatementParser parser;
    private COMMAND_TYPE commandType;

    // Common
    private String tableName;
    private A_Predicate predicate;

    // Select
    private final List<String> selectFields;

    // Index
    private String indexName;
    private String indexFieldName;

    // Insert
    private final List<String> insertFields;
    private final List<D_Constant> insertValues;

    // Modify
    private C_Expression updateFieldValue;
    private String updateFieldName;


    // Create Table
    private TableDefinition schema;

    // Alter Table
    private String alterColumnName;
    private String alterColumnType;

    public MySqlStatementVisitor(MySQLStatementParser parser) {
        this.parser = parser;

        this.tableName = "";
        this.predicate = new A_Predicate();

        this.selectFields = new ArrayList<>();

        this.indexName = "";
        this.indexFieldName = "";

        this.insertFields = new ArrayList<>();
        this.insertValues = new ArrayList<>();

        this.updateFieldName = "";

        this.schema = new TableDefinition();
    }

    // COMMAND TYPE
    @Override
    public Object visitCreateIndex(MySQLStatementParser.CreateIndexContext ctx) {
        commandType = COMMAND_TYPE.CREATE_INDEX;
        return super.visitCreateIndex(ctx);
    }

    @Override
    public Object visitCreateTable(MySQLStatementParser.CreateTableContext ctx) {
        commandType = COMMAND_TYPE.CREATE_TABLE;
        return super.visitCreateTable(ctx);
    }


    @Override
    public Object visitDelete(MySQLStatementParser.DeleteContext ctx) {
        commandType = COMMAND_TYPE.DELETE;
        return super.visitDelete(ctx);
    }

    @Override
    public Object visitInsert(MySQLStatementParser.InsertContext ctx) {
        commandType = COMMAND_TYPE.INSERT;
        return super.visitInsert(ctx);
    }

    @Override
    public Object visitUpdate(MySQLStatementParser.UpdateContext ctx) {
        commandType = COMMAND_TYPE.MODIFY;
        return super.visitUpdate(ctx);
    }

    @Override
    public Object visitSelect(MySQLStatementParser.SelectContext ctx) {
        commandType = COMMAND_TYPE.QUERY;
        return super.visitSelect(ctx);
    }

    @Override
    public Object visitDropTable(MySQLStatementParser.DropTableContext ctx) {
        commandType = COMMAND_TYPE.DROP_TABLE;
        return super.visitDropTable(ctx);
    }

    @Override
    public Object visitAlterTable(MySQLStatementParser.AlterTableContext ctx) {
        commandType = COMMAND_TYPE.ALTER_TABLE;
        
        // 改进的解析逻辑：从整个上下文中解析ALTER TABLE信息
        String alterText = ctx.getText();
        String upperText = alterText.toUpperCase();
        
        // 处理ADD COLUMN操作（支持有空格和无空格的ANTLR输出）
        if (upperText.contains("ADD COLUMN") || upperText.contains("ADDCOLUMN")) {
            parseAddColumn(alterText, upperText);
        }
        // 处理DROP COLUMN操作（支持有空格和无空格的ANTLR输出）
        else if (upperText.contains("DROP COLUMN") || upperText.contains("DROPCOLUMN")) {
            parseDropColumn(alterText, upperText);
        }
        else {
            throw new RuntimeException("不支持的ALTER TABLE操作。支持的格式: ADD COLUMN 或 DROP COLUMN");
        }
        
        return super.visitAlterTable(ctx);
    }
    
    /**
     * 解析ADD COLUMN操作（处理ANTLR的各种输出格式）
     */
    private void parseAddColumn(String alterText, String upperText) {
        String afterAdd = "";
        
        // 处理标准格式 "ADD COLUMN"（有空格）
        if (upperText.contains("ADD COLUMN")) {
            int addIndex = upperText.indexOf("ADD COLUMN");
            afterAdd = alterText.substring(addIndex + "ADD COLUMN".length()).trim();
        }
        // 处理ANTLR可能产生的无空格格式 "ADDCOLUMN"
        else if (upperText.contains("ADDCOLUMN")) {
            int addIndex = upperText.indexOf("ADDCOLUMN");
            afterAdd = alterText.substring(addIndex + "ADDCOLUMN".length()).trim();
        }
        
        // 解析列名和类型
        if (!afterAdd.isEmpty()) {
            // 先尝试按空格分割
            String[] tokens = afterAdd.split("\\s+");
            
            if (tokens.length >= 2) {
                // 标准格式：有空格分隔
                this.alterColumnName = tokens[0];
                this.alterColumnType = tokens[1];
            } else if (tokens.length == 1) {
                // ANTLR可能产生的紧凑格式，需要智能分割
                String combined = tokens[0];
                parseColumnNameAndType(combined);
            } else {
                throw new RuntimeException("列定义格式错误，正确格式: columnname datatype (如: age INT 或 name VARCHAR(50))");
            }
            
            // 标准化类型名称
            normalizeColumnType();
        }
    }
    
    /**
     * 解析组合的列名和类型（处理ANTLR产生的紧凑格式如"ageINT"）
     */
    private void parseColumnNameAndType(String combined) {
        String upperCombined = combined.toUpperCase();
        
        // 检查常见的类型后缀
        if (upperCombined.endsWith("INT")) {
            this.alterColumnName = combined.substring(0, combined.length() - 3);
            this.alterColumnType = "INT";
        } else if (upperCombined.endsWith("VARCHAR")) {
            this.alterColumnName = combined.substring(0, combined.length() - 7);
            this.alterColumnType = "VARCHAR(50)";
        } else if (upperCombined.contains("VARCHAR")) {
            int varcharIndex = upperCombined.indexOf("VARCHAR");
            this.alterColumnName = combined.substring(0, varcharIndex);
            this.alterColumnType = combined.substring(varcharIndex);
        } else {
            // 默认情况：整个字符串作为列名，类型为INT
            this.alterColumnName = combined;
            this.alterColumnType = "INT";
        }
    }
    
    /**
     * 标准化列类型
     */
    private void normalizeColumnType() {
        if (this.alterColumnType != null) {
            String upperType = this.alterColumnType.toUpperCase();
            
            if (upperType.startsWith("VARCHAR")) {
                if (!upperType.contains("(")) {
                    // 如果VARCHAR没有长度，添加默认长度
                    this.alterColumnType = "VARCHAR(50)";
                } else {
                    // 保持原有格式
                    this.alterColumnType = upperType;
                }
            } else if (upperType.equals("INT")) {
                this.alterColumnType = "INT";
            }
        }
    }
    
    /**
     * 解析DROP COLUMN操作（处理ANTLR的各种输出格式）
     */
    private void parseDropColumn(String alterText, String upperText) {
        String afterDrop = "";
        
        // 处理标准格式 "DROP COLUMN"（有空格）
        if (upperText.contains("DROP COLUMN")) {
            int dropIndex = upperText.indexOf("DROP COLUMN");
            afterDrop = alterText.substring(dropIndex + "DROP COLUMN".length()).trim();
        }
        // 处理ANTLR可能产生的无空格格式 "DROPCOLUMN"
        else if (upperText.contains("DROPCOLUMN")) {
            int dropIndex = upperText.indexOf("DROPCOLUMN");
            afterDrop = alterText.substring(dropIndex + "DROPCOLUMN".length()).trim();
        }
        
        if (!afterDrop.isEmpty()) {
            // DROP COLUMN只需要列名
            String[] tokens = afterDrop.split("\\s+");
            if (tokens.length >= 1) {
                this.alterColumnName = tokens[0];
                this.alterColumnType = "DROP"; // 使用特殊标记表示删除操作
            } else {
                throw new RuntimeException("请指定要删除的列名");
            }
        }
    }

    // Command Attributes for Query & Delete

    @Override
    public Object visitTableName(MySQLStatementParser.TableNameContext ctx) {
        this.tableName = ctx.name().getText();
        return super.visitTableName(ctx);
    }


    @Override
    public Object visitProjection(MySQLStatementParser.ProjectionContext ctx) {
        if (ctx.expr() != null) {
            String fieldText = ctx.expr().getText();
            // Handle SELECT * - if the field is "*", clear the fields list
            if ("*".equals(fieldText)) {
                this.selectFields.clear();
            } else {
                this.selectFields.add(fieldText);
            }
        }
        return super.visitProjection(ctx);
    }


    @Override
    public Object visitExpr(MySQLStatementParser.ExprContext ctx) {
        if (ctx.booleanPrimary() != null && ctx.booleanPrimary().comparisonOperator() != null) {
            String operator = ctx.booleanPrimary().comparisonOperator().getText();
            B_Term term = getTerm(ctx.booleanPrimary(), operator);
            predicate.conjoinWith(new A_Predicate(term));
        }
        return super.visitExpr(ctx);
    }

    private B_Term getTerm(MySQLStatementParser.BooleanPrimaryContext term, String operator) {
        MySQLStatementParser.BooleanPrimaryContext lhs = term.booleanPrimary();
        MySQLStatementParser.PredicateContext rhs = term.predicate();

        C_Expression lhsExp = new C_Expression(lhs.getText());
        C_Expression rhsExp = null;

        if (rhs.bitExpr() != null && rhs.bitExpr(0).simpleExpr() != null && rhs.bitExpr(0).simpleExpr().literals() != null && rhs.bitExpr(0).simpleExpr().literals().numberLiterals() != null && !rhs.bitExpr(0).simpleExpr().literals().numberLiterals().isEmpty()) {
            // Number
            Integer num = Integer.parseInt(rhs.getText());
            rhsExp = new C_Expression(new D_Constant(num));
        } else if (rhs.bitExpr() != null && rhs.bitExpr(0).simpleExpr() != null && rhs.bitExpr(0).simpleExpr().literals() != null && rhs.bitExpr(0).simpleExpr().literals().stringLiterals() != null && !rhs.bitExpr(0).simpleExpr().literals().stringLiterals().isEmpty()) {
            // String
            rhsExp = new C_Expression(new D_Constant(rhs.getText()));
        }

        return new B_Term(lhsExp, rhsExp, operator);
    }

    // Command Attributes for CreateIndex
    @Override
    public Object visitIndexName(MySQLStatementParser.IndexNameContext ctx) {
        this.indexName = ctx.getText();
        return super.visitIndexName(ctx);
    }

    @Override
    public Object visitKeyPart(MySQLStatementParser.KeyPartContext ctx) {
        this.indexFieldName = ctx.getText();
        return super.visitKeyPart(ctx);
    }

    // Command Attributes for Insert & Part of Update
    @Override
    public Object visitInsertIdentifier(MySQLStatementParser.InsertIdentifierContext ctx) {
        this.insertFields.add(ctx.getText());
        return super.visitInsertIdentifier(ctx);
    }

    @Override
    public Object visitNumberLiterals(MySQLStatementParser.NumberLiteralsContext ctx) {
        this.insertValues.add(new D_Constant(Integer.parseInt(ctx.getText())));
        // 只有在UPDATE语句中且updateFieldValue还没有被设置时才设置
        if (commandType == COMMAND_TYPE.MODIFY && this.updateFieldValue == null) {
            this.updateFieldValue = new C_Expression(new D_Constant(Integer.parseInt(ctx.getText())));
        }

        return super.visitNumberLiterals(ctx);
    }

    @Override
    public Object visitStringLiterals(MySQLStatementParser.StringLiteralsContext ctx) {
        this.insertValues.add(new D_Constant(ctx.getText()));
        // 只有在UPDATE语句中且updateFieldValue还没有被设置时才设置
        if (commandType == COMMAND_TYPE.MODIFY && this.updateFieldValue == null) {
            this.updateFieldValue = new C_Expression(new D_Constant(ctx.getText()));
        }

        return super.visitStringLiterals(ctx);
    }

    // Command Attributes for Update
    @Override
    public Object visitAssignment(MySQLStatementParser.AssignmentContext ctx) {
        this.updateFieldName = ctx.columnRef().getText();
        
        // 简单处理：从赋值表达式的文本中解析值
        String assignmentText = ctx.getText();
        if (assignmentText.contains("=")) {
            String valuePart = assignmentText.substring(assignmentText.indexOf("=") + 1).trim();
            
            // 尝试解析算术表达式
            C_Expression arithmeticExpr = parseArithmeticExpression(valuePart, this.updateFieldName);
            if (arithmeticExpr != null) {
                this.updateFieldValue = arithmeticExpr;
            } else {
                // 处理简单的常量赋值
                try {
                    int value = Integer.parseInt(valuePart);
                    this.updateFieldValue = new C_Expression(new D_Constant(value));
                } catch (NumberFormatException e) {
                    // 可能是字符串值，去掉引号
                    String stringValue = valuePart;
                    if (stringValue.startsWith("'") && stringValue.endsWith("'")) {
                        stringValue = stringValue.substring(1, stringValue.length() - 1);
                    }
                    this.updateFieldValue = new C_Expression(new D_Constant(stringValue));
                }
            }
        }
        
        return super.visitAssignment(ctx);
    }

    /**
     * 解析算术表达式，支持四则运算
     * 支持的格式：
     * - 字段 + 常量 (如: age + 1)
     * - 常量 + 字段 (如: 1 + age)  
     * - 字段 - 常量 (如: age - 1)
     * - 常量 - 字段 (如: 10 - age)
     * - 字段 * 常量 (如: age * 2)
     * - 常量 * 字段 (如: 2 * age)
     * - 字段 / 常量 (如: age / 2)
     * - 常量 / 字段 (如: 100 / age)
     * - 字段 + 字段 (如: age + score)
     * - 字段 - 字段 (如: age - score)
     * - 字段 * 字段 (如: age * score)
     * - 字段 / 字段 (如: age / score)
     */
    private C_Expression parseArithmeticExpression(String expression, String targetField) {
        // 支持的运算符
        String[] operators = {"+", "-", "*", "/"};
        
        for (String op : operators) {
            if (expression.contains(op)) {
                // 找到运算符，分割表达式
                String[] parts = expression.split("\\" + op, 2);
                if (parts.length == 2) {
                    String leftPart = parts[0].trim();
                    String rightPart = parts[1].trim();
                    
                    C_Expression leftExpr = parseOperand(leftPart, targetField);
                    C_Expression rightExpr = parseOperand(rightPart, targetField);
                    
                    if (leftExpr != null && rightExpr != null) {
                        return new ArithmeticExpression(leftExpr, op, rightExpr);
                    }
                }
            }
        }
        
        return null; // 不是算术表达式
    }
    
    /**
     * 解析操作数（字段名或常量）
     */
    private C_Expression parseOperand(String operand, String targetField) {
        operand = operand.trim();
        
        // 检查是否是目标字段名
        if (operand.equals(targetField)) {
            return new C_Expression(targetField);
        }
        
        // 检查是否是数字常量
        try {
            int value = Integer.parseInt(operand);
            return new C_Expression(new D_Constant(value));
        } catch (NumberFormatException e) {
            // 不是数字，可能是其他字段名
            // 这里简化处理，假设是字段名
            return new C_Expression(operand);
        }
    }


    // Command Create Table
    @Override
    public Object visitColumnDefinition(MySQLStatementParser.ColumnDefinitionContext ctx) {
        String fieldName = ctx.column_name.getText();
        String dataType = ctx.fieldDefinition().dataType().getText();
        if (dataType.equalsIgnoreCase("int")) {
            schema.addIntField(fieldName);
        } else if (dataType.toLowerCase().startsWith("varchar")) {
            dataType = dataType.substring("varchar".length());
            dataType = dataType.replace("(", "");
            dataType = dataType.replace(")", "");
            int length = Integer.parseInt(dataType);
            schema.addStringField(fieldName, length);
        } else {
            throw new RuntimeException("Unsupported Column Type: " + dataType);
        }
        return super.visitColumnDefinition(ctx);
    }

    public Object getValue() {
        switch (commandType) {
            case QUERY:
                return new QueryData(selectFields, tableName, predicate);
            case DELETE:
                return new DeleteData(tableName, predicate);
            case CREATE_INDEX:
                return new CreateIndexData(indexName, tableName, indexFieldName);
            case INSERT:
                // Handle INSERT without field names - use all table fields
                if (insertFields.isEmpty() && !insertValues.isEmpty()) {
                    // This will be handled by the update planner to get table schema
                    return new InsertData(tableName, insertFields, insertValues);
                }
                return new InsertData(tableName, insertFields, insertValues);
            case MODIFY:
                return new ModifyData(tableName, updateFieldName, updateFieldValue, predicate);
            case CREATE_TABLE:
                return new CreateTableData(tableName, schema);
            case DROP_TABLE:
                return new DropTableData(tableName);
            case ALTER_TABLE:
                return createAlterTableData();
        }
        return new QueryData(selectFields, tableName, predicate);
    }

    /**
     * 创建ALTER TABLE数据对象
     */
    public AlterTableData createAlterTableData() {
        return new AlterTableData(tableName, alterColumnName, alterColumnType);
    }


    enum COMMAND_TYPE {
        QUERY, MODIFY, INSERT, DELETE, CREATE_TABLE, CREATE_INDEX, DROP_TABLE, ALTER_TABLE
    }
}
