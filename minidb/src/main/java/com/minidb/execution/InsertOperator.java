package com.minidb.execution;

import com.minidb.catalog.Catalog;
import com.minidb.catalog.TableMetadata;
import com.minidb.record.RecordSerializer;
import com.minidb.record.Tuple;
import com.minidb.sql.ast.AST.Expression;
import com.minidb.sql.ast.AST.LiteralExpression;

import java.util.ArrayList;
import java.util.List;

/**
 * Executes an INSERT INTO ... VALUES (...) query.
 * Writes a single tuple to the disk.
 */
public class InsertOperator implements Operator {
    private final Catalog catalog;
    private final String tableName;
    private final List<Expression> values;
    private boolean executed = false;

    public InsertOperator(Catalog catalog, String tableName, List<Expression> values) {
        this.catalog = catalog;
        this.tableName = tableName;
        this.values = values;
    }

    @Override
    public void open() throws Exception {
        executed = false; // Reset state if opened again
    }

    @Override
    public Tuple next() throws Exception {
        if (executed) return null; // Only execute once
        
        TableMetadata metadata = catalog.getTable(tableName);
        com.minidb.record.Schema schema = metadata.getSchema();
        
        // Convert AST LiteralExpressions into actual Java Objects
        List<Object> rawValues = new ArrayList<>();
        for (Expression expr : values) {
            if (expr instanceof LiteralExpression lit) {
                rawValues.add(lit.value());
            } else {
                throw new IllegalArgumentException("Only literal values supported in INSERT.");
            }
        }
        
        // 1. Validate NOT NULL and PRIMARY KEY constraints
        for (int i = 0; i < schema.getColumnCount(); i++) {
            com.minidb.record.Column col = schema.getColumns().get(i);
            Object val = (i < rawValues.size()) ? rawValues.get(i) : null;
            if ((col.isNotNull() || col.isPrimaryKey()) && val == null) {
                throw new RuntimeException("Column '" + col.name() + "' cannot be null");
            }
        }

        // 2. Validate PRIMARY KEY uniqueness constraint
        int pkIndex = -1;
        for (int i = 0; i < schema.getColumnCount(); i++) {
            if (schema.getColumns().get(i).isPrimaryKey()) {
                pkIndex = i;
                break;
            }
        }

        if (pkIndex != -1) {
            Object pkValue = rawValues.get(pkIndex);
            SeqScanOperator scan = new SeqScanOperator(catalog, tableName);
            scan.open();
            try {
                Tuple row;
                while ((row = scan.next()) != null) {
                    Object existingPk = row.getValues().get(pkIndex);
                    if (pkValue != null && pkValue.equals(existingPk)) {
                        throw new RuntimeException("Duplicate entry '" + pkValue + "' for key 'PRIMARY'");
                    }
                }
            } finally {
                scan.close();
            }
        }

        // Wrap in Tuple
        Tuple tupleToInsert = new Tuple(rawValues);
        
        // Serialize and Write to disk
        byte[] data = RecordSerializer.serialize(tupleToInsert, schema);
        metadata.getHeapFile().insertRecord(data);
        
        executed = true;
        
        // Return a single tuple representing "1 row affected"
        return new Tuple(List.of(1));
    }

    @Override
    public void close() throws Exception {
        // Nothing to clean up
    }
}
