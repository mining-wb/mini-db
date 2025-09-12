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
        
        // 简化处理：从整个上下文中解析ADD COLUMN信息
        String alterText = ctx.getText();
        System.out.println("DEBUG: ALTER TABLE text = '" + alterText + "'");
        
        // 由于解析器可能没有正确处理空格，我们需要手动解析
        // 查找 "ADDCOLUMN" 或 "ADD COLUMN" 模式
        String upperText = alterText.toUpperCase();
        int addIndex = -1;
        
        // 尝试不同的模式
        if (upperText.contains("ADDCOLUMN")) {
            addIndex = upperText.indexOf("ADDCOLUMN");
            String afterAdd = alterText.substring(addIndex + "ADDCOLUMN".length());
            System.out.println("DEBUG: After ADDCOLUMN = '" + afterAdd + "'");
            
            // 解析列名和类型
            if (afterAdd.length() > 0) {
                // 假设格式是 "scoreint" 或 "score int"
                String columnPart = afterAdd.trim();
                if (columnPart.endsWith("int")) {
                    this.alterColumnName = columnPart.substring(0, columnPart.length() - 3);
                    this.alterColumnType = "int";
                } else if (columnPart.endsWith("varchar")) {
                    this.alterColumnName = columnPart.substring(0, columnPart.length() - 7);
                    this.alterColumnType = "varchar";
                } else {
                    // 尝试按空格分割
                    String[] parts = columnPart.split("\\s+");
                    if (parts.length >= 2) {
                        this.alterColumnName = parts[0];
                        this.alterColumnType = parts[1];
                    } else {
                        this.alterColumnName = columnPart;
                        this.alterColumnType = "int";
                    }
                }
                System.out.println("DEBUG: Final - column: '" + this.alterColumnName + "', type: '" + this.alterColumnType + "'");
            }
        } else if (upperText.contains("ADD COLUMN")) {
            addIndex = upperText.indexOf("ADD COLUMN");
            String afterAdd = alterText.substring(addIndex + "ADD COLUMN".length()).trim();
            System.out.println("DEBUG: After ADD COLUMN = '" + afterAdd + "'");
            String[] parts = afterAdd.split("\\s+");
            System.out.println("DEBUG: Parts length = " + parts.length);
            for (int i = 0; i < parts.length; i++) {
                System.out.println("DEBUG: parts[" + i + "] = '" + parts[i] + "'");
            }
            if (parts.length >= 2) {
                this.alterColumnName = parts[0];
                this.alterColumnType = parts[1];
                System.out.println("DEBUG: Final - column: '" + this.alterColumnName + "', type: '" + this.alterColumnType + "'");
            }
        }
        
        return super.visitAlterTable(ctx);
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
