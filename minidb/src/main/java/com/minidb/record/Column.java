package com.minidb.record;

/**
 * Represents a single column definition in a table.
 */
public record Column(String name, DataType type, boolean isPrimaryKey, boolean isNotNull) {
    public Column(String name, DataType type) {
        this(name, type, false, false);
    }
}
