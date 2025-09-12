package com.arjunsk.mini_db.server.a_frontend.common.domain.clause;

import com.arjunsk.mini_db.server.d_storage_engine.RORecordScan;

/**
 * 支持算术运算的表达式类
 */
public class ArithmeticExpression extends C_Expression {
    private C_Expression left;
    private C_Expression right;
    private String operator;

    public ArithmeticExpression(C_Expression left, String operator, C_Expression right) {
        super((D_Constant) null); // 调用父类构造函数
        this.left = left;
        this.right = right;
        this.operator = operator;
    }

    @Override
    public D_Constant evaluate(RORecordScan s) {
        D_Constant leftVal = left.evaluate(s);
        D_Constant rightVal = right.evaluate(s);
        
        // 只支持整数运算
        if (leftVal.asInt() == null || rightVal.asInt() == null) {
            throw new RuntimeException("算术表达式只支持整数运算");
        }
        
        int leftInt = leftVal.asInt();
        int rightInt = rightVal.asInt();
        
        switch (operator) {
            case "+":
                return new D_Constant(leftInt + rightInt);
            case "-":
                return new D_Constant(leftInt - rightInt);
            case "*":
                return new D_Constant(leftInt * rightInt);
            case "/":
                if (rightInt == 0) {
                    throw new RuntimeException("除零错误");
                }
                return new D_Constant(leftInt / rightInt);
            default:
                throw new RuntimeException("不支持的运算符: " + operator);
        }
    }

    @Override
    public boolean isFieldName() {
        return false; // 算术表达式不是简单的字段名
    }

    @Override
    public String toString() {
        return "(" + left.toString() + " " + operator + " " + right.toString() + ")";
    }
}
