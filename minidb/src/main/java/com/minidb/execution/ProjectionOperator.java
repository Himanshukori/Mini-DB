package com.minidb.execution;

import com.minidb.record.Schema;
import com.minidb.record.Tuple;

import java.util.ArrayList;
import java.util.List;

/**
 * Pulls tuples from a child operator and strips away columns that were not requested.
 * Handles the "SELECT name, age" part of the query.
 */
public class ProjectionOperator implements Operator {
    private final Operator child;
    private final List<String> projectedColumns;
    private final Schema inputSchema;

    public ProjectionOperator(Operator child, List<String> projectedColumns, Schema inputSchema) {
        this.child = child;
        this.projectedColumns = projectedColumns;
        this.inputSchema = inputSchema;
    }

    @Override
    public void open() throws Exception {
        child.open();
    }

    @Override
    public Tuple next() throws Exception {
        Tuple tuple = child.next();
        if (tuple == null) return null;
        
        // If SELECT *, return everything
        if (projectedColumns.size() == 1 && projectedColumns.get(0).equals("*")) {
            return tuple;
        }

        List<Object> projectedValues = new ArrayList<>();
        
        for (String colName : projectedColumns) {
            int index = -1;
            for (int i = 0; i < inputSchema.getColumnCount(); i++) {
                if (inputSchema.getColumns().get(i).name().equals(colName)) {
                    index = i;
                    break;
                }
            }
            if (index == -1) throw new IllegalArgumentException("Column not found: " + colName);
            
            projectedValues.add(tuple.getValues().get(index));
        }
        
        return new Tuple(projectedValues);
    }

    @Override
    public void close() throws Exception {
        child.close();
    }
}
