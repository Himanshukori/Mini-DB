package com.minidb.execution;

import com.minidb.record.Schema;
import com.minidb.record.Tuple;
import com.minidb.sql.ast.AST.BinaryExpression;
import com.minidb.sql.ast.AST.Expression;
import com.minidb.sql.ast.AST.IdentifierExpression;
import com.minidb.sql.ast.AST.LiteralExpression;

/**
 * Pulls tuples from a child operator and only yields those that match the WHERE clause.
 */
public class FilterOperator implements Operator {
    private final Operator child;
    private final Expression predicate;
    private final Schema schema;

    public FilterOperator(Operator child, Expression predicate, Schema schema) {
        this.child = child;
        this.predicate = predicate;
        this.schema = schema;
    }

    @Override
    public void open() throws Exception {
        child.open();
    }

    @Override
    public Tuple next() throws Exception {
        while (true) {
            Tuple tuple = child.next();
            if (tuple == null) return null; // EOF
            
            if (predicate == null || evaluate(predicate, tuple)) {
                return tuple; // Tuple passes the filter!
            }
            // If it failed the filter, loop again to pull the next tuple
        }
    }

    @Override
    public void close() throws Exception {
        child.close();
    }

    private boolean evaluate(Expression expr, Tuple tuple) {
        if (expr instanceof BinaryExpression binExpr) {
            Object leftVal = extractValue(binExpr.left(), tuple);
            Object rightVal = extractValue(binExpr.right(), tuple);
            
            // Basic evaluation logic for integers
            if (leftVal instanceof Integer l && rightVal instanceof Integer r) {
                switch (binExpr.operator()) {
                    case "=": return l.equals(r);
                    case "!=": return !l.equals(r);
                    case "<": return l < r;
                    case "<=": return l <= r;
                    case ">": return l > r;
                    case ">=": return l >= r;
                }
            }
            // Basic evaluation logic for strings
            if (leftVal instanceof String l && rightVal instanceof String r) {
                 if (binExpr.operator().equals("=")) return l.equals(r);
                 if (binExpr.operator().equals("!=")) return !l.equals(r);
            }
        }
        return false;
    }

    private Object extractValue(Expression expr, Tuple tuple) {
        if (expr instanceof LiteralExpression lit) {
            return lit.value();
        } else if (expr instanceof IdentifierExpression id) {
            // Find the column's index in the tuple based on the schema
            int index = -1;
            for (int i = 0; i < schema.getColumnCount(); i++) {
                if (schema.getColumns().get(i).name().equals(id.name())) {
                    index = i;
                    break;
                }
            }
            if (index == -1) throw new IllegalArgumentException("Column not found: " + id.name());
            
            return tuple.getValues().get(index);
        }
        throw new IllegalArgumentException("Unsupported expression type in filter");
    }
}
