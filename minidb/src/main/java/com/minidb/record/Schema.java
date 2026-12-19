package com.minidb.record;

import java.util.List;

/**
 * Represents the structure of a table.
 */
public class Schema {
    private final List<Column> columns;

    public Schema(List<Column> columns) {
        this.columns = columns;
    }

    public List<Column> getColumns() {
        return columns;
    }
    
    public int getColumnCount() {
        return columns.size();
    }
}
